package com.kyc.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.config.KycProperties;
import com.kyc.dto.idv.CreateVerificationRequest;
import com.kyc.dto.idv.MediaUrlResponse;
import com.kyc.dto.idv.VerificationListResponse;
import com.kyc.dto.documentia.ParsedDocument.Classification;
import com.kyc.dto.idv.VerificationResponse;
import com.kyc.entities.AuditEvent;
import com.kyc.entities.IdempotencyKey;
import com.kyc.entities.Integration;
import com.kyc.entities.Verification;
import com.kyc.entities.VerificationMedia;
import com.kyc.entities.VerificationSignal;
import com.kyc.enums.Enums;
import com.kyc.enums.IntegrationMode;
import com.kyc.enums.MediaKind;
import com.kyc.enums.MediaStatus;
import com.kyc.enums.SignalOutcome;
import com.kyc.enums.VerificationDecision;
import com.kyc.enums.VerificationStatus;
import com.kyc.ports.HostedTokenStore;
import com.kyc.ports.ObjectStoragePort;
import com.kyc.repositories.AuditEventRepository;
import com.kyc.repositories.IdempotencyKeyRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.VerificationMediaRepository;
import com.kyc.repositories.VerificationRepository;
import com.kyc.repositories.VerificationSignalRepository;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerificationService {

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};
    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {};
    /** Preuves qu'une revue ne peut pas remplacer. La zone grise de similarité n'en fait pas partie. */
    private static final Set<String> UNWAIVABLE = Set.of(
            "document_expired",
            "SUSPICIOUS_INDICATOR",
            "MRZ_MISMATCH",
            "MRZ_UNREADABLE",
            "MRZ_CHECK_FAILED",
            "unsupported_document",
            "DOCUMENT_UNKNOWN",
            "document_identity_incomplete");

    private final VerificationRepository verifications;
    private final IdempotencyKeyRepository idempotencyKeys;
    private final VerificationMediaRepository media;
    private final VerificationSignalRepository signals;
    private final AuditEventRepository auditEvents;
    private final IntegrationRepository integrationRepository;
    private final HostedTokenStore hostedTokens;
    private final ObjectStoragePort objectStorage;
    private final KycProperties properties;
    private final ObjectMapper objectMapper;
    private final CreditService creditService;
    private final WebhookService webhookService;
    private final IdvPolicyService policies;
    private final IdentityScreeningService identityScreening;
    private final DocumentAnalysisStore documentAnalyses;
    private final AuthenticitySession authenticity;
    private final OrganizationAccess organizationAccess;

    public VerificationService(
            VerificationRepository verifications,
            IdempotencyKeyRepository idempotencyKeys,
            VerificationMediaRepository media,
            VerificationSignalRepository signals,
            AuditEventRepository auditEvents,
            IntegrationRepository integrationRepository,
            HostedTokenStore hostedTokens,
            ObjectStoragePort objectStorage,
            KycProperties properties,
            ObjectMapper objectMapper,
            CreditService creditService,
            WebhookService webhookService,
            IdvPolicyService policies,
            IdentityScreeningService identityScreening,
            DocumentAnalysisStore documentAnalyses,
            AuthenticitySession authenticity,
            OrganizationAccess organizationAccess) {
        this.verifications = verifications;
        this.idempotencyKeys = idempotencyKeys;
        this.media = media;
        this.signals = signals;
        this.auditEvents = auditEvents;
        this.integrationRepository = integrationRepository;
        this.hostedTokens = hostedTokens;
        this.objectStorage = objectStorage;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.creditService = creditService;
        this.webhookService = webhookService;
        this.policies = policies;
        this.identityScreening = identityScreening;
        this.documentAnalyses = documentAnalyses;
        this.authenticity = authenticity;
        this.organizationAccess = organizationAccess;
    }

    @Transactional
    public ResponseEntity<VerificationResponse> create(
            UUID organizationId,
            Integration integration,
            String actorType,
            UUID actorId,
            CreateVerificationRequest request,
            String idempotencyKey) {
        organizationAccess.requireActive(organizationId);
        Instant now = Instant.now();
        String bodyHash = CryptoTokens.sha256Hex(serialize(request));
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            validateIdempotencyKey(idempotencyKey);
            var existing = idempotencyKeys.findByOrganizationIdAndKey(organizationId, idempotencyKey);
            if (existing.isPresent()) {
                IdempotencyKey stored = existing.get();
                if (idempotencyActive(stored.getCreatedAt(), now)) {
                    if (!stored.getRequestHash().equals(bodyHash)) {
                        throw ApiException.conflict(
                                "idempotency_key_conflict", "Idempotency key reused with a different body");
                    }
                    Verification replay = verifications
                            .findByIdAndOrganizationId(stored.getVerificationId(), organizationId)
                            .orElseThrow(() -> ApiException.notFound("Verification not found"));
                    return ResponseEntity.ok(toResponse(replay, true));
                }
                idempotencyKeys.delete(stored);
                idempotencyKeys.flush();
            }
        }
        String externalId = blankToNull(request == null ? null : request.externalId());
        Map<String, Object> metadata = request == null ? null : request.metadata();
        String metadataJson = validateMetadata(metadata);
        String scenario = integration.isLive() ? null : sandboxScenario(metadata);
        CreateVerificationRequest.Applicant applicant = request == null ? null : request.applicant();
        UUID id = UUID.randomUUID();
        String token = CryptoTokens.randomHostedToken();
        IdvPolicyService.Creation policy = policies.creation(integration);
        if (integration.isLive()) {
            boolean screening = policies.applied(policy.policyId()).screeningEnabled();
            long amount = screening
                    ? properties.billing().identityScreeningAmountMinor()
                    : properties.billing().identityAmountMinor();
            if (!creditService.covers(organizationId, amount)) {
                throw ApiException.insufficientCredit();
            }
        }
        Duration ttl = Duration.ofSeconds(policy.linkTtlSeconds());
        Verification verification = new Verification(
                id,
                organizationId,
                integration.getId(),
                externalId,
                applicant == null ? null : blankToNull(applicant.firstName()),
                applicant == null ? null : blankToNull(applicant.lastName()),
                applicant == null ? null : blankToNull(applicant.email()),
                metadataJson,
                CryptoTokens.sha256Hex(token),
                now.plus(ttl),
                scenario,
                now);
        verification.retainUntil(DossierRetention.until(now, policy.retentionMonths()));
        if (policy.policyId() != null && policy.policyVersion() != null) {
            verification.attachPolicy(policy.policyId(), policy.policyVersion());
        }
        try {
            hostedTokens.put(token, organizationId, id, ttl);
        } catch (RuntimeException e) {
            throw ApiException.dependencyUnavailable("Hosted link store unavailable");
        }
        verifications.save(verification);
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            idempotencyKeys.save(new IdempotencyKey(organizationId, idempotencyKey, bodyHash, id, now));
        }
        audit(organizationId, actorType, actorId, "verification.created", "verification", id, now);
        audit(organizationId, actorType, actorId, "hosted_link.issued", "verification", id, now);
        return new ResponseEntity<>(toResponse(verification, token), HttpStatus.CREATED);
    }

    @Transactional
    public VerificationResponse get(UUID organizationId, UUID id) {
        Verification verification = verifications
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> ApiException.notFound("Verification not found"));
        identityScreening.ensureReport(verification);
        fillAuthenticityScore(verification);
        return toResponse(verification, true);
    }

    @Transactional(readOnly = true)
    public VerificationListResponse list(
            UUID organizationId, String status, UUID integrationId, String cursor, int limit) {
        int size = Math.min(Math.max(limit, 1), 100);
        List<Verification> page;
        if (cursor == null || cursor.isBlank()) {
            page = verifications.pageFirst(organizationId, parseStatus(status), integrationId, PageRequest.of(0, size + 1));
        } else {
            Cursor decoded = Cursor.parse(cursor);
            page = verifications.pageAfter(
                    organizationId,
                    parseStatus(status),
                    integrationId,
                    decoded.createdAt(),
                    decoded.id(),
                    PageRequest.of(0, size + 1));
        }
        String next = null;
        if (page.size() > size) {
            page = new ArrayList<>(page.subList(0, size));
            Verification last = page.get(page.size() - 1);
            next = new Cursor(last.getCreatedAt(), last.getId()).encode();
        }
        Map<UUID, Integration> integrationsById = loadIntegrations(page);
        return new VerificationListResponse(
                page.stream()
                        .map(item -> toResponse(item, false, modeOf(item, integrationsById)))
                        .toList(),
                next);
    }

    @Transactional
    public VerificationResponse cancel(UUID organizationId, String actorType, UUID actorId, UUID id) {
        Verification verification = verifications
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> ApiException.notFound("Verification not found"));
        if (!verification.cancelable()) {
            throw ApiException.conflict("invalid_status", "Verification cannot be cancelled");
        }
        Instant now = Instant.now();
        verification.cancel(now);
        hostedTokens.revokeByVerificationId(id);
        audit(organizationId, actorType, actorId, "verification.cancelled", "verification", id, now);
        return toResponse(verification, true);
    }

    @Transactional
    public VerificationResponse review(UUID organizationId, String actorType, UUID actorId, UUID id, String decision) {
        VerificationDecision parsed;
        try {
            parsed = VerificationDecision.valueOf((decision == null ? "" : decision).trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            throw ApiException.validation("Invalid review decision", List.of(new ErrorDetail("decision", "invalid")));
        }
        if (parsed != VerificationDecision.APPROVED && parsed != VerificationDecision.DECLINED) {
            throw ApiException.validation("Invalid review decision", List.of(new ErrorDetail("decision", "invalid")));
        }
        Verification verification = verifications
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> ApiException.notFound("Verification not found"));
        if (verification.getStatus() != VerificationStatus.REVIEW) {
            throw ApiException.conflict("invalid_status", "Verification is not in review");
        }
        if (parsed == VerificationDecision.APPROVED && verification.authenticityBlocksApproval()) {
            throw ApiException.conflict("invalid_status", "Authenticity blocks approval");
        }
        if (parsed == VerificationDecision.APPROVED) {
            assertApprovable(verification);
        }
        Instant now = Instant.now();
        UUID confirmedBy = parsed == VerificationDecision.APPROVED && faceNeedsConfirmation(verification) ? actorId : null;
        verification.applyReview(parsed, now, confirmedBy);
        audit(organizationId, actorType, actorId, "verification.reviewed", "verification", id, "{\"decision\":\"" + Enums.json(parsed) + "\"}", now);
        webhookService.enqueueCompleted(verification, now);
        return toResponse(verification, true);
    }

    /** Une approbation humaine ne comble pas une preuve absente. La similarité grise, elle, peut être confirmée. */
    private void assertApprovable(Verification verification) {
        if (!verification.authenticityAccepted()) {
            throw ApiException.conflict("approval_blocked", "A missing proof cannot be approved");
        }
        if (!IdvDecisionEngine.dossierComplete(parseMap(verification.getExtractedIdentity()))) {
            throw ApiException.conflict("approval_blocked", "A missing proof cannot be approved");
        }
        List<String> reasons = parseStrings(verification.getDecisionReasons());
        if (reasons != null) {
            for (String reason : reasons) {
                if (UNWAIVABLE.contains(reason)) {
                    throw ApiException.conflict("approval_blocked", "A missing proof cannot be approved");
                }
            }
        }
        FaceReading face = readFace(verification.getId());
        double failAt = policies.applied(verification.getPolicyId()).profile().faceMatchFailAt();
        if (!face.livenessPass() || face.score() == null || face.score() < failAt) {
            throw ApiException.conflict("approval_blocked", "Presence and face match are required");
        }
    }

    private boolean faceNeedsConfirmation(Verification verification) {
        FaceReading face = readFace(verification.getId());
        var profile = policies.applied(verification.getPolicyId()).profile();
        return face.score() != null
                && face.score() >= profile.faceMatchFailAt()
                && face.score() < profile.faceMatchPassAt();
    }

    private FaceReading readFace(UUID verificationId) {
        boolean liveness = false;
        Double score = null;
        for (VerificationSignal signal : signals.findByVerificationIdOrderByCreatedAtAsc(verificationId)) {
            if ("liveness_pass".equals(signal.getCode()) && signal.getOutcome() == SignalOutcome.PASS) {
                liveness = true;
            } else if ("liveness_fail".equals(signal.getCode())) {
                liveness = false;
            }
            if (signal.getCode() != null && signal.getCode().startsWith("face_match_")) {
                score = signal.getScore();
            }
        }
        return new FaceReading(liveness, score);
    }

    private record FaceReading(boolean livenessPass, Double score) {}

    @Transactional(readOnly = true)
    public MediaUrlResponse mediaUrl(UUID organizationId, UUID id, String kind) {
        Verification verification = verifications
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> ApiException.notFound("Verification not found"));
        MediaKind parsedKind;
        try {
            parsedKind = MediaKind.valueOf((kind == null ? "" : kind).trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            throw ApiException.notFound("Media not found");
        }
        VerificationMedia item = media.findFirstByVerificationIdAndKindAndStatusOrderByAttemptDesc(
                        verification.getId(), parsedKind, MediaStatus.ACCEPTED)
                .orElseThrow(() -> ApiException.notFound("Media not found"));
        var signed = objectStorage.createSignedGetUrl(item.getObjectKey(), Duration.ofMinutes(5));
        return new MediaUrlResponse(signed.url(), signed.expiresAt());
    }

    public VerificationResponse toResponse(Verification verification, boolean detail) {
        String token = hostedTokens.tokenFor(verification.getId()).orElse(null);
        return toResponse(verification, token, detail, modeFor(verification));
    }

    private VerificationResponse toResponse(Verification verification, boolean detail, String mode) {
        String token = hostedTokens.tokenFor(verification.getId()).orElse(null);
        return toResponse(verification, token, detail, mode);
    }

    private VerificationResponse toResponse(Verification verification, String rawToken) {
        return toResponse(verification, rawToken, true, modeFor(verification));
    }

    private VerificationResponse toResponse(Verification verification, String rawToken, boolean detail, String mode) {
        String hostedUrl = null;
        if (rawToken != null
                && !verification.expired(Instant.now())
                && verification.getStatus() != VerificationStatus.CANCELLED
                && verification.getStatus() != VerificationStatus.EXPIRED) {
            hostedUrl = properties.hostedUrl(rawToken);
        }
        List<VerificationResponse.Signal> signalItems = List.of();
        Map<String, Object> extracted = null;
        if (detail) {
            signalItems = signals.findByVerificationIdOrderByCreatedAtAsc(verification.getId()).stream()
                    .map(item -> new VerificationResponse.Signal(
                            item.getCode(), Enums.json(item.getOutcome()), item.getScore()))
                    .toList();
            extracted = parseMap(verification.getExtractedIdentity());
        }
        return new VerificationResponse(
                verification.getId(),
                Enums.json(verification.getStatus()),
                verification.getIntegrationId(),
                mode,
                hostedUrl,
                verification.getHostedExpiresAt(),
                new VerificationResponse.Applicant(
                        verification.getApplicantFirstName(),
                        verification.getApplicantLastName(),
                        verification.getApplicantEmail()),
                parseMap(verification.getMetadata()),
                Enums.json(verification.getDecision()),
                parseStrings(verification.getDecisionReasons()),
                verification.getRulesVersion(),
                verification.getDecidedAt(),
                verification.getRetainedUntil(),
                verification.getVerificationMethod(),
                verification.getVisionVersion(),
                verification.getBioVersion(),
                verification.getPolicyVersion(),
                signalItems.isEmpty() ? null : signalItems,
                detail ? verification.getAuthenticityVerdict() : null,
                detail ? verification.getAuthenticityDocumentId() : null,
                detail ? verification.getAuthenticityVersion() : null,
                detail ? verification.getAuthenticityScore() : null,
                detail ? verification.getFaceConfirmedBy() : null,
                detail ? verification.getFaceConfirmedAt() : null,
                extracted,
                verification.getAmlScreeningId(),
                screeningOf(verification),
                verification.getCreatedAt(),
                verification.getUpdatedAt());
    }

    /** Les dossiers mesurés avant la colonne n'ont pas de moyenne. On la calcule une fois, sur les photos acceptées. */
    private void fillAuthenticityScore(Verification verification) {
        if (verification.getAuthenticityVerdict() == null || verification.getAuthenticityScore() != null) {
            return;
        }
        authenticity.fillScore(
                verification,
                classification(verification.getId(), "FRONT"),
                acceptedImage(verification.getId(), MediaKind.DOCUMENT),
                classification(verification.getId(), "BACK"),
                acceptedImage(verification.getId(), MediaKind.DOCUMENT_BACK));
    }

    private Classification classification(UUID id, String side) {
        try {
            return documentAnalyses.classification(id, side).orElse(null);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private byte[] acceptedImage(UUID id, MediaKind kind) {
        try {
            return media.findFirstByVerificationIdAndKindAndStatusOrderByAttemptDesc(id, kind, MediaStatus.ACCEPTED)
                    .map(item -> objectStorage.read(item.getObjectKey()))
                    .orElse(null);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private Map<UUID, Integration> loadIntegrations(List<Verification> page) {
        Set<UUID> ids = page.stream().map(Verification::getIntegrationId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return integrationRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Integration::getId, Function.identity()));
    }

    private static String modeOf(Verification verification, Map<UUID, Integration> byId) {
        Integration row = byId.get(verification.getIntegrationId());
        return row == null ? Enums.json(IntegrationMode.TEST) : Enums.json(row.getMode());
    }

    private String modeFor(Verification verification) {
        return integrationRepository
                .findById(verification.getIntegrationId())
                .map(row -> Enums.json(row.getMode()))
                .orElse(Enums.json(IntegrationMode.TEST));
    }

    private String validateMetadata(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return null;
        }
        String json = serialize(metadata);
        if (json.length() > 4096) {
            throw ApiException.validation("metadata too large", List.of(new ErrorDetail("metadata", "size")));
        }
        if (depth(metadata, 1) > 2) {
            throw ApiException.validation("metadata too deep", List.of(new ErrorDetail("metadata", "depth")));
        }
        return json;
    }

    private static int depth(Object node, int current) {
        if (node instanceof Map<?, ?> map) {
            int max = current;
            for (Object value : map.values()) {
                max = Math.max(max, depth(value, current + 1));
            }
            return max;
        }
        if (node instanceof List<?> list) {
            int max = current;
            for (Object value : list) {
                max = Math.max(max, depth(value, current + 1));
            }
            return max;
        }
        return current;
    }

    private static String sandboxScenario(Map<String, Object> metadata) {
        if (metadata == null) {
            return "approved";
        }
        Object nested = metadata.get("sandbox_scenario");
        if (nested instanceof String value && !value.isBlank()) {
            return value.trim();
        }
        Object sandbox = metadata.get("sandbox");
        if (sandbox instanceof Map<?, ?> map) {
            Object scenario = map.get("scenario");
            if (scenario instanceof String value && !value.isBlank()) {
                return value.trim();
            }
        }
        return "approved";
    }

    private boolean idempotencyActive(Instant createdAt, Instant now) {
        return createdAt.plus(Duration.ofHours(properties.idempotencyTtlHours())).isAfter(now);
    }

    private static void validateIdempotencyKey(String key) {
        if (key.length() < 8 || key.length() > 64 || !key.chars().allMatch(ch -> ch >= 32 && ch <= 126)) {
            throw ApiException.validation("Invalid Idempotency-Key", List.of(new ErrorDetail("Idempotency-Key", "invalid")));
        }
    }

    private void audit(UUID organizationId, String actorType, UUID actorId, String action, String resourceType, UUID resourceId, Instant now) {
        audit(organizationId, actorType, actorId, action, resourceType, resourceId, "{}", now);
    }

    private void audit(
            UUID organizationId,
            String actorType,
            UUID actorId,
            String action,
            String resourceType,
            UUID resourceId,
            String payload,
            Instant now) {
        auditEvents.save(new AuditEvent(organizationId, actorType, actorId, action, resourceType, resourceId, payload, now));
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? Map.of() : value);
        } catch (JsonProcessingException e) {
            throw ApiException.validation("Invalid JSON", List.of());
        }
    }

    private VerificationResponse.Screening screeningOf(Verification verification) {
        String json = verification.getScreeningReport();
        if (json == null || json.isBlank()) {
            return null;
        }
        if (!policies.applied(verification.getPolicyId()).screeningEnabled()) {
            return null;
        }
        return parseScreening(json);
    }

    private VerificationResponse.Screening parseScreening(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, VerificationResponse.Screening.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, MAP);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private List<String> parseStrings(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, STRINGS);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private static VerificationStatus parseStatus(String raw) {
        String value = blankToNull(raw);
        if (value == null) {
            return null;
        }
        try {
            return VerificationStatus.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.validation("Invalid status", List.of(new ErrorDetail("status", "invalid")));
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private record Cursor(Instant createdAt, UUID id) {
        String encode() {
            return createdAt.toEpochMilli() + "_" + id;
        }

        static Cursor parse(String raw) {
            int split = raw.indexOf('_');
            if (split < 1) {
                throw ApiException.validation("Invalid cursor", List.of(new ErrorDetail("cursor", "invalid")));
            }
            try {
                return new Cursor(
                        Instant.ofEpochMilli(Long.parseLong(raw.substring(0, split))), UUID.fromString(raw.substring(split + 1)));
            } catch (RuntimeException e) {
                throw ApiException.validation("Invalid cursor", List.of(new ErrorDetail("cursor", "invalid")));
            }
        }
    }
}
