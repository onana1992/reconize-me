package com.kyc.controllers;

import com.kyc.dto.idv.CreateVerificationRequest;
import com.kyc.dto.idv.DossierExportRequest;
import com.kyc.dto.idv.MediaUrlResponse;
import com.kyc.dto.idv.ReviewRequest;
import com.kyc.dto.idv.VerificationListResponse;
import com.kyc.dto.idv.VerificationResponse;
import com.kyc.enums.ProductCode;
import com.kyc.security.ApiPrincipal;
import com.kyc.security.CurrentApiKey;
import com.kyc.services.DossierExportService;
import com.kyc.services.IntegrationService;
import com.kyc.services.VerificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/verifications")
@Tag(name = "Verifications")
public class VerificationsController {

    private final VerificationService verifications;
    private final IntegrationService integrations;
    private final DossierExportService dossiers;

    public VerificationsController(
            VerificationService verifications, IntegrationService integrations, DossierExportService dossiers) {
        this.verifications = verifications;
        this.integrations = integrations;
        this.dossiers = dossiers;
    }

    @PostMapping
    @Operation(summary = "Créer une vérification sandbox")
    public ResponseEntity<VerificationResponse> create(
            @RequestBody(required = false) CreateVerificationRequest body,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        ApiPrincipal principal = CurrentApiKey.require();
        var integration = integrations.requireProduct(
                principal.organizationId(), principal.integrationId(), ProductCode.IDENTITY);
        return verifications.create(
                principal.organizationId(), integration, "api_key", principal.apiKeyId(), body, idempotencyKey);
    }

    @GetMapping
    @Operation(summary = "Lister les vérifications du tenant")
    public VerificationListResponse list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int limit) {
        ApiPrincipal principal = CurrentApiKey.require();
        integrations.requireProduct(principal.organizationId(), principal.integrationId(), ProductCode.IDENTITY);
        return verifications.list(principal.organizationId(), status, principal.integrationId(), cursor, limit);
    }

    @PostMapping("/export")
    @Operation(summary = "Exporter les dossiers encore conservés, JSON et captures")
    public ResponseEntity<byte[]> export(@RequestBody(required = false) DossierExportRequest body) {
        ApiPrincipal principal = CurrentApiKey.require();
        integrations.requireProduct(principal.organizationId(), principal.integrationId(), ProductCode.IDENTITY);
        DossierExportService.Archive archive = dossiers.archive(
                principal.organizationId(),
                principal.integrationId(),
                "api_key",
                principal.apiKeyId(),
                body,
                Instant.now());
        return zip(archive);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fiche vérification")
    public VerificationResponse get(@PathVariable UUID id) {
        ApiPrincipal principal = CurrentApiKey.require();
        integrations.requireProduct(principal.organizationId(), principal.integrationId(), ProductCode.IDENTITY);
        return verifications.get(principal.organizationId(), id);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Annuler une vérification")
    public VerificationResponse cancel(@PathVariable UUID id) {
        ApiPrincipal principal = CurrentApiKey.require();
        integrations.requireProduct(principal.organizationId(), principal.integrationId(), ProductCode.IDENTITY);
        return verifications.cancel(principal.organizationId(), "api_key", principal.apiKeyId(), id);
    }

    @PostMapping("/{id}/review")
    @Operation(summary = "Trancher une vérification en revue")
    public VerificationResponse review(@PathVariable UUID id, @RequestBody ReviewRequest body) {
        ApiPrincipal principal = CurrentApiKey.require();
        integrations.requireProduct(principal.organizationId(), principal.integrationId(), ProductCode.IDENTITY);
        return verifications.review(
                principal.organizationId(), "api_key", principal.apiKeyId(), id, body == null ? null : body.decision());
    }

    @GetMapping("/{id}/media/{kind}")
    @Operation(summary = "URL signée d’un média accepté")
    public MediaUrlResponse media(@PathVariable UUID id, @PathVariable String kind) {
        ApiPrincipal principal = CurrentApiKey.require();
        integrations.requireProduct(principal.organizationId(), principal.integrationId(), ProductCode.IDENTITY);
        return verifications.mediaUrl(principal.organizationId(), id, kind);
    }

    private static ResponseEntity<byte[]> zip(DossierExportService.Archive archive) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + archive.filename() + "\"")
                .header("X-Dossier-Absent-Count", String.valueOf(archive.absentCount()))
                .body(archive.body());
    }
}
