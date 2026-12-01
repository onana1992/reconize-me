package com.kyc.entities;

import com.kyc.security.StaffRole;
import com.kyc.security.StaffRoleConverter;
import com.kyc.security.StaffStatus;
import com.kyc.security.StaffStatusConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "staff_users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StaffUser {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Convert(converter = StaffRoleConverter.class)
    @Column(nullable = false, length = 32)
    private StaffRole role;

    @Convert(converter = StaffStatusConverter.class)
    @Column(nullable = false, length = 16)
    private StaffStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public StaffUser(
            UUID id,
            String email,
            String passwordHash,
            StaffRole role,
            StaffStatus status,
            Instant createdAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.status = status;
        this.createdAt = createdAt;
    }

    public boolean isActive() {
        return status == StaffStatus.ACTIVE;
    }

    public void setRole(StaffRole role) {
        this.role = role;
    }

    public void disable() {
        this.status = StaffStatus.DISABLED;
    }
}
