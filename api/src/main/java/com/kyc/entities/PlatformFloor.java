package com.kyc.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "platform_floors")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformFloor {

    @Id
    @Column(length = 16)
    private String id;

    @Column(name = "ocr_review_at", nullable = false)
    private double ocrReviewAt;

    @Column(name = "liveness_pass_at", nullable = false)
    private double livenessPassAt;

    @Column(name = "face_match_fail_at", nullable = false)
    private double faceMatchFailAt;

    @Column(name = "face_match_pass_at", nullable = false)
    private double faceMatchPassAt;

    @Column(name = "link_ttl_seconds", nullable = false)
    private int linkTtlSeconds;

    @Column(name = "max_capture_attempts", nullable = false)
    private int maxCaptureAttempts;

    @Column(name = "max_liveness_attempts", nullable = false)
    private int maxLivenessAttempts;

    @Column(name = "auth_approval", nullable = false, precision = 4, scale = 3)
    private BigDecimal authApproval;

    @Column(name = "auth_review", nullable = false, precision = 4, scale = 3)
    private BigDecimal authReview;

    @Column(name = "auth_liveness", nullable = false, precision = 4, scale = 3)
    private BigDecimal authLiveness;

    @Column(name = "auth_liveness_disableable", nullable = false)
    private boolean authLivenessDisableable;

    @Column(name = "aml_review", nullable = false, precision = 4, scale = 3)
    private BigDecimal amlReview;

    @Column(name = "aml_confirm", nullable = false, precision = 4, scale = 3)
    private BigDecimal amlConfirm;

    @Column(name = "aml_confirm_floor", nullable = false, precision = 4, scale = 3)
    private BigDecimal amlConfirmFloor;

    @Column(name = "aml_sanction_required", nullable = false)
    private boolean amlSanctionRequired;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public PlatformFloor(String id) {
        this.id = id;
    }

    public void apply(
            double ocrReviewAt,
            double livenessPassAt,
            double faceMatchFailAt,
            double faceMatchPassAt,
            int linkTtlSeconds,
            int maxCaptureAttempts,
            int maxLivenessAttempts,
            BigDecimal authApproval,
            BigDecimal authReview,
            BigDecimal authLiveness,
            boolean authLivenessDisableable,
            BigDecimal amlReview,
            BigDecimal amlConfirm,
            BigDecimal amlConfirmFloor,
            boolean amlSanctionRequired,
            Instant now) {
        this.ocrReviewAt = ocrReviewAt;
        this.livenessPassAt = livenessPassAt;
        this.faceMatchFailAt = faceMatchFailAt;
        this.faceMatchPassAt = faceMatchPassAt;
        this.linkTtlSeconds = linkTtlSeconds;
        this.maxCaptureAttempts = maxCaptureAttempts;
        this.maxLivenessAttempts = maxLivenessAttempts;
        this.authApproval = authApproval;
        this.authReview = authReview;
        this.authLiveness = authLiveness;
        this.authLivenessDisableable = authLivenessDisableable;
        this.amlReview = amlReview;
        this.amlConfirm = amlConfirm;
        this.amlConfirmFloor = amlConfirmFloor;
        this.amlSanctionRequired = amlSanctionRequired;
        this.updatedAt = now;
    }
}
