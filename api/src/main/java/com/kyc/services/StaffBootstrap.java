package com.kyc.services;

import com.kyc.entities.StaffUser;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.security.StaffRole;
import com.kyc.security.StaffStatus;
import java.time.Instant;
import java.util.UUID;

public final class StaffBootstrap {

    private StaffBootstrap() {}

    public static void ensure(StaffUserRepository users, String email, String passwordHash, Instant now) {
        if (users.count() > 0) {
            return;
        }
        String normalizedEmail = email == null ? "" : email.trim();
        String hash = passwordHash == null ? "" : passwordHash.trim();
        if (normalizedEmail.isEmpty() && hash.isEmpty()) {
            return;
        }
        if (normalizedEmail.isEmpty()) {
            throw new IllegalStateException(
                    "kyc.admin.bootstrap-email is required when kyc.admin.bootstrap-password-hash is set");
        }
        if (hash.isEmpty()) {
            throw new IllegalStateException(
                    "kyc.admin.bootstrap-password-hash is required when kyc.admin.bootstrap-email is set");
        }
        if (!hash.startsWith("$2a$") && !hash.startsWith("$2b$") && !hash.startsWith("$2y$")) {
            throw new IllegalStateException("kyc.admin.bootstrap-password-hash must be a BCrypt hash");
        }
        users.save(new StaffUser(
                UUID.randomUUID(),
                StaffAuthService.normalize(normalizedEmail),
                hash,
                StaffRole.ADMINISTRATEUR,
                StaffStatus.ACTIVE,
                now));
    }
}
