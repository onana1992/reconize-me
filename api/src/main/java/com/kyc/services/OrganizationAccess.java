package com.kyc.services;

import com.kyc.enums.OrganizationStatus;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.web.ApiException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganizationAccess {

    private final OrganizationRepository organizations;

    public OrganizationAccess(OrganizationRepository organizations) {
        this.organizations = organizations;
    }

    @Transactional(readOnly = true)
    public void requireActive(UUID organizationId) {
        if (isSuspended(organizationId)) {
            throw ApiException.forbidden("organization_suspended", "Organization is suspended");
        }
    }

    @Transactional(readOnly = true)
    public boolean isSuspended(UUID organizationId) {
        if (organizationId == null) {
            return false;
        }
        return organizations
                .findById(organizationId)
                .map(organization -> organization.getStatus() == OrganizationStatus.SUSPENDED)
                .orElse(false);
    }
}
