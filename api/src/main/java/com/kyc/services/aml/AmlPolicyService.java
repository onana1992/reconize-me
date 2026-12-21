package com.kyc.services.aml;

import com.kyc.entities.AmlPolicyEntity;
import com.kyc.entities.AuditEvent;
import com.kyc.entities.Integration;
import com.kyc.entities.User;
import com.kyc.enums.AmlCategory;
import com.kyc.enums.AmlOnMatch;
import com.kyc.enums.IntegrationMode;
import com.kyc.enums.ProductCode;
import com.kyc.repositories.AmlPolicyRepository;
import com.kyc.repositories.AuditEventRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.UserRepository;
import com.kyc.services.PlatformFloorService;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AmlPolicyService {

    private final AmlPolicyRepository policies;
    private final IntegrationRepository integrations;
    private final AuditEventRepository auditEvents;
    private final UserRepository users;
    private final PlatformFloorService floors;

    public AmlPolicyService(
            AmlPolicyRepository policies,
            IntegrationRepository integrations,
            AuditEventRepository auditEvents,
            UserRepository users,
            PlatformFloorService floors) {
        this.policies = policies;
        this.integrations = integrations;
        this.auditEvents = auditEvents;
        this.users = users;
        this.floors = floors;
    }

    public AmlPolicy platformPolicy() {
        PlatformFloorService.Aml aml = floors.current().aml();
        return new AmlPolicy(
                "aml-policy-0",
                aml.review(),
                aml.confirm(),
                EnumSet.allOf(AmlCategory.class),
                false,
                AmlOnMatch.REVIEW,
                null,
                null);
    }

    @Transactional(readOnly = true)
    public String publisherName(UUID userId) {
        if (userId == null) {
            return null;
        }
        return users.findById(userId).map(AmlPolicyService::nameOf).orElse(null);
    }

    private static String nameOf(User user) {
        String first = user.getFirstName() == null ? "" : user.getFirstName().trim();
        String last = user.getLastName() == null ? "" : user.getLastName().trim();
        String name = (first + " " + last).trim();
        return name.isBlank() ? user.getEmail() : name;
    }

    @Transactional(readOnly = true)
    public AmlPolicy effective(Integration integration) {
        if (integration == null || !integration.isLive() || integration.getProduct() != ProductCode.AML) {
            return platformPolicy();
        }
        return policies.findByIntegrationIdAndActiveTrue(integration.getId())
                .map(AmlPolicyService::toPolicy)
                .orElseGet(this::platformPolicy);
    }

    public record Attachment(AmlPolicy policy, Integration integration) {}

    @Transactional(readOnly = true)
    public Attachment attachment(Integration identity) {
        if (identity == null) {
            return new Attachment(platformPolicy(), null);
        }
        for (AmlPolicyEntity row : policies
                .findByOrganizationIdAndActiveTrueAndAttachToIdentityTrueOrderByPublishedAtDesc(
                        identity.getOrganizationId())) {
            if (row.getIntegrationId() == null) {
                continue;
            }
            Integration aml = integrations
                    .findByIdAndOrganizationId(row.getIntegrationId(), identity.getOrganizationId())
                    .orElse(null);
            if (aml == null || aml.getProduct() != ProductCode.AML || aml.isLive() != identity.isLive()) {
                continue;
            }
            return new Attachment(toPolicy(row), aml);
        }
        return new Attachment(platformPolicy(), null);
    }

    @Transactional(readOnly = true)
    public List<AmlPolicyEntity> versions(UUID organizationId, UUID integrationId) {
        Integration integration = requireLive(organizationId, integrationId);
        return policies.findByIntegrationIdOrderByVersionDesc(integration.getId());
    }

    @Transactional
    public AmlPolicyEntity publish(UUID organizationId, UUID actorId, PublishCommand command) {
        BigDecimal review = scale(command.reviewThreshold(), "review_threshold");
        BigDecimal confirm = scale(command.confirmThreshold(), "confirm_threshold");
        if (review.compareTo(new BigDecimal("0.500")) < 0 || review.compareTo(new BigDecimal("0.850")) > 0) {
            throw ApiException.validation("Invalid review threshold", List.of(new ErrorDetail("review_threshold", "invalid")));
        }
        PlatformFloorService.Aml platform = floors.current().aml();
        if (confirm.compareTo(platform.confirmFloor()) < 0
                || confirm.compareTo(BigDecimal.ONE) > 0
                || confirm.compareTo(review) <= 0) {
            throw ApiException.validation(
                    "Invalid confirm threshold", List.of(new ErrorDetail("confirm_threshold", "invalid")));
        }
        Set<AmlCategory> categories = parseCategories(command.categories());
        if (platform.sanctionRequired() && !categories.contains(AmlCategory.SANCTION)) {
            throw ApiException.validation("Sanction is required", List.of(new ErrorDetail("categories", "required")));
        }
        AmlOnMatch onMatch = command.onMatch() == null ? AmlOnMatch.REVIEW : command.onMatch();
        UUID testIntegration = integration(organizationId, command.testIntegrationId(), IntegrationMode.TEST);
        UUID liveIntegration = integration(organizationId, command.liveIntegrationId(), IntegrationMode.LIVE);
        Integration owner = requireLive(organizationId, command.integrationId());
        int next = policies.findTopByIntegrationIdOrderByVersionDesc(owner.getId())
                .map(row -> row.getVersion() + 1)
                .orElse(1);
        policies.findByIntegrationIdAndActiveTrue(owner.getId()).ifPresent(current -> {
            current.retire();
            policies.saveAndFlush(current);
        });
        Instant now = Instant.now();
        AmlPolicyEntity saved = policies.save(new AmlPolicyEntity(
                UUID.randomUUID(),
                organizationId,
                owner.getId(),
                next,
                review,
                confirm,
                join(categories),
                command.attachToIdentity(),
                onMatch,
                testIntegration,
                liveIntegration,
                actorId,
                now,
                retentionMonths(command.retentionMonths())));
        auditEvents.save(new AuditEvent(
                organizationId,
                "user",
                actorId,
                "aml_policy.published",
                "aml_policy",
                saved.getId(),
                "{\"version\":" + next + ",\"integration_id\":\"" + owner.getId() + "\"}",
                now));
        return saved;
    }

    public static AmlPolicy toPolicy(AmlPolicyEntity row) {
        return new AmlPolicy(
                "aml-policy-" + row.getVersion(),
                row.getReviewThreshold(),
                row.getConfirmThreshold(),
                parseStored(row.getCategories()),
                row.isAttachToIdentity(),
                row.getOnMatch(),
                row.getTestIntegrationId(),
                row.getLiveIntegrationId(),
                row.getRetentionMonths());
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
        if (integration.getProduct() != ProductCode.AML || integration.getMode() != IntegrationMode.LIVE) {
            throw ApiException.validation(
                    "Production integration required", List.of(new ErrorDetail("integration_id", "invalid")));
        }
        return integration;
    }

    private UUID integration(UUID organizationId, UUID id, IntegrationMode mode) {
        if (id == null) {
            return null;
        }
        Integration integration = integrations
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> ApiException.validation(
                        "Integration not found", List.of(new ErrorDetail("integration_id", "invalid"))));
        if (integration.getProduct() != ProductCode.AML || integration.getMode() != mode) {
            throw ApiException.validation("Integration mode", List.of(new ErrorDetail("integration_id", "invalid")));
        }
        return id;
    }

    private static Set<AmlCategory> parseCategories(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            throw ApiException.validation("Categories are required", List.of(new ErrorDetail("categories", "required")));
        }
        Set<AmlCategory> categories = EnumSet.noneOf(AmlCategory.class);
        for (String item : raw) {
            AmlCategory category = AmlCategory.parse(item);
            if (category == null) {
                throw ApiException.validation("Unknown category", List.of(new ErrorDetail("categories", "invalid")));
            }
            categories.add(category);
        }
        return categories;
    }

    private static Set<AmlCategory> parseStored(String raw) {
        Set<AmlCategory> categories = EnumSet.noneOf(AmlCategory.class);
        for (String item : raw.split(",")) {
            AmlCategory category = AmlCategory.parse(item);
            if (category != null) {
                categories.add(category);
            }
        }
        return categories;
    }

    private static String join(Set<AmlCategory> categories) {
        List<String> names = new ArrayList<>();
        for (AmlCategory category : AmlCategory.values()) {
            if (categories.contains(category)) {
                names.add(category.json());
            }
        }
        return String.join(",", names);
    }

    private static BigDecimal scale(BigDecimal value, String field) {
        if (value == null) {
            throw ApiException.validation("Threshold is required", List.of(new ErrorDetail(field, "required")));
        }
        return value.setScale(3, java.math.RoundingMode.HALF_UP);
    }

    public record PublishCommand(
            UUID integrationId,
            BigDecimal reviewThreshold,
            BigDecimal confirmThreshold,
            List<String> categories,
            boolean attachToIdentity,
            AmlOnMatch onMatch,
            UUID testIntegrationId,
            UUID liveIntegrationId,
            Integer retentionMonths) {}

    private static int retentionMonths(Integer raw) {
        if (raw == null) {
            return com.kyc.services.DossierRetention.MONTHS_DEFAULT;
        }
        if (raw < com.kyc.services.DossierRetention.MONTHS_MIN || raw > com.kyc.services.DossierRetention.MONTHS_MAX) {
            throw ApiException.validation(
                    "Retention must be between 1 and 60 months",
                    List.of(new ErrorDetail("retention_months", "invalid")));
        }
        return raw;
    }
}
