package com.kyc.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class StaffReadResponses {

    private StaffReadResponses() {}

    public record OrganizationList(List<OrganizationItem> organizations) {}

    public record OrganizationItem(
            UUID id,
            String name,
            String slug,
            String status,
            @JsonProperty("created_at") Instant createdAt,
            @JsonProperty("balance_minor") long balanceMinor,
            @JsonProperty("integration_count") long integrationCount) {}

    public record OrganizationDetail(
            UUID id,
            String name,
            String slug,
            String status,
            @JsonProperty("created_at") Instant createdAt,
            @JsonProperty("balance_minor") long balanceMinor,
            String currency,
            List<Member> members,
            List<IntegrationItem> integrations,
            Counts counts,
            List<LedgerItem> ledger) {}

    public record Member(String email, String role, String status) {}

    public record IntegrationItem(
            UUID id,
            @JsonProperty("organization_id") UUID organizationId,
            @JsonProperty("organization_name") String organizationName,
            @JsonProperty("integration_id") UUID integrationId,
            String product,
            String mode,
            String name,
            String prefix,
            boolean revoked,
            @JsonProperty("created_at") Instant createdAt) {}

    public record Counts(long verifications, long authentications, long screenings) {}

    public record LedgerItem(
            @JsonProperty("entry_type") String entryType,
            @JsonProperty("amount_minor") long amountMinor,
            @JsonProperty("balance_after_minor") long balanceAfterMinor,
            String product,
            @JsonProperty("created_at") Instant createdAt,
            String reason) {}

    public record VerificationList(List<VerificationItem> verifications) {}

    public record VerificationItem(
            UUID id,
            @JsonProperty("organization_id") UUID organizationId,
            @JsonProperty("organization_name") String organizationName,
            @JsonProperty("integration_id") UUID integrationId,
            @JsonProperty("external_id") String externalId,
            String status,
            String decision,
            String reasons,
            @JsonProperty("rules_version") String rulesVersion,
            @JsonProperty("decided_at") Instant decidedAt,
            @JsonProperty("verification_method") String verificationMethod,
            @JsonProperty("vision_version") String visionVersion,
            @JsonProperty("bio_version") String bioVersion,
            @JsonProperty("policy_version") Integer policyVersion,
            @JsonProperty("sandbox_scenario") String sandboxScenario,
            @JsonProperty("authenticity_verdict") String authenticityVerdict,
            @JsonProperty("authenticity_score") Double authenticityScore,
            @JsonProperty("authenticity_zone_count") Integer authenticityZoneCount,
            @JsonProperty("template_id") String templateId,
            @JsonProperty("authenticity_version") String authenticityVersion,
            @JsonProperty("screening_id") UUID screeningId,
            @JsonProperty("created_at") Instant createdAt,
            @JsonProperty("updated_at") Instant updatedAt) {}

    public record AuthenticationList(List<AuthenticationItem> authentications) {}

    public record AuthenticationItem(
            UUID id,
            @JsonProperty("organization_id") UUID organizationId,
            @JsonProperty("organization_name") String organizationName,
            @JsonProperty("integration_id") UUID integrationId,
            @JsonProperty("enrollment_id") UUID enrollmentId,
            @JsonProperty("external_id") String externalId,
            String status,
            String reasons,
            @JsonProperty("failure_reason") String failureReason,
            @JsonProperty("match_score") BigDecimal matchScore,
            @JsonProperty("policy_version") String policyVersion,
            String engine,
            int attempts,
            @JsonProperty("created_at") Instant createdAt,
            @JsonProperty("decided_at") Instant decidedAt) {}

    public record EnrollmentList(List<EnrollmentItem> enrollments) {}

    public record EnrollmentItem(
            UUID id,
            @JsonProperty("organization_id") UUID organizationId,
            @JsonProperty("organization_name") String organizationName,
            @JsonProperty("external_id") String externalId,
            String status,
            String source,
            @JsonProperty("source_verification_id") UUID sourceVerificationId,
            @JsonProperty("created_at") Instant createdAt,
            @JsonProperty("ended_at") Instant endedAt) {}

    public record ScreeningList(List<ScreeningItem> screenings) {}

    public record ScreeningItem(
            UUID id,
            @JsonProperty("organization_id") UUID organizationId,
            @JsonProperty("organization_name") String organizationName,
            @JsonProperty("integration_id") UUID integrationId,
            @JsonProperty("verification_id") UUID verificationId,
            @JsonProperty("external_id") String externalId,
            String status,
            String outcome,
            @JsonProperty("failure_reason") String failureReason,
            String engine,
            @JsonProperty("policy_version") String policyVersion,
            @JsonProperty("corpus_version") String corpusVersion,
            @JsonProperty("created_at") Instant createdAt,
            List<HitItem> hits) {}

    public record HitItem(String category, BigDecimal score, String disposition) {}

    public record IntegrationList(List<IntegrationItem> integrations) {}

    public record WebhookList(List<WebhookItem> webhooks) {}

    public record WebhookItem(
            UUID id,
            @JsonProperty("organization_id") UUID organizationId,
            @JsonProperty("organization_name") String organizationName,
            @JsonProperty("integration_id") UUID integrationId,
            @JsonProperty("event_type") String eventType,
            int attempt,
            String status,
            @JsonProperty("last_error_code") String lastErrorCode,
            @JsonProperty("created_at") Instant createdAt,
            @JsonProperty("organization_status") String organizationStatus) {}

    public record Billing(
            String currency,
            @JsonProperty("identity_amount_minor") long identityAmountMinor,
            @JsonProperty("packs") List<Long> packs,
            List<Balance> organizations,
            List<Consumption> consumption) {}

    public record Balance(UUID id, String name, @JsonProperty("balance_minor") long balanceMinor) {}

    public record Consumption(String product, long count, @JsonProperty("amount_minor") long amountMinor) {}

    public record DocumentList(List<DocumentItem> documents) {}

    public record DocumentItem(
            UUID id,
            String code,
            String country,
            @JsonProperty("document_type") String documentType,
            String side,
            @JsonProperty("mrz_format") String mrzFormat,
            String version,
            boolean enabled) {}

    public record DocumentDetail(
            UUID id,
            String code,
            String country,
            @JsonProperty("document_type") String documentType,
            String side,
            @JsonProperty("mrz_format") String mrzFormat,
            boolean enabled,
            @JsonProperty("created_at") Instant createdAt,
            @JsonProperty("updated_at") Instant updatedAt,
            List<DocumentVersionItem> versions) {}

    public record DocumentVersionItem(
            UUID id,
            String version,
            String status,
            @JsonProperty("activated_at") Instant activatedAt,
            @JsonProperty("retired_at") Instant retiredAt,
            @JsonProperty("issuing_jurisdiction") String issuingJurisdiction,
            String reading,
            List<String> marks,
            List<DocumentFieldItem> fields,
            List<DocumentRuleItem> rules) {}

    public record DocumentFieldItem(
            String name,
            String type,
            boolean required,
            String normalizer,
            List<String> formats,
            String hint) {}

    public record DocumentRuleItem(String level, String code, String expression, String severity) {}

    public record TemplateList(List<TemplateItem> templates) {}

    public record TemplateItem(
            @JsonProperty("document_id") String documentId,
            String version,
            @JsonProperty("checksum_present") boolean checksumPresent,
            UUID id,
            boolean shipped,
            String status,
            String verdict) {}

    public record TemplateZone(String name, String role) {}

    public record TemplateDetail(
            UUID id,
            @JsonProperty("document_id") String documentId,
            String code,
            String side,
            String version,
            String status,
            @JsonProperty("checksum_present") boolean checksumPresent,
            String sha256,
            @JsonProperty("image_width") Integer imageWidth,
            @JsonProperty("image_height") Integer imageHeight,
            @JsonProperty("definition_id") UUID definitionId,
            @JsonProperty("created_at") Instant createdAt,
            @JsonProperty("updated_at") Instant updatedAt,
            List<TemplateZone> zones) {}

    public record Floors(IdentityFloor identity, AuthenticationFloor authentication, AmlFloor aml) {}

    public record Bound(double min, double max, @JsonProperty("default") double defaultValue) {}

    public record IntBound(int min, int max, @JsonProperty("default") int defaultValue) {}

    public record IdentityFloor(
            @JsonProperty("ocr_review_at") Bound ocrReviewAt,
            @JsonProperty("liveness_pass_at") Bound livenessPassAt,
            @JsonProperty("face_match_fail_at") Bound faceMatchFailAt,
            @JsonProperty("face_match_pass_at") Bound faceMatchPassAt,
            @JsonProperty("link_ttl_seconds") IntBound linkTtlSeconds,
            @JsonProperty("max_capture_attempts") IntBound maxCaptureAttempts,
            @JsonProperty("max_liveness_attempts") IntBound maxLivenessAttempts) {}

    public record AuthenticationFloor(
            @JsonProperty("approval_floor") BigDecimal approvalFloor,
            @JsonProperty("review_floor") BigDecimal reviewFloor,
            @JsonProperty("liveness_pass") BigDecimal livenessPass,
            @JsonProperty("liveness_disableable") boolean livenessDisableable) {}

    public record AmlFloor(
            @JsonProperty("review_min") BigDecimal reviewMin,
            @JsonProperty("review_max") BigDecimal reviewMax,
            @JsonProperty("review_default") BigDecimal reviewDefault,
            @JsonProperty("confirm_floor") BigDecimal confirmFloor,
            @JsonProperty("confirm_default") BigDecimal confirmDefault,
            @JsonProperty("sanction_required") boolean sanctionRequired) {}

    public record Home(
            @JsonProperty("organizations_active") long organizationsActive,
            @JsonProperty("organizations_suspended") long organizationsSuspended,
            @JsonProperty("live_today") LiveToday liveToday,
            @JsonProperty("webhooks_failed") long webhooksFailed,
            @JsonProperty("balance_minor") long balanceMinor) {}

    public record LiveToday(long identity, long authentication, long aml) {}
}
