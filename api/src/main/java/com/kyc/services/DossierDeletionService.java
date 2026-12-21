package com.kyc.services;

import com.kyc.entities.AuditEvent;
import com.kyc.ports.HostedTokenStore;
import com.kyc.repositories.AuditEventRepository;
import com.kyc.repositories.AuthenticationRepository;
import com.kyc.repositories.ScreeningRepository;
import com.kyc.repositories.VerificationRepository;
import com.kyc.web.ApiException;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Suppression immédiate d'un dossier et des photos qui y sont jointes. */
@Service
public class DossierDeletionService {

    private final VerificationRepository verifications;
    private final AuthenticationRepository authentications;
    private final ScreeningRepository screenings;
    private final DossierRetentionJob retention;
    private final HostedTokenStore hostedTokens;
    private final AuditEventRepository auditEvents;

    public DossierDeletionService(
            VerificationRepository verifications,
            AuthenticationRepository authentications,
            ScreeningRepository screenings,
            DossierRetentionJob retention,
            HostedTokenStore hostedTokens,
            AuditEventRepository auditEvents) {
        this.verifications = verifications;
        this.authentications = authentications;
        this.screenings = screenings;
        this.retention = retention;
        this.hostedTokens = hostedTokens;
        this.auditEvents = auditEvents;
    }

    @Transactional
    public void deleteVerification(UUID organizationId, UUID actorId, UUID id) {
        verifications
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> ApiException.notFound("Verification not found"));
        hostedTokens.revokeByVerificationId(id);
        retention.deleteVerification(id);
        audit(organizationId, actorId, "verification.deleted", "verification", id);
    }

    @Transactional
    public void deleteAuthentication(UUID organizationId, UUID actorId, UUID id) {
        authentications
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> ApiException.notFound("Authentication not found"));
        hostedTokens.revokeByVerificationId(id);
        retention.deleteAuthentication(id);
        audit(organizationId, actorId, "authentication.deleted", "authentication", id);
    }

    @Transactional
    public void deleteScreening(UUID organizationId, UUID actorId, UUID id) {
        screenings
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> ApiException.notFound("Screening not found"));
        retention.deleteScreening(id);
        audit(organizationId, actorId, "screening.deleted", "screening", id);
    }

    private void audit(UUID organizationId, UUID actorId, String action, String resourceType, UUID id) {
        auditEvents.save(new AuditEvent(organizationId, "user", actorId, action, resourceType, id, "{}", Instant.now()));
    }
}
