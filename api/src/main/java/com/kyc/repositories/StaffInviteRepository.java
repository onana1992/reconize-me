package com.kyc.repositories;

import com.kyc.entities.StaffInvite;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffInviteRepository extends JpaRepository<StaffInvite, UUID> {

    Optional<StaffInvite> findByTokenHash(String tokenHash);

    Optional<StaffInvite> findByPendingKey(String pendingKey);

    List<StaffInvite> findByAcceptedAtIsNullOrderByCreatedAtAsc();
}
