package com.kyc.dto.idv;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record VerificationResponse(
        UUID id,
        String status,
        @JsonProperty("integration_id") UUID integrationId,
        @JsonProperty("integration_mode") String integrationMode,
        @JsonProperty("hosted_url") String hostedUrl,
        @JsonProperty("expires_at") Instant expiresAt,
        Applicant applicant,
        Map<String, Object> metadata,
        String decision,
        @JsonProperty("decision_reasons") List<String> decisionReasons,
        @JsonProperty("rules_version") String rulesVersion,
        @JsonProperty("decided_at") Instant decidedAt,
        @JsonProperty("retained_until") Instant retainedUntil,
        @JsonProperty("verification_method") String verificationMethod,
        @JsonProperty("vision_version") String visionVersion,
        @JsonProperty("bio_version") String bioVersion,
        @JsonProperty("policy_version") Integer policyVersion,
        List<Signal> signals,
        @JsonProperty("authenticity_verdict") String authenticityVerdict,
        @JsonProperty("authenticity_document_id") String authenticityDocumentId,
        @JsonProperty("authenticity_version") String authenticityVersion,
        @JsonProperty("authenticity_score") Double authenticityScore,
        @JsonProperty("face_confirmed_by") UUID faceConfirmedBy,
        @JsonProperty("face_confirmed_at") Instant faceConfirmedAt,
        @JsonProperty("extracted_identity") Map<String, Object> extractedIdentity,
        @JsonProperty("aml_screening_id") UUID amlScreeningId,
        Screening screening,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt) {

    public record Applicant(
            @JsonProperty("first_name") String firstName,
            @JsonProperty("last_name") String lastName,
            String email) {}

    public record Signal(String code, String outcome, Double score) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Screening(
            String status,
            String outcome,
            @JsonProperty("failure_reason") String failureReason,
            Subject subject,
            List<Hit> hits) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Subject(
            @JsonProperty("first_name") String firstName,
            @JsonProperty("middle_name") String middleName,
            @JsonProperty("last_name") String lastName,
            @JsonProperty("date_of_birth") String dateOfBirth,
            String nationality,
            @JsonProperty("id_number") String idNumber) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Hit(
            @JsonProperty("entity_id") String entityId,
            String category,
            List<String> categories,
            double score,
            @JsonProperty("listed_name") String listedName,
            @JsonProperty("matched_name") String matchedName,
            List<String> aliases,
            @JsonProperty("birth_dates") List<String> birthDates,
            List<String> countries,
            List<String> datasets,
            List<String> features) {}
}
