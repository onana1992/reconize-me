package com.kyc.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.dto.admin.ExtractReasonRequest;
import com.kyc.dto.admin.StaffExtractResponses.Applicant;
import com.kyc.dto.admin.StaffExtractResponses.AuthenticationExtract;
import com.kyc.dto.admin.StaffExtractResponses.ClientAudit;
import com.kyc.dto.admin.StaffExtractResponses.EnrollmentExtract;
import com.kyc.dto.admin.StaffExtractResponses.Hit;
import com.kyc.dto.admin.StaffExtractResponses.MediaLink;
import com.kyc.dto.admin.StaffExtractResponses.ScreeningExtract;
import com.kyc.dto.admin.StaffExtractResponses.Subject;
import com.kyc.dto.admin.StaffExtractResponses.VerificationExtract;
import com.kyc.entities.AuditEvent;
import com.kyc.entities.AuthenticationSession;
import com.kyc.entities.Enrollment;
import com.kyc.entities.Screening;
import com.kyc.entities.ScreeningHit;
import com.kyc.entities.StaffMediaGrant;
import com.kyc.entities.Verification;
import com.kyc.entities.VerificationMedia;
import com.kyc.enums.Enums;
import com.kyc.enums.MediaKind;
import com.kyc.enums.MediaStatus;
import com.kyc.ports.ObjectStoragePort;
import com.kyc.repositories.AuditEventRepository;
import com.kyc.repositories.AuthenticationMediaRepository;
import com.kyc.repositories.AuthenticationRepository;
import com.kyc.repositories.EnrollmentRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.repositories.ScreeningHitRepository;
import com.kyc.repositories.ScreeningRepository;
import com.kyc.repositories.StaffMediaGrantRepository;
import com.kyc.repositories.VerificationMediaRepository;
import com.kyc.repositories.VerificationRepository;
import com.kyc.security.StaffPrincipal;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffExtractService {

    public static final String EXTRACT_OPENED = "staff.extract_opened";
    public static final String MEDIA_OPENED = "staff.media_opened";

    private static final Duration MEDIA_TTL = Duration.ofMinutes(2);
    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 100;
    private static final List<String> IDENTITY_KEYS = List.of(
            "first_name",
            "last_name",
            "birth_date",
            "document_type",
            "document_country",
            "issuing_jurisdiction",
            "document_number",
            "expiration_date");
    private static final List<MediaKind> VERIFICATION_KINDS =
            List.of(MediaKind.DOCUMENT, MediaKind.DOCUMENT_BACK, MediaKind.SELFIE);

    private final StaffAuditService audit;
    private final VerificationRepository verifications;
    private final VerificationMediaRepository verificationMedia;
    private final AuthenticationRepository authentications;
    private final AuthenticationMediaRepository authenticationMedia;
    private final EnrollmentRepository enrollments;
    private final ScreeningRepository screenings;
    private final ScreeningHitRepository hits;
    private final OrganizationRepository organizations;
    private final AuditEventRepository clientAudit;
    private final StaffMediaGrantRepository grants;
    private final ObjectStoragePort objectStorage;
    private final ObjectMapper objectMapper;
    private final SecureRandom random = new SecureRandom();

    public StaffExtractService(
            StaffAuditService audit,
            VerificationRepository verifications,
            VerificationMediaRepository verificationMedia,
            AuthenticationRepository authentications,
            AuthenticationMediaRepository authenticationMedia,
            EnrollmentRepository enrollments,
            ScreeningRepository screenings,
            ScreeningHitRepository hits,
            OrganizationRepository organizations,
            AuditEventRepository clientAudit,
            StaffMediaGrantRepository grants,
            ObjectStoragePort objectStorage,
            ObjectMapper objectMapper) {
        this.audit = audit;
        this.verifications = verifications;
        this.verificationMedia = verificationMedia;
        this.authentications = authentications;
        this.authenticationMedia = authenticationMedia;
        this.enrollments = enrollments;
        this.screenings = screenings;
        this.hits = hits;
        this.organizations = organizations;
        this.clientAudit = clientAudit;
        this.grants = grants;
        this.objectStorage = objectStorage;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public VerificationExtract openVerification(StaffPrincipal staff, UUID id, ExtractReasonRequest body) {
        requireReader(staff);
        String reason = reason(body);
        Verification row = verifications.findById(id).orElseThrow(() -> ApiException.notFound("Verification not found"));
        audit.record(
                staff.id(),
                EXTRACT_OPENED,
                "verification",
                id.toString(),
                row.getOrganizationId(),
                reason,
                Map.of("verification_id", id.toString()));
        List<MediaLink> media = new ArrayList<>();
        for (MediaKind kind : VERIFICATION_KINDS) {
            verificationMedia
                    .findFirstByVerificationIdAndKindAndStatusOrderByAttemptDesc(id, kind, MediaStatus.ACCEPTED)
                    .ifPresent(item -> media.add(mint(staff, row.getOrganizationId(), "verification", id, kindName(kind), item)));
        }
        return new VerificationExtract(
                row.getId(),
                row.getOrganizationId(),
                new Applicant(row.getApplicantFirstName(), row.getApplicantLastName(), row.getApplicantEmail()),
                identity(row.getExtractedIdentity()),
                List.copyOf(media));
    }

    @Transactional
    public AuthenticationExtract openAuthentication(StaffPrincipal staff, UUID id, ExtractReasonRequest body) {
        requireReader(staff);
        String reason = reason(body);
        AuthenticationSession row =
                authentications.findById(id).orElseThrow(() -> ApiException.notFound("Authentication not found"));
        audit.record(
                staff.id(),
                EXTRACT_OPENED,
                "authentication",
                id.toString(),
                row.getOrganizationId(),
                reason,
                Map.of("authentication_id", id.toString()));
        MediaLink capture = authenticationMedia
                .findFirstByAuthenticationIdAndKindAndStatusOrderByAttemptDesc(id, MediaKind.SELFIE, MediaStatus.ACCEPTED)
                .map(item -> mint(staff, row.getOrganizationId(), "authentication", id, "capture", item.getObjectKey(), item.getContentType()))
                .orElse(null);
        MediaLink reference = enrollments
                .findById(row.getEnrollmentId())
                .flatMap(this::referenceMedia)
                .map(item -> mint(staff, row.getOrganizationId(), "authentication", id, "reference", item))
                .orElse(null);
        return new AuthenticationExtract(row.getId(), row.getOrganizationId(), row.getEnrollmentId(), capture, reference);
    }

    @Transactional
    public EnrollmentExtract openEnrollment(StaffPrincipal staff, UUID id, ExtractReasonRequest body) {
        requireReader(staff);
        String reason = reason(body);
        Enrollment row = enrollments.findById(id).orElseThrow(() -> ApiException.notFound("Enrollment not found"));
        audit.record(
                staff.id(),
                EXTRACT_OPENED,
                "enrollment",
                id.toString(),
                row.getOrganizationId(),
                reason,
                Map.of("enrollment_id", id.toString()));
        MediaLink reference = referenceMedia(row)
                .map(item -> mint(staff, row.getOrganizationId(), "enrollment", id, "reference", item))
                .orElse(null);
        return new EnrollmentExtract(row.getId(), row.getOrganizationId(), row.getSourceVerificationId(), reference);
    }

    @Transactional
    public ScreeningExtract openScreening(StaffPrincipal staff, UUID id, ExtractReasonRequest body) {
        requireReader(staff);
        String reason = reason(body);
        Screening row = screenings.findById(id).orElseThrow(() -> ApiException.notFound("Screening not found"));
        audit.record(
                staff.id(),
                EXTRACT_OPENED,
                "screening",
                id.toString(),
                row.getOrganizationId(),
                reason,
                Map.of("screening_id", id.toString()));
        List<Hit> detailed = hits.findByScreeningIdOrderByScoreDescEntityIdAsc(id).stream()
                .map(this::hit)
                .toList();
        return new ScreeningExtract(row.getId(), row.getOrganizationId(), subject(row), detailed);
    }

    @Transactional(readOnly = true)
    public ClientAudit clientAudit(StaffPrincipal staff, UUID organizationId, String cursor, Integer limit) {
        requireReader(staff);
        if (!organizations.existsById(organizationId)) {
            throw ApiException.notFound("Organization not found");
        }
        int size = limit == null ? DEFAULT_LIMIT : Math.min(MAX_LIMIT, Math.max(1, limit));
        Long before = parseCursor(cursor);
        var page = PageRequest.of(0, size + 1);
        List<AuditEvent> rows = before == null
                ? clientAudit.findByOrganizationIdOrderByIdDesc(organizationId, page)
                : clientAudit.findByOrganizationIdAndIdLessThanOrderByIdDesc(organizationId, before, page);
        boolean more = rows.size() > size;
        List<AuditEvent> pageRows = more ? rows.subList(0, size) : rows;
        String next = more && !pageRows.isEmpty() ? String.valueOf(pageRows.get(pageRows.size() - 1).getId()) : null;
        List<ClientAudit.Item> events = pageRows.stream()
                .map(event -> new ClientAudit.Item(
                        event.getId(),
                        event.getAction(),
                        event.getActorType(),
                        event.getActorId(),
                        event.getResourceType(),
                        event.getResourceId(),
                        payloadNode(event.getPayload()),
                        event.getIpAddress(),
                        event.getCreatedAt()))
                .toList();
        return new ClientAudit(events, next);
    }

    @Transactional
    public OpenedMedia media(StaffPrincipal staff, String token) {
        requireReader(staff);
        if (token == null || !token.matches("[A-Za-z0-9_-]{16,64}")) {
            throw ApiException.notFound("Media not found");
        }
        Instant now = Instant.now();
        if (grants.consume(token, staff.id(), now) == 0) {
            throw ApiException.notFound("Media not found");
        }
        StaffMediaGrant grant = grants.findById(token).orElseThrow(() -> ApiException.notFound("Media not found"));
        audit.record(
                staff.id(),
                MEDIA_OPENED,
                grant.getResourceType(),
                grant.getResourceId(),
                grant.getOrganizationId(),
                null,
                Map.of("kind", grant.getKind()));
        byte[] body;
        try {
            body = objectStorage.read(grant.getObjectKey());
        } catch (RuntimeException ex) {
            throw ApiException.notFound("Media not found");
        }
        return new OpenedMedia(grant.getContentType(), body);
    }

    private MediaLink mint(StaffPrincipal staff, UUID organizationId, String resourceType, UUID resourceId, String kind, VerificationMedia item) {
        return mint(staff, organizationId, resourceType, resourceId, kind, item.getObjectKey(), item.getContentType());
    }

    private MediaLink mint(
            StaffPrincipal staff,
            UUID organizationId,
            String resourceType,
            UUID resourceId,
            String kind,
            String objectKey,
            String contentType) {
        Instant now = Instant.now();
        String token = newToken();
        String type = contentType == null || contentType.isBlank() ? MediaType.APPLICATION_OCTET_STREAM_VALUE : contentType;
        grants.save(new StaffMediaGrant(
                token,
                staff.id(),
                organizationId,
                objectKey,
                type,
                resourceType,
                resourceId.toString(),
                kind,
                now.plus(MEDIA_TTL),
                now));
        grants.flush();
        return new MediaLink(kind, "/v1/admin/media/" + token, now.plus(MEDIA_TTL));
    }

    private Optional<VerificationMedia> referenceMedia(Enrollment enrollment) {
        if (enrollment.getSourceVerificationId() == null) {
            return Optional.empty();
        }
        return verificationMedia.findFirstByVerificationIdAndKindAndStatusOrderByAttemptDesc(
                enrollment.getSourceVerificationId(), MediaKind.SELFIE, MediaStatus.ACCEPTED);
    }

    private Map<String, Object> identity(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            JsonNode node = objectMapper.readTree(json);
            if (!node.isObject()) {
                return Map.of();
            }
            Map<String, Object> out = new LinkedHashMap<>();
            for (String key : IDENTITY_KEYS) {
                JsonNode value = node.get(key);
                if (value != null && !value.isNull() && value.isValueNode()) {
                    out.put(key, value.isNumber() ? value.numberValue() : value.asText());
                }
            }
            return out;
        } catch (JsonProcessingException ex) {
            return Map.of();
        }
    }

    private Subject subject(Screening row) {
        return new Subject(
                row.getFirstName(),
                row.getMiddleName(),
                row.getLastName(),
                row.getDateOfBirth() == null ? null : row.getDateOfBirth().toString(),
                row.getNationality(),
                row.getCountryOfResidence(),
                row.getIdNumber(),
                row.getIdType());
    }

    private Hit hit(ScreeningHit row) {
        return new Hit(
                row.getEntityId(),
                row.getCategory().json(),
                csv(row.getCategories()),
                row.getScore(),
                row.getListedName(),
                row.getMatchedName(),
                strings(row.getAliasesJson()),
                strings(row.getBirthDatesJson()),
                strings(row.getCountriesJson()),
                strings(row.getDatasetsJson()),
                strings(row.getFeaturesJson()),
                Enums.json(row.getDisposition()));
    }

    private List<String> strings(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            JsonNode node = objectMapper.readTree(json);
            if (!node.isArray()) {
                return List.of();
            }
            List<String> out = new ArrayList<>();
            node.forEach(item -> {
                if (item.isValueNode() && !item.isNull()) {
                    out.add(item.asText());
                }
            });
            return out;
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }

    private static List<String> csv(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                out.add(trimmed);
            }
        }
        return out;
    }

    private JsonNode payloadNode(String payload) {
        try {
            return objectMapper.readTree(payload == null ? "{}" : payload);
        } catch (JsonProcessingException ex) {
            return objectMapper.createObjectNode();
        }
    }

    private String newToken() {
        byte[] bytes = new byte[18];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String kindName(MediaKind kind) {
        return kind.name().toLowerCase(java.util.Locale.ROOT);
    }

    private static void requireReader(StaffPrincipal staff) {
        if (staff == null
                || (!"conformite".equals(staff.role()) && !"administrateur".equals(staff.role()))) {
            throw ApiException.forbidden("forbidden", "Conformity role required");
        }
    }

    private static String reason(ExtractReasonRequest body) {
        String raw = body == null ? null : body.reason();
        if (raw == null || raw.isBlank()) {
            throw ApiException.validation("Reason is required", List.of(new ErrorDetail("reason", "required")));
        }
        String trimmed = raw.trim();
        if (trimmed.length() > 500) {
            throw ApiException.validation("Reason is too long", List.of(new ErrorDetail("reason", "size")));
        }
        return trimmed;
    }

    private static Long parseCursor(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(cursor);
        } catch (NumberFormatException ex) {
            throw ApiException.validation("Invalid cursor", List.of(new ErrorDetail("cursor", "invalid")));
        }
    }

    public record OpenedMedia(String contentType, byte[] body) {}
}
