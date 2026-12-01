package com.kyc.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

public final class StaffReferenceRequests {

    private StaffReferenceRequests() {}

    public record DocumentWrite(
            String code,
            String country,
            @JsonProperty("document_type") String documentType,
            String side,
            String version,
            @JsonProperty("mrz_format") String mrzFormat,
            Boolean enabled,
            String reason) {}

    public record DocumentVersionWrite(
            String version,
            String country,
            @JsonProperty("document_type") String documentType,
            @JsonProperty("mrz_format") String mrzFormat,
            Boolean enabled,
            @JsonProperty("issuing_jurisdiction") String issuingJurisdiction,
            String reading,
            List<String> marks,
            List<FieldWrite> fields,
            List<RuleWrite> rules,
            String reason) {}

    public record FieldWrite(
            String name,
            String type,
            Boolean required,
            String normalizer,
            List<String> formats,
            String hint) {}

    public record RuleWrite(String level, String code, String expression, String severity) {}

    public record TemplateWrite(
            @JsonProperty("document_id") String documentId, String version, String reason) {}

    public record FloorWrite(
            Identity identity, Authentication authentication, Aml aml, String reason) {}

    public record Identity(
            @JsonProperty("ocr_review_at") Double ocrReviewAt,
            @JsonProperty("liveness_pass_at") Double livenessPassAt,
            @JsonProperty("face_match_fail_at") Double faceMatchFailAt,
            @JsonProperty("face_match_pass_at") Double faceMatchPassAt,
            @JsonProperty("link_ttl_seconds") Integer linkTtlSeconds,
            @JsonProperty("max_capture_attempts") Integer maxCaptureAttempts,
            @JsonProperty("max_liveness_attempts") Integer maxLivenessAttempts) {}

    public record Authentication(
            @JsonProperty("approval_floor") BigDecimal approvalFloor,
            @JsonProperty("review_floor") BigDecimal reviewFloor,
            @JsonProperty("liveness_pass") BigDecimal livenessPass,
            @JsonProperty("liveness_disableable") Boolean livenessDisableable) {}

    public record Aml(
            @JsonProperty("review_default") BigDecimal reviewDefault,
            @JsonProperty("confirm_default") BigDecimal confirmDefault,
            @JsonProperty("confirm_floor") BigDecimal confirmFloor,
            @JsonProperty("sanction_required") Boolean sanctionRequired) {}
}
