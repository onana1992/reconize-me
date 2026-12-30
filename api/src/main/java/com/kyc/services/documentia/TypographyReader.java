package com.kyc.services.documentia;

import com.fasterxml.jackson.databind.JsonNode;
import com.kyc.dto.documentia.ParsedDocument.ExtractedField;
import com.kyc.dto.documentia.Typography;
import com.kyc.dto.documentia.Typography.LabelDeviation;
import com.kyc.dto.documentia.Typography.Labels;
import com.kyc.dto.documentia.Typography.ValueCheck;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lit le bloc {@code typography} du modèle. Un bloc absent ou mal formé donne {@code null} :
 * il ne fait jamais échouer la lecture de la pièce. Un écart lu envoie ensuite le dossier en revue.
 */
final class TypographyReader {

    static final String COHERENT = "coherent";
    static final String INCOHERENT = "incoherent";
    static final String UNMEASURED = "unmeasured";
    static final String NOT_APPLICABLE = "not_applicable";
    static final String SLIGHT = "slight";
    static final String STRONG = "strong";

    private static final String WEIGHT = "different_weight";
    private static final Set<String> STATUSES = Set.of(COHERENT, INCOHERENT, UNMEASURED, NOT_APPLICABLE);
    private static final Set<String> DEVIATIONS = Set.of(
            "different_font", "different_size", WEIGHT, "different_slant", "misaligned", "irregular_spacing");
    /** La MRZ a sa propre police et un code-barres n'est pas du texte imprimé. */
    private static final Set<String> SKIPPED_FIELDS = Set.of("mrz", "barcode");
    private static final int MAX_LABEL_LENGTH = 64;

    private TypographyReader() {}

    static Typography read(JsonNode node, List<ExtractedField> fields) {
        if (node == null || !node.isObject()) {
            return null;
        }
        Labels labels = labels(node.get("labels"));
        List<ValueCheck> values = values(node.get("values"), fields);
        if (labels == null && values.isEmpty()) {
            return null;
        }
        return new Typography(labels, values, TypographyScorer.labels(labels), TypographyScorer.values(values));
    }

    private static Labels labels(JsonNode node) {
        if (node == null || !node.isObject()) {
            return null;
        }
        String status = closed(node.get("status"), STATUSES);
        if (status == null) {
            return null;
        }
        Integer measured = positive(node.get("measured"));
        if (!COHERENT.equals(status) && !INCOHERENT.equals(status)) {
            return new Labels(status, measured, List.of());
        }
        List<LabelDeviation> deviations = new ArrayList<>();
        boolean onlyWeight = false;
        JsonNode items = node.get("deviations");
        if (items != null && items.isArray()) {
            for (JsonNode item : items) {
                String deviation = closed(item.get("deviation"), DEVIATIONS);
                if (WEIGHT.equals(deviation)) {
                    onlyWeight = true;
                } else if (deviation != null) {
                    deviations.add(new LabelDeviation(label(item.get("label")), severity(item), deviation));
                }
            }
        }
        if (!deviations.isEmpty()) {
            return new Labels(INCOHERENT, measured, List.copyOf(deviations));
        }
        // Le gras est ignoré entre intitulés. Un écart annoncé sans détail lisible n'est pas une mesure.
        boolean coherent = COHERENT.equals(status) || onlyWeight;
        return new Labels(coherent ? COHERENT : UNMEASURED, measured, List.of());
    }

    private static List<ValueCheck> values(JsonNode node, List<ExtractedField> fields) {
        if (node == null || !node.isArray()) {
            return List.of();
        }
        Map<String, String> printed = new LinkedHashMap<>();
        for (ExtractedField field : fields) {
            if (field.value() != null && !SKIPPED_FIELDS.contains(field.field())) {
                printed.putIfAbsent(field.field(), field.value().trim());
            }
        }
        Map<String, ValueCheck> checks = new LinkedHashMap<>();
        for (JsonNode item : node) {
            String field = text(item.get("field"));
            String status = closed(item.get("status"), STATUSES);
            if (field == null || status == null || !printed.containsKey(field)) {
                continue;
            }
            if (printed.get(field).length() < 2) {
                status = NOT_APPLICABLE;
            }
            ValueCheck check = INCOHERENT.equals(status)
                    ? new ValueCheck(
                            field,
                            status,
                            severity(item),
                            positive(item.get("word")),
                            closed(item.get("deviation"), DEVIATIONS))
                    : new ValueCheck(field, status, null, null, null);
            checks.putIfAbsent(field, check);
        }
        return List.copyOf(checks.values());
    }

    /** Une sévérité absente ou inconnue reste légère : le doute ne s'aggrave pas seul. */
    private static String severity(JsonNode item) {
        return STRONG.equals(text(item.get("severity"))) ? STRONG : SLIGHT;
    }

    private static String label(JsonNode node) {
        String label = text(node);
        return label == null || label.length() <= MAX_LABEL_LENGTH ? label : label.substring(0, MAX_LABEL_LENGTH);
    }

    private static String closed(JsonNode node, Set<String> allowed) {
        String value = text(node);
        return value != null && allowed.contains(value) ? value : null;
    }

    private static Integer positive(JsonNode node) {
        return node != null && node.isInt() && node.intValue() > 0 ? node.intValue() : null;
    }

    private static String text(JsonNode node) {
        if (node == null || !node.isTextual() || node.asText().isBlank()) {
            return null;
        }
        return node.asText().trim();
    }
}
