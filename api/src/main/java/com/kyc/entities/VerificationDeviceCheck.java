package com.kyc.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "verification_device_checks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VerificationDeviceCheck {

    @Id
    @Column(name = "verification_id")
    private UUID verificationId;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "fingerprint_hash", nullable = false, length = 64)
    private String fingerprintHash;

    @Column(name = "ip_hash", length = 64)
    private String ipHash;

    @Column(name = "account_hash", length = 64)
    private String accountHash;

    @Column(name = "installation_hash", length = 64)
    private String installationHash;

    @Column(name = "ip_country", length = 2)
    private String ipCountry;

    @Column(name = "reputation_score", precision = 4, scale = 3)
    private BigDecimal reputationScore;

    @Column(nullable = false, length = 16)
    private String effect;

    @Column(name = "reason_code", length = 64)
    private String reasonCode;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public VerificationDeviceCheck(
            UUID verificationId,
            UUID organizationId,
            String fingerprintHash,
            String ipHash,
            String accountHash,
            String installationHash,
            String effect,
            String reasonCode,
            Instant createdAt) {
        this.verificationId = verificationId;
        this.organizationId = organizationId;
        this.fingerprintHash = fingerprintHash;
        this.ipHash = ipHash;
        this.accountHash = accountHash;
        this.installationHash = installationHash;
        this.effect = effect;
        this.reasonCode = reasonCode;
        this.createdAt = createdAt;
    }

    public void rewrite(
            String fingerprintHash,
            String ipHash,
            String accountHash,
            String installationHash,
            String effect,
            String reasonCode) {
        this.fingerprintHash = fingerprintHash;
        this.ipHash = ipHash;
        this.accountHash = accountHash;
        this.installationHash = installationHash;
        this.effect = effect;
        this.reasonCode = reasonCode;
    }
}
