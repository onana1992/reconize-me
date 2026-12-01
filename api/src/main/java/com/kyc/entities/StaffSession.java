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
@Table(name = "staff_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StaffSession {

    @Id
    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "staff_user_id", nullable = false)
    private UUID staffUserId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt;

    public StaffSession(String tokenHash, UUID staffUserId, Instant createdAt, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.staffUserId = staffUserId;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.lastSeenAt = createdAt;
    }

    public void expire(Instant at) {
        this.expiresAt = at;
    }

    public void seenAt(Instant at) {
        this.lastSeenAt = at;
    }
}
