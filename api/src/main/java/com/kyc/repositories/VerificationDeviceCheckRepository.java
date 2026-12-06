package com.kyc.repositories;

import com.kyc.entities.VerificationDeviceCheck;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationDeviceCheckRepository extends JpaRepository<VerificationDeviceCheck, UUID> {

    long countByOrganizationIdAndFingerprintHashAndCreatedAtGreaterThanEqual(
            UUID organizationId, String fingerprintHash, Instant createdAt);

    long countByOrganizationIdAndInstallationHashAndCreatedAtGreaterThanEqual(
            UUID organizationId, String installationHash, Instant createdAt);

    long countByOrganizationIdAndIpHashAndCreatedAtGreaterThanEqual(
            UUID organizationId, String ipHash, Instant createdAt);

    long countByOrganizationIdAndAccountHashAndCreatedAtGreaterThanEqual(
            UUID organizationId, String accountHash, Instant createdAt);
}
