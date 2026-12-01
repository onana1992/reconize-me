package com.kyc.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class StaffExtractResponses {

    private StaffExtractResponses() {}

    public record Applicant(
            @JsonProperty("first_name") String firstName,
            @JsonProperty("last_name") String lastName,
            String email) {}

    public record MediaLink(String kind, String url, @JsonProperty("expires_at") Instant expiresAt) {}

    public record VerificationExtract(
            UUID id,
            @JsonProperty("organization_id") UUID organizationId,
            Applicant applicant,
            Map<String, Object> identity,
            List<MediaLink> media) {}

    public record AuthenticationExtract(
            UUID id,
            @JsonProperty("organization_id") UUID organizationId,
            @JsonProperty("enrollment_id") UUID enrollmentId,
            MediaLink capture,
            MediaLink reference) {}

    public record EnrollmentExtract(
            UUID id,
            @JsonProperty("organization_id") UUID organizationId,
            @JsonProperty("source_verification_id") UUID sourceVerificationId,
            MediaLink reference) {}

    public record Subject(
            @JsonProperty("first_name") String firstName,
            @JsonProperty("middle_name") String middleName,
            @JsonProperty("last_name") String lastName,
            @JsonProperty("date_of_birth") String dateOfBirth,
            String nationality,
            @JsonProperty("country_of_residence") String countryOfResidence,
            @JsonProperty("id_number") String idNumber,
            @JsonProperty("id_type") String idType) {}

    public record Hit(
            @JsonProperty("entity_id") String entityId,
            String category,
            List<String> categories,
            BigDecimal score,
            @JsonProperty("listed_name") String listedName,
            @JsonProperty("matched_name") String matchedName,
            List<String> aliases,
            @JsonProperty("birth_dates") List<String> birthDates,
            List<String> countries,
            List<String> datasets,
            List<String> features,
            String disposition) {}

    public record ScreeningExtract(
            UUID id,
            @JsonProperty("organization_id") UUID organizationId,
            Subject subject,
            List<Hit> hits) {}

    public record ClientAudit(List<Item> events, @JsonProperty("next_cursor") String nextCursor) {

        public record Item(
                long id,
                String action,
                @JsonProperty("actor_type") String actorType,
                @JsonProperty("actor_id") UUID actorId,
                @JsonProperty("resource_type") String resourceType,
                @JsonProperty("resource_id") UUID resourceId,
                JsonNode payload,
                @JsonProperty("ip_address") String ipAddress,
                @JsonProperty("created_at") Instant createdAt) {}
    }
}
