package com.kyc.services;

import com.kyc.dto.admin.ExtractReasonRequest;
import com.kyc.dto.admin.StaffAdjustmentRequest;
import com.kyc.entities.ApiKey;
import com.kyc.entities.Membership;
import com.kyc.entities.Organization;
import com.kyc.entities.WebhookDelivery;
import com.kyc.enums.OrganizationStatus;
import com.kyc.enums.WebhookDeliveryStatus;
import com.kyc.ports.ConsoleSessionStore;
import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.MembershipRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.repositories.WebhookDeliveryRepository;
import com.kyc.security.StaffPrincipal;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffOperationsService {

    public static final long ADJUSTMENT_CAP_MINOR = 10_000_000L;

    private final OrganizationRepository organizations;
    private final MembershipRepository memberships;
    private final ConsoleSessionStore sessions;
    private final ApiKeyRepository apiKeys;
    private final WebhookDeliveryRepository deliveries;
    private final CreditService credits;
    private final StaffAuditService audit;

    public StaffOperationsService(
            OrganizationRepository organizations,
            MembershipRepository memberships,
            ConsoleSessionStore sessions,
            ApiKeyRepository apiKeys,
            WebhookDeliveryRepository deliveries,
            CreditService credits,
            StaffAuditService audit) {
        this.organizations = organizations;
        this.memberships = memberships;
        this.sessions = sessions;
        this.apiKeys = apiKeys;
        this.deliveries = deliveries;
        this.credits = credits;
        this.audit = audit;
    }

    @Transactional
    public void suspend(StaffPrincipal staff, UUID organizationId, ExtractReasonRequest body) {
        requireAdministrator(staff);
        String reason = reason(body);
        Organization organization = organization(organizationId);
        if (organization.getStatus() == OrganizationStatus.SUSPENDED) {
            throw ApiException.conflict("invalid_status", "Organization is already suspended");
        }
        organization.suspend();
        memberships.findByOrganizationIdOrderByCreatedAtAsc(organizationId).stream()
                .map(Membership::getUserId)
                .distinct()
                .forEach(sessions::deleteByUserId);
        audit.record(
                staff.id(),
                "staff.suspended",
                "organization",
                organizationId.toString(),
                organizationId,
                reason,
                Map.of());
    }

    @Transactional
    public void reactivate(StaffPrincipal staff, UUID organizationId, ExtractReasonRequest body) {
        requireAdministrator(staff);
        String reason = reason(body);
        Organization organization = organization(organizationId);
        if (organization.getStatus() == OrganizationStatus.ACTIVE) {
            throw ApiException.conflict("invalid_status", "Organization is already active");
        }
        organization.activate();
        audit.record(
                staff.id(),
                "staff.reactivated",
                "organization",
                organizationId.toString(),
                organizationId,
                reason,
                Map.of());
    }

    @Transactional
    public void revokeKey(StaffPrincipal staff, UUID keyId, ExtractReasonRequest body) {
        requireAdministrator(staff);
        String reason = reason(body);
        ApiKey key = apiKeys.findById(keyId).orElseThrow(() -> ApiException.notFound("API key not found"));
        if (key.isRevoked()) {
            throw ApiException.conflict("invalid_status", "API key is already revoked");
        }
        key.revoke();
        audit.record(
                staff.id(),
                "staff.key_revoked",
                "api_key",
                keyId.toString(),
                key.getOrganizationId(),
                reason,
                Map.of("prefix", key.getKeyPrefix()));
    }

    @Transactional
    public void retryWebhook(StaffPrincipal staff, UUID deliveryId, ExtractReasonRequest body) {
        requireStaff(staff);
        String reason = reason(body);
        WebhookDelivery delivery = deliveries.findById(deliveryId).orElseThrow(() -> ApiException.notFound("Webhook delivery not found"));
        if (organizations.findById(delivery.getOrganizationId())
                .map(organization -> organization.getStatus() == OrganizationStatus.SUSPENDED)
                .orElse(false)) {
            throw ApiException.forbidden("organization_suspended", "Organization is suspended");
        }
        if (delivery.getStatus() != WebhookDeliveryStatus.FAILED) {
            throw ApiException.conflict("invalid_status", "Only a failed delivery can be retried");
        }
        delivery.requeue(Instant.now());
        audit.record(
                staff.id(),
                "staff.webhook_retried",
                "webhook_delivery",
                deliveryId.toString(),
                delivery.getOrganizationId(),
                reason,
                Map.of("delivery_id", deliveryId.toString()));
    }

    @Transactional
    public long adjust(StaffPrincipal staff, UUID organizationId, StaffAdjustmentRequest body) {
        requireAdministrator(staff);
        String reason = reason(body == null ? null : body.reason());
        long amount = amount(body);
        String direction = direction(body);
        organization(organizationId);
        long signed = "debit".equals(direction) ? -amount : amount;
        long balance = credits.adjust(organizationId, signed, reason);
        audit.record(
                staff.id(),
                "staff.adjusted",
                "organization",
                organizationId.toString(),
                organizationId,
                reason,
                Map.of("amount_minor", amount, "direction", direction));
        return balance;
    }

    private Organization organization(UUID id) {
        return organizations.findById(id).orElseThrow(() -> ApiException.notFound("Organization not found"));
    }

    private static long amount(StaffAdjustmentRequest body) {
        Long raw = body == null ? null : body.amountMinor();
        if (raw == null || raw <= 0 || raw > ADJUSTMENT_CAP_MINOR) {
            throw ApiException.validation("Invalid amount", List.of(new ErrorDetail("amount_minor", "invalid")));
        }
        return raw;
    }

    private static String direction(StaffAdjustmentRequest body) {
        String raw = body == null || body.direction() == null ? "" : body.direction().trim().toLowerCase(java.util.Locale.ROOT);
        if (!"credit".equals(raw) && !"debit".equals(raw)) {
            throw ApiException.validation("Invalid direction", List.of(new ErrorDetail("direction", "invalid")));
        }
        return raw;
    }

    private static void requireAdministrator(StaffPrincipal staff) {
        if (staff == null || !"administrateur".equals(staff.role())) {
            throw ApiException.forbidden("forbidden", "Administrator role required");
        }
    }

    private static void requireStaff(StaffPrincipal staff) {
        if (staff == null
                || (!"support".equals(staff.role())
                        && !"conformite".equals(staff.role())
                        && !"administrateur".equals(staff.role()))) {
            throw ApiException.forbidden("forbidden", "Staff role required");
        }
    }

    private static String reason(ExtractReasonRequest body) {
        return reason(body == null ? null : body.reason());
    }

    private static String reason(String raw) {
        if (raw == null || raw.isBlank()) {
            throw ApiException.validation("Reason is required", List.of(new ErrorDetail("reason", "required")));
        }
        String trimmed = raw.trim();
        if (trimmed.length() > 500) {
            throw ApiException.validation("Reason is too long", List.of(new ErrorDetail("reason", "size")));
        }
        return trimmed;
    }
}
