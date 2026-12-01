package com.kyc.security;

import java.util.Locale;

public enum StaffRole {
    SUPPORT("support"),
    CONFORMITE("conformite"),
    ADMINISTRATEUR("administrateur");

    private final String value;

    StaffRole(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static StaffRole parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("staff role required");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (StaffRole role : values()) {
            if (role.value.equals(normalized)) {
                return role;
            }
        }
        throw new IllegalArgumentException("staff role invalid");
    }
}
