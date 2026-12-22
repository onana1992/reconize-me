package com.kyc.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    @Setter
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Setter
    @Column(name = "first_name")
    private String firstName;

    @Setter
    @Column(name = "last_name")
    private String lastName;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "two_factor_enabled", nullable = false)
    private boolean twoFactorEnabled;

    @Column(name = "two_factor_enabled_at")
    private Instant twoFactorEnabledAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public User(UUID id, String email, String passwordHash, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    public boolean isVerified() {
        return emailVerifiedAt != null;
    }

    public void markVerified(Instant at) {
        this.emailVerifiedAt = at;
    }

    public boolean isTwoFactorEnabled() {
        return twoFactorEnabled;
    }

    public void enableTwoFactor(Instant at) {
        this.twoFactorEnabled = true;
        this.twoFactorEnabledAt = at;
    }

    public void disableTwoFactor() {
        this.twoFactorEnabled = false;
        this.twoFactorEnabledAt = null;
    }
}
