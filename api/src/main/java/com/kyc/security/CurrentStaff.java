package com.kyc.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentStaff {

    private CurrentStaff() {}

    public static StaffPrincipal require() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof StaffPrincipal principal)) {
            throw new IllegalStateException("Staff session required");
        }
        return principal;
    }
}
