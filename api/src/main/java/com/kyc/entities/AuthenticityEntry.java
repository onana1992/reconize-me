package com.kyc.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "authenticity_entries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthenticityEntry {

    @Id
    private UUID id;

    @Column(name = "document_id", nullable = false, length = 96)
    private String documentId;

    @Column(nullable = false, length = 32)
    private String version;

    @Column(name = "checksum_present", nullable = false)
    private boolean checksumPresent;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public AuthenticityEntry(UUID id, String documentId, String version, Instant createdAt) {
        this.id = id;
        this.documentId = documentId;
        this.version = version;
        this.checksumPresent = false;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public void revise(String documentId, String version, Instant now) {
        this.documentId = documentId;
        this.version = version;
        this.updatedAt = now;
    }
}
