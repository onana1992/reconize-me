package com.kyc.enums;

import java.util.Locale;

public enum OrganizationStatus {
    ACTIVE("active"),
    SUSPENDED("suspended");

    private final String value;

    OrganizationStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static OrganizationStatus parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("organization status required");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (OrganizationStatus status : values()) {
            if (status.value.equals(normalized)) {
                return status;
            }
        }
        throw new IllegalArgumentException("organization status invalid");
    }
}
