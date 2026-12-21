package com.kyc.entities;

import com.kyc.enums.IdentityScreeningEffect;
import com.kyc.enums.VerificationDecision;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

@Entity
@Table(
        name = "idv_policies",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "uq_idv_policies_integration_version",
                    columnNames = {"integration_id", "version"}),
            @UniqueConstraint(name = "uq_idv_policies_active", columnNames = "active_marker")
        })
@Getter
public class IdvPolicy {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "integration_id")
    private UUID integrationId;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "active_marker", length = 36)
    private String activeMarker;

    @Enumerated(EnumType.STRING)
    @Column(name = "expired_outcome", nullable = false, length = 16)
    private VerificationDecision expiredOutcome;

    @Enumerated(EnumType.STRING)
    @Column(name = "attempts_outcome", nullable = false, length = 16)
    private VerificationDecision attemptsOutcome;

    @Column(name = "ocr_review_at", nullable = false, precision = 4, scale = 3)
    private BigDecimal ocrReviewAt;

    @Column(name = "liveness_pass_at", nullable = false, precision = 4, scale = 3)
    private BigDecimal livenessPassAt;

    @Column(name = "face_match_fail_at", nullable = false, precision = 4, scale = 3)
    private BigDecimal faceMatchFailAt;

    @Column(name = "face_match_pass_at", nullable = false, precision = 4, scale = 3)
    private BigDecimal faceMatchPassAt;

    @Column(name = "link_ttl_seconds", nullable = false)
    private int linkTtlSeconds;

    @Column(name = "max_capture_attempts", nullable = false)
    private int maxCaptureAttempts;

    @Column(name = "max_liveness_attempts", nullable = false)
    private int maxLivenessAttempts;

    @Column(name = "screening_enabled", nullable = false)
    private boolean screeningEnabled;

    @Enumerated(EnumType.STRING)
    @Column(name = "screening_on_match", nullable = false, length = 16)
    private IdentityScreeningEffect screeningOnMatch;

    @Column(name = "enrollment_enabled", nullable = false)
    private boolean enrollmentEnabled;

    @Enumerated(EnumType.STRING)
    @Column(name = "device_risk_outcome", nullable = false, length = 16)
    private VerificationDecision deviceRiskOutcome;

    @Column(name = "velocity_window_seconds", nullable = false)
    private int velocityWindowSeconds;

    @Column(name = "velocity_device_max", nullable = false)
    private int velocityDeviceMax;

    @Column(name = "velocity_ip_max", nullable = false)
    private int velocityIpMax;

    @Column(name = "velocity_account_max", nullable = false)
    private int velocityAccountMax;

    @Column(name = "ip_reputation_at", nullable = false, precision = 4, scale = 3)
    private BigDecimal ipReputationAt;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    @Column(name = "published_by", nullable = false)
    private UUID publishedBy;

    @Column(name = "retention_months", nullable = false)
    private int retentionMonths;

    protected IdvPolicy() {}

    public IdvPolicy(
            UUID id,
            UUID organizationId,
            UUID integrationId,
            int version,
            VerificationDecision expiredOutcome,
            VerificationDecision attemptsOutcome,
            BigDecimal ocrReviewAt,
            BigDecimal livenessPassAt,
            BigDecimal faceMatchFailAt,
            BigDecimal faceMatchPassAt,
            int linkTtlSeconds,
            int maxCaptureAttempts,
            int maxLivenessAttempts,
            boolean screeningEnabled,
            IdentityScreeningEffect screeningOnMatch,
            boolean enrollmentEnabled,
            UUID publishedBy,
            Instant publishedAt) {
        this(
                id,
                organizationId,
                integrationId,
                version,
                expiredOutcome,
                attemptsOutcome,
                ocrReviewAt,
                livenessPassAt,
                faceMatchFailAt,
                faceMatchPassAt,
                linkTtlSeconds,
                maxCaptureAttempts,
                maxLivenessAttempts,
                screeningEnabled,
                screeningOnMatch,
                enrollmentEnabled,
                VerificationDecision.REVIEW,
                86_400,
                3,
                5,
                3,
                new BigDecimal("0.900"),
                publishedBy,
                publishedAt,
                com.kyc.services.DossierRetention.MONTHS_DEFAULT);
    }

    public IdvPolicy(
            UUID id,
            UUID organizationId,
            UUID integrationId,
            int version,
            VerificationDecision expiredOutcome,
            VerificationDecision attemptsOutcome,
            BigDecimal ocrReviewAt,
            BigDecimal livenessPassAt,
            BigDecimal faceMatchFailAt,
            BigDecimal faceMatchPassAt,
            int linkTtlSeconds,
            int maxCaptureAttempts,
            int maxLivenessAttempts,
            boolean screeningEnabled,
            IdentityScreeningEffect screeningOnMatch,
            boolean enrollmentEnabled,
            VerificationDecision deviceRiskOutcome,
            int velocityWindowSeconds,
            int velocityDeviceMax,
            int velocityIpMax,
            int velocityAccountMax,
            BigDecimal ipReputationAt,
            UUID publishedBy,
            Instant publishedAt,
            int retentionMonths) {
        this.id = id;
        this.organizationId = organizationId;
        this.integrationId = integrationId;
        this.version = version;
        this.active = true;
        this.activeMarker = integrationId.toString();
        this.expiredOutcome = expiredOutcome;
        this.attemptsOutcome = attemptsOutcome;
        this.ocrReviewAt = ocrReviewAt;
        this.livenessPassAt = livenessPassAt;
        this.faceMatchFailAt = faceMatchFailAt;
        this.faceMatchPassAt = faceMatchPassAt;
        this.linkTtlSeconds = linkTtlSeconds;
        this.maxCaptureAttempts = maxCaptureAttempts;
        this.maxLivenessAttempts = maxLivenessAttempts;
        this.screeningEnabled = screeningEnabled;
        this.screeningOnMatch = screeningOnMatch;
        this.enrollmentEnabled = enrollmentEnabled;
        this.deviceRiskOutcome = deviceRiskOutcome;
        this.velocityWindowSeconds = velocityWindowSeconds;
        this.velocityDeviceMax = velocityDeviceMax;
        this.velocityIpMax = velocityIpMax;
        this.velocityAccountMax = velocityAccountMax;
        this.ipReputationAt = ipReputationAt;
        this.publishedBy = publishedBy;
        this.publishedAt = publishedAt;
        this.retentionMonths = retentionMonths;
    }

    public void retire() {
        this.active = false;
        this.activeMarker = null;
    }
}
