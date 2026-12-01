package com.kyc.repositories;

import com.kyc.entities.StaffAuditEvent;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffAuditEventRepository extends JpaRepository<StaffAuditEvent, Long> {

    List<StaffAuditEvent> findAllByOrderByIdDesc(Pageable pageable);

    List<StaffAuditEvent> findByIdLessThanOrderByIdDesc(Long id, Pageable pageable);
}
