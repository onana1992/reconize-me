package com.kyc.controllers;

import com.kyc.dto.idv.CreateVerificationRequest;
import com.kyc.dto.idv.DossierExportRequest;
import com.kyc.dto.idv.MediaUrlResponse;
import com.kyc.dto.idv.ReviewRequest;
import com.kyc.dto.idv.VerificationListResponse;
import com.kyc.dto.idv.VerificationResponse;
import com.kyc.security.ConsoleAuth;
import com.kyc.security.ConsolePrincipal;
import com.kyc.security.CurrentConsole;
import com.kyc.security.Permission;
import com.kyc.services.DossierDeletionService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/console/verifications")
@Tag(name = "Console")
public class ConsoleVerificationController {

    private final VerificationService verifications;
    private final IntegrationService integrations;
    private final DossierExportService dossiers;
    private final DossierDeletionService deletion;

    public ConsoleVerificationController(
            VerificationService verifications,
            IntegrationService integrations,
            DossierExportService dossiers,
            DossierDeletionService deletion) {
        this.verifications = verifications;
        this.integrations = integrations;
        this.dossiers = dossiers;
        this.deletion = deletion;
    }

    @GetMapping
    @Operation(summary = "Liste des vérifications")
    public VerificationListResponse list(
            @RequestParam(required = false) String status,
            @RequestParam(value = "integration_id", required = false) UUID integrationId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int limit) {
        ConsolePrincipal principal = CurrentConsole.require();
        ConsoleAuth.require(principal, Permission.VERIFICATION_READ);
        return verifications.list(principal.organizationId(), status, integrationId, cursor, limit);
    }

    @PostMapping("/export")
    @Operation(summary = "Exporter les dossiers encore conservés, JSON et captures")
    public ResponseEntity<byte[]> export(
            @RequestParam(value = "integration_id", required = false) UUID integrationId,
            @RequestBody(required = false) DossierExportRequest body) {
        ConsolePrincipal principal = CurrentConsole.require();
        ConsoleAuth.require(principal, Permission.VERIFICATION_READ);
        DossierExportService.Archive archive = dossiers.archive(
                principal.organizationId(),
                integrationId,
                "user",
                principal.userId(),
                body,
                Instant.now());
        return zip(archive);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fiche vérification")
    public VerificationResponse get(@PathVariable UUID id) {
        ConsolePrincipal principal = CurrentConsole.require();
        ConsoleAuth.require(principal, Permission.VERIFICATION_READ);
        return verifications.get(principal.organizationId(), id);
    }

    @PostMapping
    @Operation(summary = "Créer une vérification")
    public ResponseEntity<VerificationResponse> create(
            @RequestBody(required = false) CreateVerificationRequest body,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        ConsolePrincipal principal = CurrentConsole.require();
        ConsoleAuth.require(principal, Permission.VERIFICATION_WRITE);
        var integration = integrations.resolveForCreate(
                principal.organizationId(), body == null ? null : body.integrationId());
        return verifications.create(
                principal.organizationId(), integration, "user", principal.userId(), body, idempotencyKey);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un dossier et ses photos")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        ConsolePrincipal principal = CurrentConsole.require();
        ConsoleAuth.require(principal, Permission.VERIFICATION_WRITE);
        deletion.deleteVerification(principal.organizationId(), principal.userId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Annuler une vérification")
    public VerificationResponse cancel(@PathVariable UUID id) {
        ConsolePrincipal principal = CurrentConsole.require();
        ConsoleAuth.require(principal, Permission.VERIFICATION_WRITE);
        return verifications.cancel(principal.organizationId(), "user", principal.userId(), id);
    }

    @PostMapping("/{id}/review")
    @Operation(summary = "Trancher une vérification en revue")
    public VerificationResponse review(@PathVariable UUID id, @RequestBody ReviewRequest body) {
        ConsolePrincipal principal = CurrentConsole.require();
        ConsoleAuth.require(principal, Permission.VERIFICATION_WRITE);
        return verifications.review(
                principal.organizationId(), "user", principal.userId(), id, body == null ? null : body.decision());
    }

    @GetMapping("/{id}/media/{kind}")
    @Operation(summary = "URL signée d’un média accepté")
    public MediaUrlResponse media(@PathVariable UUID id, @PathVariable String kind) {
        ConsolePrincipal principal = CurrentConsole.require();
        ConsoleAuth.require(principal, Permission.VERIFICATION_READ);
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
