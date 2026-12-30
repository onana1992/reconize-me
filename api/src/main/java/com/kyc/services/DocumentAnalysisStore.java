package com.kyc.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.dto.documentia.DocumentScores;
import com.kyc.dto.documentia.MrzReport;
import com.kyc.dto.documentia.NormalizedField;
import com.kyc.dto.documentia.ParsedDocument;
import com.kyc.dto.documentia.ParsedDocument.Classification;
import com.kyc.dto.documentia.Typography;
import com.kyc.dto.documentia.ValidationIssue;
import com.kyc.entities.VerificationDocumentAnalysis;
import com.kyc.entities.VerificationDocumentAnalysisKey;
import com.kyc.enums.VerificationDecision;
import com.kyc.repositories.VerificationDocumentAnalysisRepository;
import com.kyc.services.IdvDecisionEngine.DecisionProfile;
import com.kyc.services.documentia.DocumentLiveView;
import com.kyc.services.documentia.DocumentValidator;
import com.kyc.services.documentia.SchemaEdition;
import com.kyc.services.documentia.SchemaRegistry;
import com.kyc.services.documentia.TypographyNeed;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Insère le dossier une fois par face. Une désactivation de schéma ne réécrit pas la ligne. */
@Service
public class DocumentAnalysisStore {

    private static final Logger log = LoggerFactory.getLogger(DocumentAnalysisStore.class);

    private final VerificationDocumentAnalysisRepository analyses;
    private final ObjectMapper objectMapper;

    public DocumentAnalysisStore(VerificationDocumentAnalysisRepository analyses, ObjectMapper objectMapper) {
        this.analyses = analyses;
        this.objectMapper = objectMapper;
    }

    public Optional<VerificationDocumentAnalysis> find(UUID verificationId, String side) {
        return analyses.findByVerificationIdAndSide(verificationId, side);
    }

    @Transactional
    public void replaceTypography(UUID verificationId, String side, Typography typography, String status) {
        find(verificationId, side).ifPresent(row -> {
            if (!"PENDING".equals(row.getTypographyStatus())) {
                return;
            }
            row.replaceTypography(json(typography), status);
            analyses.save(row);
        });
    }

    public boolean typographyPending(UUID verificationId, String side) {
        return find(verificationId, side)
                .map(row -> "PENDING".equals(row.getTypographyStatus()))
                .orElse(false);
    }

    public boolean typographyFailed(UUID verificationId) {
        return failed(verificationId, "FRONT") || failed(verificationId, "BACK");
    }

    private boolean failed(UUID verificationId, String side) {
        return find(verificationId, side)
                .map(row -> "FAILED".equals(row.getTypographyStatus()))
                .orElse(false);
    }

    public void delete(UUID verificationId, String side) {
        if (verificationId == null || side == null || side.isBlank()) {
            return;
        }
        analyses.deleteById(new VerificationDocumentAnalysisKey(verificationId, side));
    }

    public void saveAccepted(UUID verificationId, DocumentLiveView view, String side, Instant now) {
        if (view == null || !view.accepted() || side == null || side.isBlank()) {
            return;
        }
        if (analyses.existsById(new VerificationDocumentAnalysisKey(verificationId, side))) {
            return;
        }
        ParsedDocument parsed = (ParsedDocument) view.response().parsed();
        Map<String, Object> detection = new LinkedHashMap<>();
        detection.put("documentDetected", parsed.documentDetected());
        detection.put("detection", parsed.detection());
        detection.put("quality", parsed.quality());
        String typographyStatus = parsed.typography() != null
                ? "DONE"
                : TypographyNeed.measure(parsed) ? "PENDING" : "SKIPPED";
        analyses.save(new VerificationDocumentAnalysis(
                verificationId,
                side,
                view.response().schemaVersionId(),
                "vision_llm",
                view.modelId(),
                json(detection),
                json(parsed.classification()),
                json(view.fields()),
                json(view.response().mrz()),
                json(view.validation()),
                json(view.response().indicators()),
                json(view.response().scores()),
                json(parsed.typography()),
                typographyStatus,
                now));
        Typography typography = parsed.typography();
        log.info(
                "document-ia stored verificationId={} schemaVersionId={} side={} provider=vision_llm typographyLabels={} typographyValues={}",
                verificationId,
                view.response().schemaVersionId(),
                side,
                typography == null ? null : typography.labelsScore(),
                typography == null ? null : typography.valuesScore());
    }

    public IdvDecisionEngine.Result replay(VerificationDocumentAnalysis row, SchemaRegistry registry, IdvDecisionEngine engine) {
        return replay(row, registry, engine, DecisionProfile.platform(), null);
    }

    public IdvDecisionEngine.Result replay(
            VerificationDocumentAnalysis row,
            SchemaRegistry registry,
            IdvDecisionEngine engine,
            DecisionProfile profile,
            Set<String> acceptedCodes) {
        try {
            Classification classification = read(row.getClassificationJson(), Classification.class);
            List<NormalizedField> fields = readList(row.getFieldsJson(), new TypeReference<>() {});
            List<ValidationIssue> validation = readList(row.getValidationJson(), new TypeReference<>() {});
            MrzReport mrz = read(row.getMrzJson(), MrzReport.class);
            List<String> indicators = readList(row.getIndicatorsJson(), new TypeReference<>() {});
            DocumentScores scores = read(row.getScoresJson(), DocumentScores.class);
            SchemaEdition edition = registry.edition(row.getSchemaVersionId()).orElse(null);
            Map<String, Object> identity = identity(edition, classification, fields);
            ParsedDocument document = new ParsedDocument(
                    true,
                    "DOCUMENT_PRESENT",
                    null,
                    classification,
                    null,
                    List.of(),
                    List.of(),
                    indicators,
                    identity,
                    typography(row));
            DecisionProfile bounds = profile == null ? DecisionProfile.platform() : profile;
            DocumentValidator.Prepared prepared = DocumentValidator.prepare(
                    edition,
                    document,
                    fields,
                    validation,
                    mrz,
                    true,
                    null,
                    bounds.ocrReviewAt());
            String band = scores == null ? null : scores.band();
            IdvDecisionEngine.VisionFacts facts = prepared.facts();
            prepared = new DocumentValidator.Prepared(
                    prepared.validation(),
                    prepared.indicators(),
                    new IdvDecisionEngine.VisionFacts(
                            facts.readable(),
                            facts.captureReason(),
                            facts.expired(),
                            facts.unknown(),
                            facts.wrongSide(),
                            facts.missingRequired(),
                            facts.mrzFailed(),
                            facts.mrzRefusal(),
                            facts.lowOcr(),
                            facts.suspicious(),
                            band,
                            facts.hasError(),
                            facts.hasWarning(),
                            facts.extractedIdentity(),
                            facts.mrzStatus(),
                            facts.typographyDeviation()),
                    prepared.signals());
            boolean outside = outsideCorridor(classification, acceptedCodes, registry);
            IdvDecisionEngine.Result result =
                    engine.decideVision(prepared.signals(), prepared.facts(), bounds, outside).result();
            if (result.decision() == null) {
                return new IdvDecisionEngine.Result(
                        VerificationDecision.REVIEW, result.reasons(), result.signals(), result.extractedIdentity());
            }
            return result;
        } catch (RuntimeException e) {
            log.info("document-ia replay skipped verificationId={} side={}", row.getVerificationId(), row.getSide());
            return engine.review("provider_unavailable");
        }
    }

    private static boolean outsideCorridor(
            Classification classification, Set<String> acceptedCodes, SchemaRegistry registry) {
        if (acceptedCodes == null || classification == null || classification.code() == null) {
            return false;
        }
        String code = classification.code();
        if (code.isBlank() || "UNKNOWN".equals(code) || acceptedCodes.contains(code)) {
            return false;
        }
        return !registry.findActives(code).isEmpty();
    }

    public Optional<Classification> classification(UUID verificationId, String side) {
        if (verificationId == null || side == null) {
            return Optional.empty();
        }
        return find(verificationId, side).map(this::readClassification);
    }

    public String documentCode(UUID verificationId, String side) {
        if (verificationId == null || side == null) {
            return null;
        }
        return find(verificationId, side).map(this::code).orElse(null);
    }

    /** Le recto et le verso d'une vérification doivent avoir le même code de pièce. */
    public boolean sameDocument(VerificationDocumentAnalysis front, VerificationDocumentAnalysis back) {
        String frontCode = code(front);
        return frontCode != null && frontCode.equals(code(back));
    }

    private String code(VerificationDocumentAnalysis row) {
        Classification classification = readClassification(row);
        return classification == null ? null : classification.code();
    }

    private Classification readClassification(VerificationDocumentAnalysis row) {
        try {
            return read(row.getClassificationJson(), Classification.class);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private Typography typography(VerificationDocumentAnalysis row) {
        try {
            return read(row.getTypographyJson(), Typography.class);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private Map<String, Object> identity(
            SchemaEdition edition, Classification classification, List<NormalizedField> fields) {
        Map<String, Object> identity = new LinkedHashMap<>();
        put(identity, "first_name", value(fields, "firstName"));
        put(identity, "last_name", value(fields, "lastName"));
        put(identity, "birth_date", value(fields, "dateOfBirth"));
        put(identity, "document_number", value(fields, "documentNumber"));
        put(identity, "expiration_date", value(fields, "expirationDate"));
        if (edition != null) {
            identity.put("document_type", edition.documentType().toLowerCase(Locale.ROOT));
            identity.put("document_country", edition.country());
            if (edition.issuingJurisdiction() != null) {
                identity.put("issuing_jurisdiction", edition.issuingJurisdiction());
            }
            identity.put("schema_version", edition.version());
        }
        if (classification != null && classification.code() != null) {
            identity.put("document_code", classification.code());
        }
        return Map.copyOf(identity);
    }

    private static String value(List<NormalizedField> fields, String name) {
        if (fields == null) {
            return null;
        }
        for (NormalizedField field : fields) {
            if (name.equals(field.field()) && "VALID".equals(field.validationStatus())) {
                return field.normalizedValue();
            }
        }
        return null;
    }

    private static void put(Map<String, Object> identity, String key, String value) {
        if (value != null && !value.isBlank()) {
            identity.put(key, value);
        }
    }

    private String json(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.info("document-ia store skipped a json block");
            return null;
        }
    }

    private <T> T read(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("stored json");
        }
    }

    private <T> List<T> readList(String json, TypeReference<List<T>> type) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            List<T> values = objectMapper.readValue(json, type);
            return values == null ? List.of() : values;
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("stored json");
        }
    }
}
