package com.kyc.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kyc.authenticity.AuthenticityTemplate;
import com.kyc.authenticity.TemplateRegistry;
import com.kyc.dto.authenticity.AuthenticityCheckResponse;
import com.kyc.dto.admin.StaffReadResponses.DocumentItem;
import com.kyc.dto.admin.StaffReadResponses.TemplateItem;
import com.kyc.dto.admin.StaffReferenceRequests.DocumentVersionWrite;
import com.kyc.dto.admin.StaffReferenceRequests.DocumentWrite;
import com.kyc.dto.admin.StaffReferenceRequests.FieldWrite;
import com.kyc.dto.admin.StaffReferenceRequests.FloorWrite;
import com.kyc.dto.admin.StaffReferenceRequests.RuleWrite;
import com.kyc.dto.admin.StaffReferenceRequests.TemplateWrite;
import com.kyc.entities.AuthenticityEntry;
import com.kyc.entities.DocumentDefinition;
import com.kyc.entities.DocumentDefinitionVersion;
import com.kyc.enums.FieldValueType;
import com.kyc.enums.MrzFormat;
import com.kyc.enums.RuleLevel;
import com.kyc.enums.RuleSeverity;
import com.kyc.enums.SchemaStatus;
import com.kyc.repositories.AuthenticityEntryRepository;
import com.kyc.repositories.DocumentDefinitionRepository;
import com.kyc.repositories.DocumentDefinitionVersionRepository;
import com.kyc.repositories.DocumentFieldRepository;
import com.kyc.repositories.DocumentValidationRuleRepository;
import com.kyc.security.StaffPrincipal;
import com.kyc.services.PlatformFloorService.Aml;
import com.kyc.services.PlatformFloorService.Authentication;
import com.kyc.services.PlatformFloorService.Identity;
import com.kyc.services.PlatformFloorService.Snapshot;
import com.kyc.services.documentia.SchemaRegistry;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffReferenceService {

    private static final Pattern CODE = Pattern.compile("^[A-Z][A-Z0-9_]{1,63}$");
    private static final Pattern COUNTRY = Pattern.compile("^[A-Z]{2}$");
    private static final Pattern VERSION = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._-]{0,31}$");

    private final DocumentDefinitionRepository definitions;
    private final DocumentDefinitionVersionRepository versions;
    private final DocumentFieldRepository fields;
    private final DocumentValidationRuleRepository rules;
    private final SchemaRegistry registry;
    private final TemplateRegistry templates;
    private final AuthenticityLabService lab;
    private final AuthenticityEntryRepository entries;
    private final PlatformFloorService floors;
    private final StaffAuditService audit;
    private final ObjectMapper objectMapper;

    public StaffReferenceService(
            DocumentDefinitionRepository definitions,
            DocumentDefinitionVersionRepository versions,
            DocumentFieldRepository fields,
            DocumentValidationRuleRepository rules,
            SchemaRegistry registry,
            TemplateRegistry templates,
            AuthenticityLabService lab,
            AuthenticityEntryRepository entries,
            PlatformFloorService floors,
            StaffAuditService audit,
            ObjectMapper objectMapper) {
        this.definitions = definitions;
        this.versions = versions;
        this.fields = fields;
        this.rules = rules;
        this.registry = registry;
        this.templates = templates;
        this.lab = lab;
        this.entries = entries;
        this.floors = floors;
        this.audit = audit;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public DocumentItem createDocument(StaffPrincipal staff, DocumentWrite body) {
        requireAdministrator(staff);
        String reason = reason(body == null ? null : body.reason());
        String code = token(body == null ? null : body.code(), "code", CODE);
        String country = token(body == null ? null : body.country(), "country", COUNTRY);
        String type = token(body == null ? null : body.documentType(), "document_type", CODE);
        String side = side(body == null ? null : body.side());
        String version = token(body == null ? null : body.version(), "version", VERSION);
        MrzFormat mrz = mrz(body == null ? null : body.mrzFormat());
        if (definitions.findByCodeAndSide(code, side).isPresent()) {
            throw ApiException.conflict("duplicate", "This document side already exists");
        }
        Instant now = Instant.now();
        UUID definitionId = UUID.randomUUID();
        UUID versionId = UUID.randomUUID();
        definitions.save(new DocumentDefinition(definitionId, code, country, type, side, mrz, true, now));
        versions.save(new DocumentDefinitionVersion(
                versionId, definitionId, version, SchemaStatus.DRAFT, schema(code, country, type, side, version, mrz)));
        registry.activate(versionId);
        audit.record(
                staff.id(),
                "staff.document_created",
                "document_definition",
                definitionId.toString(),
                null,
                reason,
                Map.of("code", code, "side", side, "version", version));
        return item(definitions.findById(definitionId).orElseThrow(), version);
    }

    @Transactional
    public DocumentItem updateDocument(StaffPrincipal staff, UUID id, DocumentWrite body) {
        requireAdministrator(staff);
        String reason = reason(body == null ? null : body.reason());
        DocumentDefinition definition = definitions.findById(id).orElseThrow(() -> ApiException.notFound("Document not found"));
        String country = token(body == null ? null : body.country(), "country", COUNTRY);
        String type = token(body == null ? null : body.documentType(), "document_type", CODE);
        String version = token(body == null ? null : body.version(), "version", VERSION);
        MrzFormat mrz = mrz(body == null ? null : body.mrzFormat());
        boolean enabled = body != null && body.enabled() != null ? body.enabled() : definition.isEnabled();
        DocumentDefinitionVersion active = versions.findByDefinitionIdAndStatus(id, SchemaStatus.ACTIVE).stream()
                .findFirst()
                .orElseThrow(() -> ApiException.conflict("invalid_status", "Document has no active version"));
        boolean versionTaken = versions.findByDefinitionId(id).stream()
                .anyMatch(row -> !row.getId().equals(active.getId()) && row.getVersion().equals(version));
        if (versionTaken) {
            throw ApiException.conflict("duplicate", "This version already exists");
        }
        Instant now = Instant.now();
        definition.revise(country, type, mrz, enabled, now);
        active.rename(version);
        active.replaceSchema(alignHeader(
                active.getSchemaJson(), definition.getCode(), country, type, definition.getSide(), version, mrz));
        active.reopen();
        registry.activate(active.getId());
        audit.record(
                staff.id(),
                "staff.document_updated",
                "document_definition",
                id.toString(),
                null,
                reason,
                Map.of("code", definition.getCode(), "side", definition.getSide(), "version", version, "enabled", enabled));
        return item(definition, version);
    }

    @Transactional
    public void publishVersion(StaffPrincipal staff, UUID id, DocumentVersionWrite body) {
        requireAdministrator(staff);
        String reason = reason(body == null ? null : body.reason());
        DocumentDefinition definition = definitions.findById(id).orElseThrow(() -> ApiException.notFound("Document not found"));
        String country = token(body == null ? null : body.country(), "country", COUNTRY);
        String type = token(body == null ? null : body.documentType(), "document_type", CODE);
        String version = token(body == null ? null : body.version(), "version", VERSION);
        MrzFormat mrz = mrz(body == null ? null : body.mrzFormat());
        boolean enabled = body != null && body.enabled() != null ? body.enabled() : definition.isEnabled();
        boolean versionTaken = versions.findByDefinitionId(id).stream().anyMatch(row -> row.getVersion().equals(version));
        if (versionTaken) {
            throw ApiException.conflict("duplicate", "This version already exists");
        }
        String jurisdiction = jurisdiction(body == null ? null : body.issuingJurisdiction());
        String reading = reading(body == null ? null : body.reading());
        List<String> marks = marks(body == null ? null : body.marks());
        List<FieldWrite> fieldWrites = body == null || body.fields() == null ? List.of() : body.fields();
        List<RuleWrite> ruleWrites = body == null || body.rules() == null ? List.of() : body.rules();
        definition.revise(country, type, mrz, enabled, Instant.now());
        UUID versionId = UUID.randomUUID();
        versions.save(new DocumentDefinitionVersion(
                versionId,
                id,
                version,
                SchemaStatus.DRAFT,
                schemaDocument(definition, version, mrz, jurisdiction, reading, marks, fieldWrites, ruleWrites)));
        registry.activate(versionId);
        audit.record(
                staff.id(),
                "staff.document_version_published",
                "document_definition",
                id.toString(),
                null,
                reason,
                Map.of(
                        "code",
                        definition.getCode(),
                        "side",
                        definition.getSide(),
                        "version",
                        version,
                        "fields",
                        fieldWrites.size(),
                        "rules",
                        ruleWrites.size()));
    }

    @Transactional
    public void deleteDocument(StaffPrincipal staff, UUID id, String rawReason) {
        requireAdministrator(staff);
        String reason = reason(rawReason);
        DocumentDefinition definition = definitions.findById(id).orElseThrow(() -> ApiException.notFound("Document not found"));
        for (DocumentDefinitionVersion version : versions.findByDefinitionId(id)) {
            fields.deleteByVersionId(version.getId());
            rules.deleteByVersionId(version.getId());
        }
        try {
            versions.deleteAll(versions.findByDefinitionId(id));
            versions.flush();
            definitions.delete(definition);
            definitions.flush();
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflict("in_use", "Document is still referenced");
        }
        audit.record(
                staff.id(),
                "staff.document_deleted",
                "document_definition",
                id.toString(),
                null,
                reason,
                Map.of("code", definition.getCode(), "side", definition.getSide()));
    }

    @Transactional
    public TemplateItem createTemplate(StaffPrincipal staff, TemplateWrite body) {
        requireAdministrator(staff);
        String reason = reason(body == null ? null : body.reason());
        String version = documentId(body == null ? null : body.documentId(), token(body == null ? null : body.version(), "version", VERSION))
                .split(":")[1];
        String documentId = documentId(body == null ? null : body.documentId(), version);
        if (templates.find(documentId).isPresent() || entries.findByDocumentId(documentId).isPresent()) {
            throw ApiException.conflict("duplicate", "This template already exists");
        }
        Instant now = Instant.now();
        AuthenticityEntry entry = entries.save(new AuthenticityEntry(UUID.randomUUID(), documentId, version, now));
        audit.record(
                staff.id(),
                "staff.template_created",
                "authenticity_entry",
                entry.getId().toString(),
                null,
                reason,
                Map.of("document_id", documentId, "version", version));
        return item(entry, null);
    }

    @Transactional
    public TemplateItem updateTemplate(StaffPrincipal staff, UUID id, TemplateWrite body) {
        requireAdministrator(staff);
        String reason = reason(body == null ? null : body.reason());
        AuthenticityEntry entry = entries.findById(id).orElseThrow(() -> ApiException.notFound("Template not found"));
        if (AuthenticityEntry.ACTIVE.equals(entry.getStatus())) {
            throw ApiException.conflict("active", "An active template is replaced by publishing a specimen");
        }
        String version = documentId(body == null ? null : body.documentId(), token(body == null ? null : body.version(), "version", VERSION))
                .split(":")[1];
        String documentId = documentId(body == null ? null : body.documentId(), version);
        entries.findByDocumentId(documentId)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw ApiException.conflict("duplicate", "This template already exists");
                });
        entry.revise(documentId, version, Instant.now());
        audit.record(
                staff.id(),
                "staff.template_updated",
                "authenticity_entry",
                id.toString(),
                null,
                reason,
                Map.of("document_id", documentId, "version", version));
        return item(entry, null);
    }

    @Transactional
    public TemplateItem publishSpecimen(
            StaffPrincipal staff, UUID definitionId, byte[] photo, byte[] coco, String rawReason) {
        requireAdministrator(staff);
        String reason = reason(rawReason);
        if (photo == null || photo.length == 0 || coco == null || coco.length == 0) {
            throw ApiException.unprocessable("gabarit_invalid", "La photo et le fichier COCO sont requis.");
        }
        if (coco.length > 60_000) {
            throw ApiException.unprocessable("gabarit_invalid", "Le COCO dépasse 60 Ko.");
        }
        DocumentDefinition definition = definitions
                .findById(definitionId)
                .orElseThrow(() -> ApiException.unprocessable("gabarit_invalid", "Cette définition n'est pas dans le catalogue."));
        List<DocumentDefinitionVersion> active =
                versions.findByDefinitionIdAndStatus(definitionId, SchemaStatus.ACTIVE);
        if (active.isEmpty()) {
            throw ApiException.unprocessable("gabarit_invalid", "Cette définition n'a pas de version active.");
        }
        String version = active.get(0).getVersion();
        String folder = definition.getCode() + "_" + version + "_" + definition.getSide();
        AuthenticityTemplate parsed;
        try {
            parsed = TemplateRegistry.load(folder, photo, coco);
        } catch (IllegalStateException ex) {
            throw ApiException.unprocessable("gabarit_invalid", ex.getMessage());
        }
        String expected = definition.getCode() + ":" + version + ":" + definition.getSide();
        if (!expected.equals(parsed.documentId())) {
            throw ApiException.unprocessable("gabarit_invalid", "Le gabarit ne correspond pas à la définition choisie.");
        }
        AuthenticityCheckResponse scored = lab.score(parsed, parsed.reference());
        boolean conforme = "conforme".equals(scored.verdict());
        Optional<AuthenticityEntry> existing = entries.findByDocumentId(parsed.documentId());
        if (!conforme && existing.isPresent() && AuthenticityEntry.ACTIVE.equals(existing.get().getStatus())) {
            throw ApiException.unprocessable(
                    "self_compare",
                    "Le spécimen comparé à lui-même donne " + scored.verdict() + ". Le gabarit actif est inchangé.");
        }
        String sha = templates.storeSpecimen(folder, photo);
        Instant now = Instant.now();
        AuthenticityEntry entry = existing.orElseGet(
                () -> new AuthenticityEntry(UUID.randomUUID(), parsed.documentId(), parsed.version(), now));
        entry.publish(
                parsed.version(),
                new String(coco, StandardCharsets.UTF_8),
                sha,
                conforme ? AuthenticityEntry.ACTIVE : AuthenticityEntry.DRAFT,
                now);
        entries.save(entry);
        if (conforme) {
            templates.install(parsed);
        }
        audit.record(
                staff.id(),
                "staff.template_published",
                "authenticity_entry",
                entry.getId().toString(),
                null,
                reason,
                Map.of("document_id", parsed.documentId(), "status", entry.getStatus(), "verdict", scored.verdict()));
        return item(entry, scored.verdict());
    }

    @Transactional
    public void deleteTemplate(StaffPrincipal staff, UUID id, String rawReason) {
        requireAdministrator(staff);
        String reason = reason(rawReason);
        AuthenticityEntry entry = entries.findById(id).orElseThrow(() -> ApiException.notFound("Template not found"));
        entries.delete(entry);
        templates.withdraw(entry.getDocumentId());
        audit.record(
                staff.id(),
                "staff.template_deleted",
                "authenticity_entry",
                id.toString(),
                null,
                reason,
                Map.of("document_id", entry.getDocumentId()));
    }

    @Transactional
    public Snapshot updateFloors(StaffPrincipal staff, FloorWrite body) {
        requireAdministrator(staff);
        String reason = reason(body == null ? null : body.reason());
        if (body == null || body.identity() == null || body.authentication() == null || body.aml() == null) {
            throw ApiException.validation("Floors are required", List.of(new ErrorDetail("floors", "required")));
        }
        Snapshot saved = floors.replace(new Snapshot(
                new Identity(
                        number(body.identity().ocrReviewAt(), "ocr_review_at"),
                        number(body.identity().livenessPassAt(), "liveness_pass_at"),
                        number(body.identity().faceMatchFailAt(), "face_match_fail_at"),
                        number(body.identity().faceMatchPassAt(), "face_match_pass_at"),
                        integer(body.identity().linkTtlSeconds(), "link_ttl_seconds"),
                        integer(body.identity().maxCaptureAttempts(), "max_capture_attempts"),
                        integer(body.identity().maxLivenessAttempts(), "max_liveness_attempts")),
                new Authentication(
                        body.authentication().approvalFloor(),
                        body.authentication().reviewFloor(),
                        body.authentication().livenessPass(),
                        Boolean.TRUE.equals(body.authentication().livenessDisableable())),
                new Aml(
                        body.aml().reviewDefault(),
                        body.aml().confirmDefault(),
                        body.aml().confirmFloor(),
                        body.aml().sanctionRequired() == null || body.aml().sanctionRequired())));
        audit.record(
                staff.id(),
                "staff.floors_updated",
                "platform_floor",
                PlatformFloorService.ROW_ID,
                null,
                reason,
                Map.of());
        return saved;
    }

    private static TemplateItem item(AuthenticityEntry entry, String verdict) {
        return new TemplateItem(
                entry.getDocumentId(),
                entry.getVersion(),
                entry.isChecksumPresent(),
                entry.getId(),
                false,
                AuthenticityEntry.ACTIVE.equals(entry.getStatus()) ? "active" : "draft",
                verdict);
    }

    private static DocumentItem item(DocumentDefinition definition, String version) {
        return new DocumentItem(
                definition.getId(),
                definition.getCode(),
                definition.getCountry(),
                definition.getDocumentType(),
                definition.getSide(),
                definition.getMrzFormat().name(),
                version,
                definition.isEnabled());
    }

    private static String schema(String code, String country, String type, String side, String version, MrzFormat mrz) {
        String mrzField = mrz == MrzFormat.NONE ? "" : ",{\"name\":\"mrz\",\"type\":\"MRZ\",\"required\":true}";
        return """
                {"code":"%s","country":"%s","documentType":"%s","version":"%s","side":"%s","mrzFormat":"%s","fields":[{"name":"firstName","type":"NAME","required":true,"normalizer":"ICAO_NAME","hint":"copy every printed word, including a repeated given name. Read the printed zone and do not shorten the name to the MRZ"},{"name":"lastName","type":"NAME","required":true,"normalizer":"ICAO_NAME","hint":"copy every printed word, including a repeated name. Read the printed zone and do not shorten the name to the MRZ"},{"name":"dateOfBirth","type":"DATE","required":true,"normalizer":"ISO_DATE","formats":["yyyy-MM-dd"]},{"name":"expirationDate","type":"DATE","required":true,"normalizer":"ISO_DATE","formats":["yyyy-MM-dd"]},{"name":"documentNumber","type":"DOCUMENT_NUMBER","required":true}%s],"rules":[]}
                """
                .formatted(code, country, type, version, side, mrz.name(), mrzField)
                .trim();
    }

    private String alignHeader(
            String schemaJson, String code, String country, String type, String side, String version, MrzFormat mrz) {
        try {
            var node = objectMapper.readTree(schemaJson);
            if (node == null || !node.isObject()) {
                return schema(code, country, type, side, version, mrz);
            }
            ObjectNode object = (ObjectNode) node;
            object.put("code", code);
            object.put("country", country);
            object.put("documentType", type);
            object.put("side", side);
            object.put("version", version);
            object.put("mrzFormat", mrz.name());
            return objectMapper.writeValueAsString(object);
        } catch (Exception e) {
            return schema(code, country, type, side, version, mrz);
        }
    }

    private String schemaDocument(
            DocumentDefinition definition,
            String version,
            MrzFormat mrz,
            String jurisdiction,
            String reading,
            List<String> marks,
            List<FieldWrite> fieldWrites,
            List<RuleWrite> ruleWrites) {
        if (fieldWrites.isEmpty()) {
            throw ApiException.validation("Fields are required", List.of(new ErrorDetail("fields", "required")));
        }
        ObjectNode root = objectMapper.createObjectNode();
        root.put("code", definition.getCode());
        root.put("country", definition.getCountry());
        root.put("documentType", definition.getDocumentType());
        root.put("version", version);
        root.put("side", definition.getSide());
        root.put("mrzFormat", mrz.name());
        if (jurisdiction != null) {
            root.put("issuingJurisdiction", jurisdiction);
        }
        if (reading != null) {
            root.put("reading", reading);
        }
        if (!marks.isEmpty()) {
            ArrayNode markNodes = root.putArray("marks");
            marks.forEach(markNodes::add);
        }
        ArrayNode fieldNodes = root.putArray("fields");
        HashSet<String> names = new HashSet<>();
        for (FieldWrite field : fieldWrites) {
            fieldNodes.add(fieldNode(field, names));
        }
        ArrayNode ruleNodes = root.putArray("rules");
        for (RuleWrite rule : ruleWrites) {
            ruleNodes.add(ruleNode(rule));
        }
        try {
            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw ApiException.validation("Schema is invalid", List.of(new ErrorDetail("schema", "invalid")));
        }
    }

    private ObjectNode fieldNode(FieldWrite field, HashSet<String> names) {
        String name = field == null || field.name() == null ? "" : field.name().trim();
        if (!name.matches("^[A-Za-z][A-Za-z0-9]{0,63}$") || !names.add(name)) {
            throw ApiException.validation("Field name is invalid", List.of(new ErrorDetail("fields", "invalid")));
        }
        FieldValueType type = enumValue(FieldValueType.class, field.type());
        if (type == null) {
            throw ApiException.validation("Field type is invalid", List.of(new ErrorDetail("type", "invalid")));
        }
        List<String> formats = formats(field.formats(), type);
        String normalizer = optionalToken(field.normalizer(), "normalizer", "^[A-Z][A-Z0-9_]{0,31}$", 32);
        String hint = bounded(field.hint(), "hint", 500);
        ObjectNode node = objectMapper.createObjectNode();
        node.put("name", name);
        node.put("type", type.name());
        node.put("required", field.required() != null && field.required());
        if (normalizer != null) {
            node.put("normalizer", normalizer);
        }
        if (!formats.isEmpty()) {
            ArrayNode formatNodes = node.putArray("formats");
            formats.forEach(formatNodes::add);
        }
        if (hint != null) {
            node.put("hint", hint);
        }
        return node;
    }

    private ObjectNode ruleNode(RuleWrite rule) {
        RuleLevel level = enumValue(RuleLevel.class, rule == null ? null : rule.level());
        RuleSeverity severity = enumValue(RuleSeverity.class, rule == null ? null : rule.severity());
        String code = rule == null ? "" : token(rule.code(), "code", CODE);
        String expression = rule == null || rule.expression() == null ? "" : rule.expression().trim();
        if (level == null || severity == null || expression.isEmpty() || expression.length() > 255) {
            throw ApiException.validation("Rule is invalid", List.of(new ErrorDetail("rules", "invalid")));
        }
        ObjectNode node = objectMapper.createObjectNode();
        node.put("level", level.name());
        node.put("code", code);
        node.put("expression", expression);
        node.put("severity", severity.name());
        return node;
    }

    private static List<String> formats(List<String> raw, FieldValueType type) {
        List<String> values = new ArrayList<>();
        if (raw != null) {
            for (String item : raw) {
                if (item == null || item.isBlank()) {
                    throw ApiException.validation("Format is invalid", List.of(new ErrorDetail("formats", "invalid")));
                }
                String trimmed = item.trim();
                if (trimmed.length() > 40) {
                    throw ApiException.validation("Format is too long", List.of(new ErrorDetail("formats", "size")));
                }
                values.add(trimmed);
            }
        }
        if (type == FieldValueType.DATE && values.isEmpty()) {
            throw ApiException.validation("Date formats are required", List.of(new ErrorDetail("formats", "required")));
        }
        if (String.join(",", values).length() > 255) {
            throw ApiException.validation("Formats are too long", List.of(new ErrorDetail("formats", "size")));
        }
        return values;
    }

    private static String jurisdiction(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim().toUpperCase(Locale.ROOT);
        if (!value.matches("^[A-Z0-9]{1,16}$")) {
            throw ApiException.validation("Jurisdiction is invalid", List.of(new ErrorDetail("issuing_jurisdiction", "invalid")));
        }
        return value;
    }

    private static String reading(String raw) {
        return bounded(raw, "reading", 4000);
    }

    private static List<String> marks(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (String item : raw) {
            if (item == null || item.isBlank()) {
                continue;
            }
            String trimmed = item.trim();
            if (trimmed.length() > 160) {
                throw ApiException.validation("Mark is too long", List.of(new ErrorDetail("marks", "size")));
            }
            values.add(trimmed);
        }
        if (values.size() > 8) {
            throw ApiException.validation("Too many marks", List.of(new ErrorDetail("marks", "size")));
        }
        return List.copyOf(values);
    }

    private static String bounded(String raw, String field, int max) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.length() > max) {
            throw ApiException.validation("Value is too long", List.of(new ErrorDetail(field, "size")));
        }
        return trimmed;
    }

    private static String optionalToken(String raw, String field, String pattern, int max) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim().toUpperCase(Locale.ROOT);
        if (value.length() > max || !value.matches(pattern)) {
            throw ApiException.validation("Invalid value", List.of(new ErrorDetail(field, "invalid")));
        }
        return value;
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String documentId(String rawId, String version) {
        String id = rawId == null ? "" : rawId.trim().toUpperCase(Locale.ROOT);
        String[] parts = id.split(":", -1);
        if (parts.length != 3 || !CODE.matcher(parts[0]).matches() || !VERSION.matcher(parts[1]).matches() || sideOrNull(parts[2]) == null) {
            throw ApiException.validation(
                    "Document id must be CODE:VERSION:SIDE", List.of(new ErrorDetail("document_id", "invalid")));
        }
        if (version != null && !parts[1].equalsIgnoreCase(version)) {
            throw ApiException.validation(
                    "Version must match the document id", List.of(new ErrorDetail("version", "mismatch")));
        }
        return id;
    }

    private static String side(String raw) {
        String parsed = sideOrNull(raw);
        if (parsed == null) {
            throw ApiException.validation("Side must be FRONT or BACK", List.of(new ErrorDetail("side", "invalid")));
        }
        return parsed;
    }

    private static String sideOrNull(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim().toUpperCase(Locale.ROOT);
        return "FRONT".equals(value) || "BACK".equals(value) ? value : null;
    }

    private static MrzFormat mrz(String raw) {
        if (raw == null || raw.isBlank()) {
            throw ApiException.validation("MRZ format is required", List.of(new ErrorDetail("mrz_format", "required")));
        }
        try {
            return MrzFormat.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ApiException.validation("MRZ format is invalid", List.of(new ErrorDetail("mrz_format", "invalid")));
        }
    }

    private static String token(String raw, String field, Pattern pattern) {
        String value = raw == null ? "" : raw.trim();
        if ("country".equals(field) || "code".equals(field) || "document_type".equals(field)) {
            value = value.toUpperCase(Locale.ROOT);
        }
        if (!pattern.matcher(value).matches()) {
            throw ApiException.validation("Invalid value", List.of(new ErrorDetail(field, "invalid")));
        }
        return value;
    }

    private static double number(Double value, String field) {
        if (value == null) {
            throw ApiException.validation("Value is required", List.of(new ErrorDetail(field, "required")));
        }
        return value;
    }

    private static int integer(Integer value, String field) {
        if (value == null) {
            throw ApiException.validation("Value is required", List.of(new ErrorDetail(field, "required")));
        }
        return value;
    }

    private static void requireAdministrator(StaffPrincipal staff) {
        if (staff == null || !"administrateur".equals(staff.role())) {
            throw ApiException.forbidden("forbidden", "Administrator role required");
        }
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
