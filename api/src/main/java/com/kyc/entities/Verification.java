package com.kyc.entities;

import com.kyc.enums.VerificationDecision;
import com.kyc.enums.VerificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "verifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Verification {

    private static final Set<VerificationStatus> CANCELABLE = EnumSet.of(
            VerificationStatus.CREATED,
            VerificationStatus.PENDING_CONSENT,
            VerificationStatus.PENDING_APPLICANT,
            VerificationStatus.DOCUMENT,
            VerificationStatus.RECAPTURE_REQUESTED,
            VerificationStatus.SELFIE);

    private static final Set<VerificationStatus> TERMINAL = EnumSet.of(
            VerificationStatus.REVIEW,
            VerificationStatus.APPROVED,
            VerificationStatus.DECLINED,
            VerificationStatus.EXPIRED,
            VerificationStatus.CANCELLED);

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "integration_id", nullable = false)
    private UUID integrationId;

    @Column(name = "external_id")
    private String externalId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private VerificationStatus status;

    @Column(name = "applicant_first_name")
    private String applicantFirstName;

    @Column(name = "applicant_last_name")
    private String applicantLastName;

    @Column(name = "applicant_email")
    private String applicantEmail;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(columnDefinition = "text")
    private String metadata;

    @Column(name = "hosted_token_hash", nullable = false, length = 64)
    private String hostedTokenHash;

    @Column(name = "hosted_expires_at", nullable = false)
    private Instant hostedExpiresAt;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private VerificationDecision decision;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "decision_reasons", columnDefinition = "text")
    private String decisionReasons;

    @Column(name = "rules_version")
    private String rulesVersion;

    @Column(name = "policy_id")
    private UUID policyId;

    @Column(name = "policy_version")
    private Integer policyVersion;

    @Column(name = "sandbox_scenario")
    private String sandboxScenario;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "extracted_identity", columnDefinition = "text")
    private String extractedIdentity;

    @Column(name = "aml_screening_id")
    private UUID amlScreeningId;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "screening_report", columnDefinition = "text")
    private String screeningReport;

    @Column(name = "document_back_required", nullable = false)
    private boolean documentBackRequired;

    @Column(name = "authenticity_verdict", length = 32)
    private String authenticityVerdict;

    @Column(name = "authenticity_document_id", length = 128)
    private String authenticityDocumentId;

    @Column(name = "authenticity_version", length = 32)
    private String authenticityVersion;

    @Column(name = "authenticity_score")
    private Double authenticityScore;

    @Column(name = "authenticity_zone_count")
    private Integer authenticityZoneCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Verification(
            UUID id,
            UUID organizationId,
            UUID integrationId,
            String externalId,
            String applicantFirstName,
            String applicantLastName,
            String applicantEmail,
            String metadata,
            String hostedTokenHash,
            Instant hostedExpiresAt,
            String sandboxScenario,
            Instant now) {
        this.id = id;
        this.organizationId = organizationId;
        this.integrationId = integrationId;
        this.externalId = externalId;
        this.status = VerificationStatus.CREATED;
        this.applicantFirstName = applicantFirstName;
        this.applicantLastName = applicantLastName;
        this.applicantEmail = applicantEmail;
        this.metadata = metadata;
        this.hostedTokenHash = hostedTokenHash;
        this.hostedExpiresAt = hostedExpiresAt;
        this.sandboxScenario = sandboxScenario;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public boolean cancelable() {
        return CANCELABLE.contains(status);
    }

    public boolean terminal() {
        return TERMINAL.contains(status);
    }

    public boolean expired(Instant now) {
        return now.isAfter(hostedExpiresAt) || status == VerificationStatus.EXPIRED;
    }

    public void markOpened(Instant now) {
        if (status == VerificationStatus.CREATED) {
            this.status = VerificationStatus.PENDING_CONSENT;
            this.updatedAt = now;
        }
    }

    public void markConsentAccepted(Instant now) {
        this.status = VerificationStatus.PENDING_APPLICANT;
        this.updatedAt = now;
    }

    public void markConsentDeclined(Instant now) {
        this.status = VerificationStatus.DECLINED;
        this.decision = VerificationDecision.DECLINED;
        this.decisionReasons = "[\"consent_declined\"]";
        this.updatedAt = now;
    }

    public void markDocument(Instant now) {
        this.status = VerificationStatus.DOCUMENT;
        this.updatedAt = now;
    }

    public void markRecapture(Instant now) {
        this.status = VerificationStatus.RECAPTURE_REQUESTED;
        this.updatedAt = now;
    }

    public void requireDocumentBack(Instant now) {
        this.documentBackRequired = true;
        this.updatedAt = now;
    }

    public void markSelfie(Instant now) {
        this.status = VerificationStatus.SELFIE;
        this.updatedAt = now;
    }

    public void markProcessing(Instant now) {
        this.status = VerificationStatus.PROCESSING;
        this.updatedAt = now;
    }

    public void decide(
            VerificationDecision decision, String reasonsJson, String rulesVersion, String extractedIdentity, Instant now) {
        this.decision = decision;
        this.decisionReasons = reasonsJson;
        this.rulesVersion = rulesVersion;
        this.extractedIdentity = extractedIdentity;
        this.status = VerificationStatus.valueOf(decision.name());
        this.updatedAt = now;
    }

    public void reviseDecision(VerificationDecision decision, String reasonsJson, Instant now) {
        this.decision = decision;
        this.decisionReasons = reasonsJson;
        this.status = VerificationStatus.valueOf(decision.name());
        this.updatedAt = now;
    }

    public void rememberScreening(String reportJson) {
        this.screeningReport = reportJson;
    }

    public void applyScreening(VerificationDecision decision, String reasonsJson, Instant now) {
        if (decision != null) {
            this.decision = decision;
            this.status = VerificationStatus.valueOf(decision.name());
        }
        if (reasonsJson != null) {
            this.decisionReasons = reasonsJson;
        }
        this.updatedAt = now;
    }

    public void linkAml(UUID screeningId, VerificationDecision decision, String reasonsJson, Instant now) {
        if (screeningId != null) {
            this.amlScreeningId = screeningId;
        }
        if (decision != null) {
            this.decision = decision;
            this.status = VerificationStatus.valueOf(decision.name());
        }
        if (reasonsJson != null) {
            this.decisionReasons = reasonsJson;
        }
        this.updatedAt = now;
    }

    /** Fige le résultat de template-1. La version n'est écrite que pour un conforme. Le score est la moyenne des zones. */
    public void recordAuthenticity(String verdict, String documentId, Double score, int zones) {
        if (score != null && zones > 0) {
            int previous = authenticityZoneCount == null ? 0 : authenticityZoneCount;
            double previousSum = authenticityScore == null || previous == 0 ? 0 : authenticityScore * previous;
            int total = previous + zones;
            authenticityZoneCount = total;
            authenticityScore = (previousSum + score * zones) / total;
        }
        this.authenticityVerdict = verdict;
        this.authenticityDocumentId = documentId;
        this.authenticityVersion = "conforme".equals(verdict) ? "template-1" : null;
    }

    public boolean authenticityBlocksApproval() {
        return "suspect".equals(authenticityVerdict)
                || "unsupported".equals(authenticityVerdict)
                || "a_verifier".equals(authenticityVerdict);
    }

    public void applyReview(VerificationDecision decision, Instant now) {
        this.decision = decision;
        this.status = VerificationStatus.valueOf(decision.name());
        this.updatedAt = now;
    }

    public void cancel(Instant now) {
        this.status = VerificationStatus.CANCELLED;
        this.updatedAt = now;
    }

    public void expire(Instant now) {
        this.status = VerificationStatus.EXPIRED;
        this.updatedAt = now;
    }

    public void attachPolicy(UUID policyId, int policyVersion) {
        this.policyId = policyId;
        this.policyVersion = policyVersion;
    }

    public void exhaustCaptureAttempts(Instant now, boolean review, String reasonsJson) {
        this.decision = review ? VerificationDecision.REVIEW : VerificationDecision.DECLINED;
        this.status = VerificationStatus.valueOf(this.decision.name());
        this.decisionReasons = reasonsJson;
        this.updatedAt = now;
    }
}
