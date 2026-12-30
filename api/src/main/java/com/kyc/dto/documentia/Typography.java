package com.kyc.dto.documentia;

import java.util.List;

/**
 * Cohérence typographique d'une face, lue par le modèle dans l'appel de lecture.
 * Les deux scores sont calculés en Java. Un écart envoie le dossier en revue.
 */
public record Typography(Labels labels, List<ValueCheck> values, Double labelsScore, Double valuesScore) {

    /** Un intitulé ou une valeur {@code incoherent} est un écart, léger ou fort. */
    public boolean deviation() {
        if (labels != null && "incoherent".equals(labels.status())) {
            return true;
        }
        if (values == null) {
            return false;
        }
        for (ValueCheck value : values) {
            if (value != null && "incoherent".equals(value.status())) {
                return true;
            }
        }
        return false;
    }

    /** Les intitulés comparés entre eux. {@code measured} est le nombre d'intitulés jugés. */
    public record Labels(String status, Integer measured, List<LabelDeviation> deviations) {}

    public record LabelDeviation(String label, String severity, String deviation) {}

    /** Une valeur comparée à elle-même. {@code word} est le rang du mot en écart, à partir de 1. */
    public record ValueCheck(String field, String status, String severity, Integer word, String deviation) {}
}
