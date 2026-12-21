package com.kyc.services;

import com.kyc.config.KycProperties;
import com.kyc.dto.documentia.DocumentIaCatalogResponse;
import com.kyc.dto.idv.IdvPolicyResponse;
import com.kyc.dto.idv.IdvPolicyVersionList;
import com.kyc.dto.idv.PublishIdvPolicyRequest;
import com.kyc.entities.AuditEvent;
import com.kyc.entities.IdvPolicy;
import com.kyc.entities.IdvPolicyDocument;
import com.kyc.entities.Integration;
import com.kyc.entities.User;
import com.kyc.enums.IdentityScreeningEffect;
import com.kyc.enums.ProductCode;
import com.kyc.enums.VerificationDecision;
import com.kyc.repositories.AuditEventRepository;
import com.kyc.repositories.IdvPolicyDocumentRepository;
import com.kyc.repositories.IdvPolicyRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.UserRepository;
import com.kyc.services.IdvDecisionEngine.DecisionProfile;
import com.kyc.services.documentia.SchemaRegistry;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdvPolicyService {

    public static final double OCR_MIN = IdvDecisionEngine.LOW_OCR_CONFIDENCE;
    public static final double OCR_MAX = 0.95;
    public static final double LIVENESS_MIN = IdvDecisionEngine.LIVENESS_PASS;
    public static final double LIVENESS_MAX = 0.99;
    public static final double FACE_FAIL_MIN = IdvDecisionEngine.FACE_MATCH_FAIL;
    public static final double FACE_FAIL_MAX = 0.89;
    public static final double FACE_PASS_MIN = IdvDecisionEngine.FACE_MATCH_PASS;
    public static final double FACE_PASS_MAX = 0.99;
    public static final int TTL_MIN = 900;
    public static final int TTL_MAX = 259_200;
    public static final int ATTEMPTS_MIN = 1;
    public static final int ATTEMPTS_MAX = 5;
    public static final int PLATFORM_ATTEMPTS = 3;

    private static final IdvPolicyResponse.Bounds BOUNDS = new IdvPolicyResponse.Bounds(
            new double[] {OCR_MIN, OCR_MAX},
            new double[] {LIVENESS_MIN, LIVENESS_MAX},
            new double[] {FACE_FAIL_MIN, FACE_FAIL_MAX},
            new double[] {FACE_PASS_MIN, FACE_PASS_MAX},
            new int[] {TTL_MIN, TTL_MAX},
            new int[] {ATTEMPTS_MIN, ATTEMPTS_MAX},
            new int[] {ATTEMPTS_MIN, ATTEMPTS_MAX},
            new int[] {DeviceRiskService.WINDOW_MIN, DeviceRiskService.WINDOW_MAX},
            new int[] {DeviceRiskService.DEVICE_MIN, DeviceRiskService.DEVICE_MAX},
            new int[] {DeviceRiskService.IP_MIN, DeviceRiskService.IP_MAX},
            new int[] {DeviceRiskService.ACCOUNT_MIN, DeviceRiskService.ACCOUNT_MAX},
            new int[] {DossierRetention.MONTHS_MIN, DossierRetention.MONTHS_MAX});

    private final IdvPolicyRepository policies;
    private final IdvPolicyDocumentRepository documents;
    private final IntegrationRepository integrations;
    private final SchemaRegistry registry;
    private final AuditEventRepository auditEvents;
    private final UserRepository users;
    private final KycProperties properties;
    private final PlatformFloorService floors;

    public IdvPolicyService(
            IdvPolicyRepository policies,
            IdvPolicyDocumentRepository documents,
            IntegrationRepository integrations,
            SchemaRegistry registry,
            AuditEventRepository auditEvents,
            UserRepository users,
            KycProperties properties,
            PlatformFloorService floors) {
        this.policies = policies;
        this.documents = documents;
        this.integrations = integrations;
        this.registry = registry;
        this.auditEvents = auditEvents;
        this.users = users;
        this.properties = properties;
        this.floors = floors;
    }

    public record Creation(int linkTtlSeconds, UUID policyId, Integer policyVersion, int retentionMonths) {}

    public record Applied(
            DecisionProfile profile,
            Set<String> acceptedCodes,
            int maxCaptureAttempts,
            int maxLivenessAttempts,
            boolean reviewOnCaptureExhausted,
            boolean screeningEnabled,
            IdentityScreeningEffect screeningOnMatch,
            boolean enrollmentEnabled,
            int velocityWindowSeconds,
            int velocityDeviceMax,
            int velocityIpMax,
            int velocityAccountMax,
            int retentionMonths) {}

    @Transactional(readOnly = true)
    public IdvPolicyResponse effective(UUID organizationId, UUID integrationId) {
        Integration integration = requireLive(organizationId, integrationId);
        return policies
                .findByIntegrationIdAndActiveTrue(integration.getId())
                .map(policy -> toResponse(policy, codesOf(policy.getId())))
                .orElseGet(this::platformResponse);
    }

    @Transactional(readOnly = true)
    public IdvPolicyVersionList versions(UUID organizationId, UUID integrationId) {
        Integration integration = requireLive(organizationId, integrationId);
        List<IdvPolicyVersionList.Item> items = policies.findByIntegrationIdOrderByVersionDesc(integration.getId()).stream()
                .map(policy -> new IdvPolicyVersionList.Item(policy.getVersion(), policy.getPublishedAt(), policy.isActive()))
                .toList();
        return new IdvPolicyVersionList(items);
    }

    @Transactional(readOnly = true)
    public Creation creation(Integration integration) {
        if (integration == null || !integration.isLive() || integration.getProduct() != ProductCode.IDENTITY) {
            return new Creation(
                    floors.current().identity().ttl(), null, null, DossierRetention.MONTHS_DEFAULT);
        }
        return policies
                .findByIntegrationIdAndActiveTrue(integration.getId())
                .map(policy -> new Creation(
                        policy.getLinkTtlSeconds(),
                        policy.getId(),
                        policy.getVersion(),
                        policy.getRetentionMonths()))
                .orElseGet(() -> new Creation(
                        floors.current().identity().ttl(), null, null, DossierRetention.MONTHS_DEFAULT));
    }

    @Transactional(readOnly = true)
    public Applied applied(UUID policyId) {
        if (policyId == null) {
            return platformApplied();
        }
        return policies.findById(policyId).map(this::appliedOf).orElseGet(this::platformApplied);
    }

    @Transactional
    public IdvPolicyResponse publish(UUID organizationId, UUID userId, PublishIdvPolicyRequest request) {
        Checked checked = check(request);
        Integration integration = requireLive(organizationId, request == null ? null : request.integrationId());
        Optional<IdvPolicy> current = policies.findByIntegrationIdAndActiveTrue(integration.getId());
        int next = policies
                .findTopByIntegrationIdOrderByVersionDesc(integration.getId())
                .map(policy -> policy.getVersion() + 1)
                .orElse(1);
        if (current.isPresent()) {
            current.get().retire();
            policies.saveAndFlush(current.get());
        }
        Instant now = Instant.now();
        IdvPolicy policy = new IdvPolicy(
                UUID.randomUUID(),
                organizationId,
                integration.getId(),
                next,
                checked.expired(),
                checked.attempts(),
                scale(checked.ocr()),
                scale(checked.liveness()),
                scale(checked.faceFail()),
                scale(checked.facePass()),
                checked.ttl(),
                checked.captures(),
                checked.livenessAttempts(),
                checked.screeningEnabled(),
                checked.screeningOnMatch(),
                checked.enrollmentEnabled(),
                VerificationDecision.REVIEW,
                checked.window(),
                checked.deviceMax(),
                checked.ipMax(),
                checked.accountMax(),
                new BigDecimal("0.900"),
                userId,
                now,
                checked.retention());
        policies.save(policy);
        for (String code : checked.codes()) {
            documents.save(new IdvPolicyDocument(policy.getId(), code));
        }
        auditEvents.save(new AuditEvent(
                organizationId,
                "user",
                userId,
                "idv.policy.published",
                "idv_policy",
                policy.getId(),
                "{\"version\":" + next + ",\"integration_id\":\"" + integration.getId() + "\"}",
                now));
        return toResponse(policy, checked.codes());
    }

    private Applied appliedOf(IdvPolicy policy) {
        return new Applied(
                new DecisionProfile(
                        policy.getExpiredOutcome(),
                        policy.getOcrReviewAt().doubleValue(),
                        policy.getLivenessPassAt().doubleValue(),
                        policy.getFaceMatchFailAt().doubleValue(),
                        policy.getFaceMatchPassAt().doubleValue()),
                codesOf(policy.getId()),
                policy.getMaxCaptureAttempts(),
                policy.getMaxLivenessAttempts(),
                policy.getAttemptsOutcome() == VerificationDecision.REVIEW,
                policy.isScreeningEnabled(),
                policy.getScreeningOnMatch(),
                policy.isEnrollmentEnabled(),
                policy.getVelocityWindowSeconds(),
                policy.getVelocityDeviceMax(),
                policy.getVelocityIpMax(),
                policy.getVelocityAccountMax(),
                policy.getRetentionMonths());
    }

    private Applied platformApplied() {
        PlatformFloorService.Identity identity = floors.current().identity();
        return new Applied(
                new DecisionProfile(
                        VerificationDecision.DECLINED,
                        identity.ocr(),
                        identity.liveness(),
                        identity.faceFail(),
                        identity.facePass()),
                null,
                identity.captureAttempts(),
                identity.livenessAttempts(),
                false,
                false,
                IdentityScreeningEffect.REVIEW,
                false,
                DeviceRiskService.WINDOW_DEFAULT,
                DeviceRiskService.DEVICE_DEFAULT,
                DeviceRiskService.IP_DEFAULT,
                DeviceRiskService.ACCOUNT_DEFAULT,
                DossierRetention.MONTHS_DEFAULT);
    }

    private IdvPolicyResponse platformResponse() {
        PlatformFloorService.Identity identity = floors.current().identity();
        DecisionProfile profile = new DecisionProfile(
                VerificationDecision.DECLINED,
                identity.ocr(),
                identity.liveness(),
                identity.faceFail(),
                identity.facePass());
        return new IdvPolicyResponse(
                "platform",
                null,
                null,
                null,
                new IdvPolicyResponse.Profile(
                        profile.expiredOutcome().name(),
                        VerificationDecision.DECLINED.name(),
                        profile.ocrReviewAt(),
                        profile.livenessPassAt(),
                        profile.faceMatchFailAt(),
                        profile.faceMatchPassAt()),
                catalog(null),
                new IdvPolicyResponse.Flow(
                        identity.ttl(),
                        identity.captureAttempts(),
                        identity.livenessAttempts(),
                        properties.consentTextVersion()),
                new IdvPolicyResponse.Screening(false, IdentityScreeningEffect.REVIEW.json()),
                new IdvPolicyResponse.Enrollment(false),
                platformDevice(),
                DossierRetention.MONTHS_DEFAULT,
                BOUNDS);
    }

    private IdvPolicyResponse toResponse(IdvPolicy policy, Set<String> codes) {
        return new IdvPolicyResponse(
                "organization",
                policy.getVersion(),
                policy.getPublishedAt(),
                publisherName(policy.getPublishedBy()),
                new IdvPolicyResponse.Profile(
                        policy.getExpiredOutcome().name(),
                        policy.getAttemptsOutcome().name(),
                        policy.getOcrReviewAt().doubleValue(),
                        policy.getLivenessPassAt().doubleValue(),
                        policy.getFaceMatchFailAt().doubleValue(),
                        policy.getFaceMatchPassAt().doubleValue()),
                catalog(codes),
                new IdvPolicyResponse.Flow(
                        policy.getLinkTtlSeconds(),
                        policy.getMaxCaptureAttempts(),
                        policy.getMaxLivenessAttempts(),
                        properties.consentTextVersion()),
                new IdvPolicyResponse.Screening(
                        policy.isScreeningEnabled(), policy.getScreeningOnMatch().json()),
                new IdvPolicyResponse.Enrollment(policy.isEnrollmentEnabled()),
                new IdvPolicyResponse.Device(
                        policy.getVelocityWindowSeconds(),
                        policy.getVelocityDeviceMax(),
                        policy.getVelocityIpMax(),
                        policy.getVelocityAccountMax()),
                policy.getRetentionMonths(),
                BOUNDS);
    }

    private Set<String> codesOf(UUID policyId) {
        Set<String> codes = new LinkedHashSet<>();
        for (IdvPolicyDocument row : documents.findByPolicyId(policyId)) {
            codes.add(row.getDefinitionCode());
        }
        return Set.copyOf(codes);
    }

    private String publisherName(UUID userId) {
        return users.findById(userId).map(IdvPolicyService::nameOf).orElse(null);
    }

    private static String nameOf(User user) {
        String first = user.getFirstName() == null ? "" : user.getFirstName().trim();
        String last = user.getLastName() == null ? "" : user.getLastName().trim();
        String name = (first + " " + last).trim();
        return name.isBlank() ? user.getEmail() : name;
    }

    private List<IdvPolicyResponse.Document> catalog(Set<String> enabled) {
        Map<String, CatalogRow> grouped = new LinkedHashMap<>();
        for (DocumentIaCatalogResponse.Schema schema : registry.catalog().schemas()) {
            grouped.compute(schema.code(), (code, row) -> {
                CatalogRow current = row == null
                        ? new CatalogRow(schema.code(), schema.documentType(), schema.country())
                        : row;
                if (!current.sides.contains(schema.side())) {
                    current.sides.add(schema.side());
                }
                return current;
            });
        }
        List<IdvPolicyResponse.Document> out = new ArrayList<>();
        for (CatalogRow row : grouped.values()) {
            row.sides.sort(IdvPolicyService::sideOrder);
            boolean on = enabled == null || enabled.contains(row.code);
            out.add(new IdvPolicyResponse.Document(row.code, row.documentType, row.country, List.copyOf(row.sides), on));
        }
        return List.copyOf(out);
    }

    private Set<String> activeCodes() {
        Set<String> codes = new LinkedHashSet<>();
        for (IdvPolicyResponse.Document document : catalog(null)) {
            codes.add(document.code());
        }
        return codes;
    }

    private Integration requireLive(UUID organizationId, UUID integrationId) {
        if (integrationId == null) {
            throw ApiException.validation(
                    "integration_id is required", List.of(new ErrorDetail("integration_id", "required")));
        }
        Integration integration = integrations
                .findByIdAndOrganizationId(integrationId, organizationId)
                .orElseThrow(() -> ApiException.validation(
                        "Integration not found", List.of(new ErrorDetail("integration_id", "invalid"))));
        if (integration.getProduct() != ProductCode.IDENTITY || !integration.isLive()) {
            throw ApiException.validation(
                    "Production integration required", List.of(new ErrorDetail("integration_id", "invalid")));
        }
        return integration;
    }

    private Checked check(PublishIdvPolicyRequest request) {
        List<ErrorDetail> errors = new ArrayList<>();
        PublishIdvPolicyRequest.Profile profile = request == null ? null : request.profile();
        PublishIdvPolicyRequest.Flow flow = request == null ? null : request.flow();
        VerificationDecision expired = outcome(profile == null ? null : profile.expiredOutcome(), "expired_outcome", errors);
        if (expired == VerificationDecision.REVIEW) {
            errors.add(new ErrorDetail("expired_outcome", "not_allowed"));
        }
        VerificationDecision attempts =
                outcome(profile == null ? null : profile.attemptsOutcome(), "attempts_outcome", errors);
        double ocr = range(profile == null ? null : profile.ocrReviewAt(), "ocr_review_at", OCR_MIN, OCR_MAX, errors);
        double liveness =
                range(profile == null ? null : profile.livenessPassAt(), "liveness_pass_at", LIVENESS_MIN, LIVENESS_MAX, errors);
        double faceFail = range(
                profile == null ? null : profile.faceMatchFailAt(),
                "face_match_fail_at",
                FACE_FAIL_MIN,
                FACE_FAIL_MAX,
                errors);
        double facePass = range(
                profile == null ? null : profile.faceMatchPassAt(),
                "face_match_pass_at",
                FACE_PASS_MIN,
                FACE_PASS_MAX,
                errors);
        if (scale(faceFail).compareTo(scale(facePass)) >= 0) {
            errors.add(new ErrorDetail("face_match_fail_at", "order"));
        }
        int ttl = rangeInt(flow == null ? null : flow.linkTtlSeconds(), "link_ttl_seconds", TTL_MIN, TTL_MAX, errors);
        int captures = rangeInt(
                flow == null ? null : flow.maxCaptureAttempts(), "max_capture_attempts", ATTEMPTS_MIN, ATTEMPTS_MAX, errors);
        int livenessAttempts = rangeInt(
                flow == null ? null : flow.maxLivenessAttempts(),
                "max_liveness_attempts",
                ATTEMPTS_MIN,
                ATTEMPTS_MAX,
                errors);
        Set<String> codes = documentCodes(request == null ? null : request.documentCodes(), errors);
        PublishIdvPolicyRequest.Screening screening = request == null ? null : request.screening();
        boolean screeningEnabled = screening != null && Boolean.TRUE.equals(screening.enabled());
        IdentityScreeningEffect screeningOnMatch = screeningEffect(screening == null ? null : screening.onMatch(), errors);
        PublishIdvPolicyRequest.Enrollment enrollment = request == null ? null : request.enrollment();
        boolean enrollmentEnabled = enrollment != null && Boolean.TRUE.equals(enrollment.enabled());
        PublishIdvPolicyRequest.Device device = request == null ? null : request.device();
        int window = device == null
                ? DeviceRiskService.WINDOW_DEFAULT
                : rangeInt(
                        device.velocityWindowSeconds(),
                        "velocity_window_seconds",
                        DeviceRiskService.WINDOW_MIN,
                        DeviceRiskService.WINDOW_MAX,
                        errors);
        int deviceMax = device == null
                ? DeviceRiskService.DEVICE_DEFAULT
                : rangeInt(
                        device.velocityDeviceMax(),
                        "velocity_device_max",
                        DeviceRiskService.DEVICE_MIN,
                        DeviceRiskService.DEVICE_MAX,
                        errors);
        int ipMax = device == null
                ? DeviceRiskService.IP_DEFAULT
                : rangeInt(
                        device.velocityIpMax(),
                        "velocity_ip_max",
                        DeviceRiskService.IP_MIN,
                        DeviceRiskService.IP_MAX,
                        errors);
        int accountMax = device == null
                ? DeviceRiskService.ACCOUNT_DEFAULT
                : rangeInt(
                        device.velocityAccountMax(),
                        "velocity_account_max",
                        DeviceRiskService.ACCOUNT_MIN,
                        DeviceRiskService.ACCOUNT_MAX,
                        errors);
        int retention = retentionMonths(request == null ? null : request.retentionMonths(), errors);
        if (!errors.isEmpty()) {
            throw ApiException.unprocessable("validation_error", "Policy validation failed", errors);
        }
        return new Checked(
                expired,
                attempts,
                ocr,
                liveness,
                faceFail,
                facePass,
                ttl,
                captures,
                livenessAttempts,
                codes,
                screeningEnabled,
                screeningOnMatch,
                enrollmentEnabled,
                window,
                deviceMax,
                ipMax,
                accountMax,
                retention);
    }

    private static IdvPolicyResponse.Device platformDevice() {
        return new IdvPolicyResponse.Device(
                DeviceRiskService.WINDOW_DEFAULT,
                DeviceRiskService.DEVICE_DEFAULT,
                DeviceRiskService.IP_DEFAULT,
                DeviceRiskService.ACCOUNT_DEFAULT);
    }

    private static IdentityScreeningEffect screeningEffect(String raw, List<ErrorDetail> errors) {
        if (raw == null || raw.isBlank()) {
            return IdentityScreeningEffect.REVIEW;
        }
        IdentityScreeningEffect effect = IdentityScreeningEffect.parse(raw);
        if (effect == null) {
            errors.add(new ErrorDetail("on_match", "invalid"));
            return IdentityScreeningEffect.REVIEW;
        }
        return effect;
    }

    private Set<String> documentCodes(List<String> requested, List<ErrorDetail> errors) {
        if (requested == null || requested.isEmpty()) {
            errors.add(new ErrorDetail("document_codes", "empty"));
            return Set.of();
        }
        Set<String> active = activeCodes();
        Set<String> codes = new LinkedHashSet<>();
        for (String raw : requested) {
            String code = raw == null ? "" : raw.trim();
            if (code.isEmpty() || !active.contains(code)) {
                errors.add(new ErrorDetail("document_codes", "unknown"));
                return Set.of();
            }
            codes.add(code);
        }
        if (codes.isEmpty()) {
            errors.add(new ErrorDetail("document_codes", "empty"));
        }
        return Set.copyOf(codes);
    }

    private static VerificationDecision outcome(String raw, String field, List<ErrorDetail> errors) {
        if (raw == null || raw.isBlank()) {
            errors.add(new ErrorDetail(field, "invalid"));
            return VerificationDecision.DECLINED;
        }
        try {
            VerificationDecision decision = VerificationDecision.valueOf(raw.trim().toUpperCase(Locale.ROOT));
            if (decision != VerificationDecision.DECLINED && decision != VerificationDecision.REVIEW) {
                errors.add(new ErrorDetail(field, "invalid"));
                return VerificationDecision.DECLINED;
            }
            return decision;
        } catch (IllegalArgumentException ex) {
            errors.add(new ErrorDetail(field, "invalid"));
            return VerificationDecision.DECLINED;
        }
    }

    private static double range(Double value, String field, double min, double max, List<ErrorDetail> errors) {
        if (value == null || !Double.isFinite(value)) {
            errors.add(new ErrorDetail(field, "invalid"));
            return min;
        }
        BigDecimal scaled = scale(value);
        if (scaled.compareTo(scale(min)) < 0) {
            errors.add(new ErrorDetail(field, "below_minimum"));
        } else if (scaled.compareTo(scale(max)) > 0) {
            errors.add(new ErrorDetail(field, "above_maximum"));
        }
        return value;
    }

    private static int rangeInt(Integer value, String field, int min, int max, List<ErrorDetail> errors) {
        if (value == null) {
            errors.add(new ErrorDetail(field, "invalid"));
            return min;
        }
        if (value < min) {
            errors.add(new ErrorDetail(field, "below_minimum"));
        } else if (value > max) {
            errors.add(new ErrorDetail(field, "above_maximum"));
        }
        return value;
    }

    private static BigDecimal scale(double value) {
        return BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP);
    }

    private static int sideOrder(String left, String right) {
        return Integer.compare(sideRank(left), sideRank(right));
    }

    private static int sideRank(String side) {
        if ("FRONT".equals(side)) {
            return 0;
        }
        if ("BACK".equals(side)) {
            return 1;
        }
        return 2;
    }

    private record CatalogRow(String code, String documentType, String country, List<String> sides) {
        private CatalogRow(String code, String documentType, String country) {
            this(code, documentType, country, new ArrayList<>());
        }
    }

    private record Checked(
            VerificationDecision expired,
            VerificationDecision attempts,
            double ocr,
            double liveness,
            double faceFail,
            double facePass,
            int ttl,
            int captures,
            int livenessAttempts,
            Set<String> codes,
            boolean screeningEnabled,
            IdentityScreeningEffect screeningOnMatch,
            boolean enrollmentEnabled,
            int window,
            int deviceMax,
            int ipMax,
            int accountMax,
            int retention) {}

    private static int retentionMonths(Integer raw, List<ErrorDetail> errors) {
        if (raw == null) {
            return DossierRetention.MONTHS_DEFAULT;
        }
        if (raw < DossierRetention.MONTHS_MIN) {
            errors.add(new ErrorDetail("retention_months", "below_minimum"));
        } else if (raw > DossierRetention.MONTHS_MAX) {
            errors.add(new ErrorDetail("retention_months", "above_maximum"));
        }
        return raw;
    }
}
