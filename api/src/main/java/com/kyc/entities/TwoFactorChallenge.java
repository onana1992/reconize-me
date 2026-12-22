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

@Entity
@Table(name = "two_factor_challenges")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TwoFactorChallenge {

    public static final String PURPOSE_LOGIN = "login";
    public static final String PURPOSE_ENABLE = "enable";
    public static final String PURPOSE_DISABLE = "disable";
    public static final int MAX_ATTEMPTS = 5;

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 16)
    private String purpose;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "code_hash", nullable = false, length = 64)
    private String codeHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "last_sent_at", nullable = false)
    private Instant lastSentAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public TwoFactorChallenge(
            UUID id,
            UUID userId,
            String purpose,
            String tokenHash,
            String codeHash,
            Instant expiresAt,
            Instant createdAt) {
        this.id = id;
        this.userId = userId;
        this.purpose = purpose;
        this.tokenHash = tokenHash;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
        this.lastSentAt = createdAt;
        this.createdAt = createdAt;
    }

    public boolean usable(Instant now) {
        return consumedAt == null && now.isBefore(expiresAt) && attemptCount < MAX_ATTEMPTS;
    }

    public boolean open() {
        return consumedAt == null;
    }

    public void consume(Instant at) {
        this.consumedAt = at;
    }

    public void recordFailure() {
        this.attemptCount += 1;
    }

    public boolean locked() {
        return attemptCount >= MAX_ATTEMPTS;
    }

    public void rotate(String codeHash, Instant expiresAt, Instant sentAt) {
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
        this.lastSentAt = sentAt;
        this.attemptCount = 0;
    }
}
