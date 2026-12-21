package com.kyc.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.dto.idv.DossierExportRequest;
import com.kyc.dto.idv.DossierExportResponse;
import com.kyc.dto.idv.DossierExportResponse.Dossier;
import com.kyc.entities.AuditEvent;
import com.kyc.entities.Verification;
import com.kyc.entities.VerificationMedia;
import com.kyc.enums.Enums;
import com.kyc.ports.ObjectStoragePort;
import com.kyc.repositories.AuditEventRepository;
import com.kyc.repositories.VerificationMediaRepository;
import com.kyc.repositories.VerificationRepository;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Remet à l'organisation une archive : le JSON des dossiers et les captures encore conservées. */
@Service
public class DossierExportService {

    static final int MAX_EXPORT = 10;

    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

    private final VerificationRepository verifications;
    private final VerificationMediaRepository media;
    private final ObjectStoragePort storage;
    private final AuditEventRepository auditEvents;
    private final ObjectMapper objectMapper;

    public DossierExportService(
            VerificationRepository verifications,
            VerificationMediaRepository media,
            ObjectStoragePort storage,
            AuditEventRepository auditEvents,
            ObjectMapper objectMapper) {
        this.verifications = verifications;
        this.media = media;
        this.storage = storage;
        this.auditEvents = auditEvents;
        this.objectMapper = objectMapper;
    }

    public record Archive(byte[] body, String filename, int absentCount) {}

    @Transactional
    public Archive archive(
            UUID organizationId,
            UUID integrationId,
            String actorType,
            UUID actorId,
            DossierExportRequest request,
            Instant now) {
        List<UUID> ids = idsOf(request);
        if (request == null || ids.isEmpty() || scopeRejected(request)) {
            throw ApiException.validation(
                    "Choose up to " + MAX_EXPORT + " dossiers",
                    List.of(new ErrorDetail("ids", "required")));
        }
        if (ids.size() > MAX_EXPORT) {
            throw ApiException.validation(
                    "An export accepts at most " + MAX_EXPORT + " dossiers",
                    List.of(new ErrorDetail("ids", "too_many")));
        }
        List<Verification> rows = verifications.findOwnedForExport(organizationId, integrationId, ids);
        Set<UUID> found = new LinkedHashSet<>();
        for (Verification row : rows) {
            found.add(row.getId());
        }
        List<UUID> missing = new ArrayList<>();
        for (UUID id : ids) {
            if (!found.contains(id)) {
                missing.add(id);
            }
        }
        List<UUID> absent = missing.isEmpty() ? null : List.copyOf(missing);
        String scope = "partial";
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(buffer)) {
            List<Dossier> dossiers = new ArrayList<>();
            for (Verification row : rows) {
                dossiers.add(dossier(row, writeMedia(zip, row.getId())));
            }
            DossierExportResponse manifest =
                    new DossierExportResponse(
                            now, DossierRetention.MONTHS_DEFAULT, scope, dossiers.size(), absent, List.copyOf(dossiers));
            zip.putNextEntry(new ZipEntry("dossiers.json"));
            zip.write(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(manifest));
            zip.closeEntry();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to build dossier archive", e);
        }
        auditEvents.save(new AuditEvent(
                organizationId,
                actorType,
                actorId,
                "verification.dossier_exported",
                "organization",
                organizationId,
                "{\"scope\":\"" + scope + "\",\"count\":" + rows.size() + "}",
                now));
        return new Archive(buffer.toByteArray(), "dossiers.zip", absent == null ? 0 : absent.size());
    }

    private List<String> writeMedia(ZipOutputStream zip, UUID verificationId) throws IOException {
        List<String> names = new ArrayList<>();
        for (VerificationMedia item : media.findByVerificationIdOrderByCreatedAtAsc(verificationId)) {
            String key = item.getObjectKey();
            if (key == null || key.isBlank() || !storage.exists(key)) {
                continue;
            }
            String name = item.getVerificationId() + "/" + Enums.json(item.getKind()) + "-" + item.getAttempt() + "." + extension(item.getContentType());
            zip.putNextEntry(new ZipEntry(name));
            zip.write(storage.read(key));
            zip.closeEntry();
            names.add(name);
        }
        return List.copyOf(names);
    }

    private static String extension(String contentType) {
        if (contentType == null) {
            return "jpg";
        }
        String type = contentType.toLowerCase(Locale.ROOT);
        if (type.contains("png")) {
            return "png";
        }
        if (type.contains("webp")) {
            return "webp";
        }
        if (type.contains("jpeg") || type.contains("jpg")) {
            return "jpg";
        }
        return "bin";
    }

    private static boolean scopeRejected(DossierExportRequest request) {
        return request.scope() != null && !"partial".equals(request.scope());
    }

    private static List<UUID> idsOf(DossierExportRequest request) {
        if (request == null || request.ids() == null) {
            return List.of();
        }
        return request.ids().stream().filter(Objects::nonNull).distinct().toList();
    }

    private Dossier dossier(Verification verification, List<String> files) {
        Map<String, Object> identity = identity(verification.getExtractedIdentity());
        return new Dossier(
                verification.getId(),
                verification.getDecidedAt(),
                verification.getRetainedUntil(),
                Enums.json(verification.getDecision()),
                verification.getVerificationMethod(),
                verification.getVisionVersion(),
                verification.getAuthenticityVersion(),
                verification.getBioVersion(),
                first(identity, verification.getApplicantFirstName(), "first_name"),
                first(identity, verification.getApplicantLastName(), "last_name"),
                text(identity, "birth_date"),
                text(identity, "document_type"),
                text(identity, "document_number"),
                text(identity, "document_country"),
                text(identity, "issuing_jurisdiction"),
                text(identity, "expiration_date"),
                files);
    }

    private static String first(Map<String, Object> identity, String applicant, String key) {
        String read = text(identity, key);
        if (read != null) {
            return read;
        }
        return applicant == null || applicant.isBlank() ? null : applicant;
    }

    private static String text(Map<String, Object> identity, String key) {
        Object value = identity.get(key);
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        return null;
    }

    private Map<String, Object> identity(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(json, MAP);
            return parsed == null ? Map.of() : parsed;
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }
}
