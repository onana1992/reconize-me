package com.kyc.services.documentia;

import com.kyc.dto.documentia.Typography.LabelDeviation;
import com.kyc.dto.documentia.Typography.Labels;
import com.kyc.dto.documentia.Typography.ValueCheck;
import java.util.List;

/** Scores typographiques dans {@code [0,1]}. {@code null} veut dire non mesuré, jamais zéro. */
final class TypographyScorer {

    private static final double SLIGHT_PENALTY = 0.5;
    private static final double STRONG_PENALTY = 1.0;
    /** Un intitulé seul n'a rien à quoi se comparer. */
    private static final int MIN_LABELS = 2;

    private TypographyScorer() {}

    static Double labels(Labels labels) {
        if (labels == null
                || labels.measured() == null
                || labels.measured() < MIN_LABELS
                || !judged(labels.status())) {
            return null;
        }
        double penalty = 0;
        for (LabelDeviation deviation : labels.deviations()) {
            penalty += penalty(deviation.severity());
        }
        return rounded(Math.max(0, 1 - penalty / labels.measured()));
    }

    /** La valeur la plus faible de la face. Une moyenne noierait un seul nom modifié. */
    static Double values(List<ValueCheck> values) {
        Double lowest = null;
        for (ValueCheck value : values) {
            if (!judged(value.status())) {
                continue;
            }
            double score = TypographyReader.INCOHERENT.equals(value.status()) ? 1 - penalty(value.severity()) : 1;
            if (lowest == null || score < lowest) {
                lowest = score;
            }
        }
        return lowest;
    }

    private static boolean judged(String status) {
        return TypographyReader.COHERENT.equals(status) || TypographyReader.INCOHERENT.equals(status);
    }

    private static double penalty(String severity) {
        return TypographyReader.STRONG.equals(severity) ? STRONG_PENALTY : SLIGHT_PENALTY;
    }

    private static double rounded(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
