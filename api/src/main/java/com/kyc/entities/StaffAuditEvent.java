package com.kyc.entities;

import com.kyc.web.ClientIps;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "staff_audit_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StaffAuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "staff_user_id", nullable = false)
    private UUID staffUserId;

    @Column(nullable = false, length = 64)
    private String action;

    @Column(name = "resource_type", nullable = false, length = 32)
    private String resourceType;

    @Column(name = "resource_id", length = 64)
    private String resourceId;

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(length = 500)
    private String reason;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public StaffAuditEvent(
            UUID staffUserId,
            String action,
            String resourceType,
            String resourceId,
            UUID organizationId,
            String reason,
            String payload,
            Instant createdAt) {
        this.staffUserId = staffUserId;
        this.action = action;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.organizationId = organizationId;
        this.reason = reason;
        this.payload = payload;
        this.ipAddress = ClientIps.current();
        this.createdAt = createdAt;
    }
}
