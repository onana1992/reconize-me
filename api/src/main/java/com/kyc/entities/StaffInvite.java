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
@Table(name = "staff_invites")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StaffInvite {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false, length = 32)
    private String role;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "pending_key")
    private String pendingKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "invited_by", nullable = false)
    private UUID invitedBy;

    public StaffInvite(
            UUID id,
            String email,
            String role,
            String tokenHash,
            Instant expiresAt,
            Instant createdAt,
            UUID invitedBy) {
        this.id = id;
        this.email = email;
        this.role = role;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.pendingKey = email;
        this.createdAt = createdAt;
        this.invitedBy = invitedBy;
    }

    public boolean pending(Instant now) {
        return acceptedAt == null && expiresAt.isAfter(now);
    }

    public void rotate(String tokenHash, Instant expiresAt, String role) {
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.role = role;
    }

    public void accept(Instant at, String burnedTokenHash) {
        this.acceptedAt = at;
        this.pendingKey = null;
        this.tokenHash = burnedTokenHash;
        this.expiresAt = at;
    }
}
