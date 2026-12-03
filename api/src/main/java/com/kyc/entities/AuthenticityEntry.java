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

    @Column(name = "coco_json", columnDefinition = "text")
    private String cocoJson;

    @Column(length = 64)
    private String sha256;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static final String ACTIVE = "ACTIVE";
    public static final String DRAFT = "DRAFT";

    public AuthenticityEntry(UUID id, String documentId, String version, Instant createdAt) {
        this.id = id;
        this.documentId = documentId;
        this.version = version;
        this.checksumPresent = false;
        this.status = DRAFT;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public void revise(String documentId, String version, Instant now) {
        this.documentId = documentId;
        this.version = version;
        this.updatedAt = now;
    }

    public void publish(String version, String cocoJson, String sha256, String status, Instant now) {
        this.version = version;
        this.cocoJson = cocoJson;
        this.sha256 = sha256;
        this.status = status;
        this.checksumPresent = sha256 != null && !sha256.isBlank();
        this.updatedAt = now;
    }
}
