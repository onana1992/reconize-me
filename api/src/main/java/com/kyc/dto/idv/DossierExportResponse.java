package com.kyc.dto.idv;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DossierExportResponse(
        @JsonProperty("exported_at") Instant exportedAt,
        @JsonProperty("retention_months") int retentionMonths,
        String scope,
        int count,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) List<UUID> absent,
        List<Dossier> dossiers) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Dossier(
            UUID id,
            @JsonProperty("decided_at") Instant decidedAt,
            @JsonProperty("retained_until") Instant retainedUntil,
            String decision,
            @JsonProperty("verification_method") String verificationMethod,
            @JsonProperty("vision_version") String visionVersion,
            @JsonProperty("authenticity_version") String authenticityVersion,
            @JsonProperty("bio_version") String bioVersion,
            @JsonProperty("first_name") String firstName,
            @JsonProperty("last_name") String lastName,
            @JsonProperty("birth_date") String birthDate,
            @JsonProperty("document_type") String documentType,
            @JsonProperty("document_number") String documentNumber,
            @JsonProperty("document_country") String documentCountry,
            @JsonProperty("issuing_jurisdiction") String issuingJurisdiction,
            @JsonProperty("expiration_date") String expirationDate,
            @JsonInclude(JsonInclude.Include.NON_EMPTY) List<String> files) {}
}
