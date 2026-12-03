package com.kyc.repositories;

import com.kyc.entities.AuthenticityEntry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthenticityEntryRepository extends JpaRepository<AuthenticityEntry, UUID> {

    Optional<AuthenticityEntry> findByDocumentId(String documentId);

    List<AuthenticityEntry> findByStatus(String status);
}
