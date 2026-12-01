package com.kyc.security;

import java.util.Locale;

public enum StaffStatus {
    ACTIVE("active"),
    DISABLED("disabled");

    private final String value;

    StaffStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static StaffStatus parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("staff status required");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (StaffStatus status : values()) {
            if (status.value.equals(normalized)) {
                return status;
            }
        }
        throw new IllegalArgumentException("staff status invalid");
    }
}
