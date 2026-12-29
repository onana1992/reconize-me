package com.kyc.dto.documentia;

import java.util.List;

/**
 * Cohérence typographique d'une face, observée par le modèle dans l'appel de lecture.
 * Les deux scores sont calculés en Java. Ce bloc n'entre pas dans la décision.
 */
public record Typography(Labels labels, List<ValueCheck> values, Double labelsScore, Double valuesScore) {

    /** Les intitulés comparés entre eux. {@code measured} est le nombre d'intitulés jugés. */
    public record Labels(String status, Integer measured, List<LabelDeviation> deviations) {}

    public record LabelDeviation(String label, String severity, String deviation) {}

    /** Une valeur comparée à elle-même. {@code word} est le rang du mot en écart, à partir de 1. */
    public record ValueCheck(String field, String status, String severity, Integer word, String deviation) {}
}
