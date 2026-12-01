package com.kyc.services;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Refuse identity, secret, and image content before a staff audit row is written. */
public final class StaffAuditPayload {

    public static final String REFUSED = "staff audit payload refused";

    private static final Set<String> FORBIDDEN = Set.of(
            "first_name", "last_name", "name", "birth_date", "document_number", "secret", "image");

    private StaffAuditPayload() {}

    public static void reject(Object value) {
        walk(value);
    }

    private static void walk(Object value) {
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey()).toLowerCase(Locale.ROOT);
                if (FORBIDDEN.contains(key)) {
                    throw new IllegalArgumentException(REFUSED);
                }
                walk(entry.getValue());
            }
            return;
        }
        if (value instanceof Iterable<?> items) {
            for (Object item : items) {
                walk(item);
            }
            return;
        }
        if (value instanceof String text && text.toLowerCase(Locale.ROOT).contains("data:image")) {
            throw new IllegalArgumentException(REFUSED);
        }
    }
}
