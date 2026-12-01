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
@Table(name = "staff_media_grants")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StaffMediaGrant {

    @Id
    @Column(length = 64)
    private String token;

    @Column(name = "staff_user_id", nullable = false)
    private UUID staffUserId;

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(name = "object_key", nullable = false, length = 512)
    private String objectKey;

    @Column(name = "content_type", nullable = false, length = 128)
    private String contentType;

    @Column(name = "resource_type", nullable = false, length = 32)
    private String resourceType;

    @Column(name = "resource_id", nullable = false, length = 64)
    private String resourceId;

    @Column(nullable = false, length = 32)
    private String kind;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public StaffMediaGrant(
            String token,
            UUID staffUserId,
            UUID organizationId,
            String objectKey,
            String contentType,
            String resourceType,
            String resourceId,
            String kind,
            Instant expiresAt,
            Instant createdAt) {
        this.token = token;
        this.staffUserId = staffUserId;
        this.organizationId = organizationId;
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.kind = kind;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
    }
}
