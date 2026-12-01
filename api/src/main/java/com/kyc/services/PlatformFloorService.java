package com.kyc.services;

import com.kyc.config.KycProperties;
import com.kyc.entities.PlatformFloor;
import com.kyc.repositories.PlatformFloorRepository;
import com.kyc.services.auth.AuthPolicy;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlatformFloorService {

    public static final String ROW_ID = "platform";

    private final PlatformFloorRepository floors;
    private final KycProperties properties;

    public PlatformFloorService(PlatformFloorRepository floors, KycProperties properties) {
        this.floors = floors;
        this.properties = properties;
    }

    public record Identity(
            double ocr,
            double liveness,
            double faceFail,
            double facePass,
            int ttl,
            int captureAttempts,
            int livenessAttempts) {}

    public record Authentication(
            BigDecimal approval, BigDecimal review, BigDecimal liveness, boolean livenessDisableable) {}

    public record Aml(BigDecimal review, BigDecimal confirm, BigDecimal confirmFloor, boolean sanctionRequired) {}

    public record Snapshot(Identity identity, Authentication authentication, Aml aml) {}

    @Transactional(readOnly = true)
    public Snapshot current() {
        return floors.findById(ROW_ID).map(this::fromRow).orElseGet(this::builtin);
    }

    @Transactional
    public Snapshot replace(Snapshot next) {
        Snapshot checked = validate(next);
        PlatformFloor row = floors.findById(ROW_ID).orElseGet(() -> new PlatformFloor(ROW_ID));
        Identity identity = checked.identity();
        Authentication authentication = checked.authentication();
        Aml aml = checked.aml();
        row.apply(
                identity.ocr(),
                identity.liveness(),
                identity.faceFail(),
                identity.facePass(),
                identity.ttl(),
                identity.captureAttempts(),
                identity.livenessAttempts(),
                authentication.approval(),
                authentication.review(),
                authentication.liveness(),
                authentication.livenessDisableable(),
                aml.review(),
                aml.confirm(),
                aml.confirmFloor(),
                aml.sanctionRequired(),
                Instant.now());
        floors.save(row);
        return checked;
    }

    private Snapshot fromRow(PlatformFloor row) {
        return new Snapshot(
                new Identity(
                        row.getOcrReviewAt(),
                        row.getLivenessPassAt(),
                        row.getFaceMatchFailAt(),
                        row.getFaceMatchPassAt(),
                        row.getLinkTtlSeconds(),
                        row.getMaxCaptureAttempts(),
                        row.getMaxLivenessAttempts()),
                new Authentication(
                        row.getAuthApproval(),
                        row.getAuthReview(),
                        row.getAuthLiveness(),
                        row.isAuthLivenessDisableable()),
                new Aml(row.getAmlReview(), row.getAmlConfirm(), row.getAmlConfirmFloor(), row.isAmlSanctionRequired()));
    }

    private Snapshot builtin() {
        return new Snapshot(
                new Identity(
                        IdvDecisionEngine.LOW_OCR_CONFIDENCE,
                        IdvDecisionEngine.LIVENESS_PASS,
                        IdvDecisionEngine.FACE_MATCH_FAIL,
                        IdvDecisionEngine.FACE_MATCH_PASS,
                        properties.hostedUrlTtlSeconds(),
                        IdvPolicyService.PLATFORM_ATTEMPTS,
                        IdvPolicyService.PLATFORM_ATTEMPTS),
                new Authentication(
                        AuthPolicy.FLOOR_APPROVAL,
                        AuthPolicy.FLOOR_REVIEW,
                        AuthPolicy.LIVENESS_PASS,
                        false),
                new Aml(new BigDecimal("0.700"), new BigDecimal("0.950"), new BigDecimal("0.900"), true));
    }

    private static Snapshot validate(Snapshot next) {
        if (next == null || next.identity() == null || next.authentication() == null || next.aml() == null) {
            throw ApiException.validation("Floors are required", List.of(new ErrorDetail("floors", "required")));
        }
        Identity identity = next.identity();
        double ocr = range(identity.ocr(), "ocr_review_at", IdvPolicyService.OCR_MIN, IdvPolicyService.OCR_MAX);
        double liveness = range(identity.liveness(), "liveness_pass_at", IdvPolicyService.LIVENESS_MIN, IdvPolicyService.LIVENESS_MAX);
        double faceFail = range(identity.faceFail(), "face_match_fail_at", IdvPolicyService.FACE_FAIL_MIN, IdvPolicyService.FACE_FAIL_MAX);
        double facePass = range(identity.facePass(), "face_match_pass_at", IdvPolicyService.FACE_PASS_MIN, IdvPolicyService.FACE_PASS_MAX);
        if (faceFail >= facePass) {
            throw ApiException.validation(
                    "Face match fail must stay under the pass threshold",
                    List.of(new ErrorDetail("face_match_fail_at", "invalid")));
        }
        int ttl = rangeInt(identity.ttl(), "link_ttl_seconds", IdvPolicyService.TTL_MIN, IdvPolicyService.TTL_MAX);
        int capture = rangeInt(identity.captureAttempts(), "max_capture_attempts", IdvPolicyService.ATTEMPTS_MIN, IdvPolicyService.ATTEMPTS_MAX);
        int livenessAttempts = rangeInt(
                identity.livenessAttempts(), "max_liveness_attempts", IdvPolicyService.ATTEMPTS_MIN, IdvPolicyService.ATTEMPTS_MAX);
        BigDecimal approval = scale(next.authentication().approval(), "approval_floor", AuthPolicy.FLOOR_APPROVAL, AuthPolicy.CEILING_APPROVAL);
        BigDecimal review = scale(next.authentication().review(), "review_floor", new BigDecimal("0.500"), approval);
        if (review.compareTo(approval) >= 0) {
            throw ApiException.validation(
                    "Review floor must stay under the approval floor", List.of(new ErrorDetail("review_floor", "invalid")));
        }
        BigDecimal authLiveness = scale(next.authentication().liveness(), "liveness_pass", AuthPolicy.LIVENESS_PASS, new BigDecimal("0.990"));
        BigDecimal amlReview = scale(next.aml().review(), "review_default", new BigDecimal("0.500"), new BigDecimal("0.850"));
        BigDecimal confirmFloor = scale(next.aml().confirmFloor(), "confirm_floor", new BigDecimal("0.900"), BigDecimal.ONE);
        BigDecimal confirm = scale(next.aml().confirm(), "confirm_default", confirmFloor, BigDecimal.ONE);
        if (confirm.compareTo(amlReview) <= 0) {
            throw ApiException.validation(
                    "Confirm threshold must stay above the review threshold",
                    List.of(new ErrorDetail("confirm_default", "invalid")));
        }
        return new Snapshot(
                new Identity(ocr, liveness, faceFail, facePass, ttl, capture, livenessAttempts),
                new Authentication(approval, review, authLiveness, next.authentication().livenessDisableable()),
                new Aml(amlReview, confirm, confirmFloor, next.aml().sanctionRequired()));
    }

    private static double range(double value, String field, double min, double max) {
        if (Double.isNaN(value) || value < min || value > max) {
            throw ApiException.validation("Value is outside the contract", List.of(new ErrorDetail(field, "invalid")));
        }
        return value;
    }

    private static int rangeInt(int value, String field, int min, int max) {
        if (value < min || value > max) {
            throw ApiException.validation("Value is outside the contract", List.of(new ErrorDetail(field, "invalid")));
        }
        return value;
    }

    private static BigDecimal scale(BigDecimal value, String field, BigDecimal min, BigDecimal max) {
        if (value == null) {
            throw ApiException.validation("Value is required", List.of(new ErrorDetail(field, "required")));
        }
        BigDecimal scaled = value.setScale(3, RoundingMode.HALF_UP);
        if (scaled.compareTo(min) < 0 || scaled.compareTo(max) > 0) {
            throw ApiException.validation("Value is outside the contract", List.of(new ErrorDetail(field, "invalid")));
        }
        return scaled;
    }
}
