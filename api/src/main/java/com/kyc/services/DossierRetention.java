package com.kyc.services;

import java.time.Instant;
import java.time.ZoneOffset;

/** Conservation d'un dossier. La durée vient de la règle de l'intégration, en mois. */
public final class DossierRetention {

    public static final int MONTHS_MIN = 1;
    public static final int MONTHS_MAX = 60;
    public static final int MONTHS_DEFAULT = 36;

    private DossierRetention() {}

    public static Instant until(Instant basis) {
        return until(basis, MONTHS_DEFAULT);
    }

    public static Instant until(Instant basis, int months) {
        int span = months < MONTHS_MIN || months > MONTHS_MAX ? MONTHS_DEFAULT : months;
        return basis.atZone(ZoneOffset.UTC).plusMonths(span).toInstant();
    }
}
