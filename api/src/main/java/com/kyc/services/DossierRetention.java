package com.kyc.services;

import java.time.Instant;
import java.time.ZoneOffset;

/** Conservation du dossier d'identification. Cinq ans, à partir de la décision lorsqu'elle existe. */
public final class DossierRetention {

    public static final int YEARS = 5;

    private DossierRetention() {}

    public static Instant until(Instant basis) {
        return basis.atZone(ZoneOffset.UTC).plusYears(YEARS).toInstant();
    }
}
