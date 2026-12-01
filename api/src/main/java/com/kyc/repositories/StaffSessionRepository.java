package com.kyc.repositories;

import com.kyc.entities.StaffSession;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffSessionRepository extends JpaRepository<StaffSession, String> {

    List<StaffSession> findByStaffUserId(UUID staffUserId);

    void deleteByStaffUserId(UUID staffUserId);
}
