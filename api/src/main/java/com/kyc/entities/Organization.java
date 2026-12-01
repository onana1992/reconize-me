package com.kyc.entities;

import com.kyc.enums.OrganizationStatus;
import com.kyc.enums.OrganizationStatusConverter;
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
@Table(name = "organizations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Organization {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(name = "enrollment_enabled", nullable = false)
    private boolean enrollmentEnabled;

    @Convert(converter = OrganizationStatusConverter.class)
    @Column(nullable = false, length = 16)
    private OrganizationStatus status;

    public Organization(UUID id, String name, String slug, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.createdAt = createdAt;
        this.enrollmentEnabled = false;
        this.status = OrganizationStatus.ACTIVE;
    }

    public void setEnrollmentEnabled(boolean enrollmentEnabled) {
        this.enrollmentEnabled = enrollmentEnabled;
    }

    public void suspend() {
        this.status = OrganizationStatus.SUSPENDED;
    }

    public void activate() {
        this.status = OrganizationStatus.ACTIVE;
    }
}
