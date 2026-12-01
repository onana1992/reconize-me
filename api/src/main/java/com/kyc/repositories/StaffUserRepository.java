package com.kyc.repositories;

import com.kyc.entities.StaffUser;
import com.kyc.security.StaffRole;
import com.kyc.security.StaffStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffUserRepository extends JpaRepository<StaffUser, UUID> {

    Optional<StaffUser> findByEmail(String email);

    long countByRoleAndStatus(StaffRole role, StaffStatus status);
}
