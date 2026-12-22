package com.kyc.dto.console;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.UUID;

public record MeResponse(
        String email,
        @JsonProperty("first_name") String firstName,
        @JsonProperty("last_name") String lastName,
        OrganizationMe organization,
        String role,
        List<String> permissions,
        String currency,
        @JsonProperty("balance_minor") long balanceMinor,
        @JsonProperty("sandbox_count") long sandboxCount,
        @JsonProperty("live_count") long liveCount,
        @JsonProperty("live_unlocked") boolean liveUnlocked,
        @JsonProperty("identity_amount_minor") long identityAmountMinor,
        @JsonProperty("aml_amount_minor") long amlAmountMinor,
        @JsonProperty("authentication_amount_minor") long authenticationAmountMinor,
        @JsonProperty("two_factor_enabled") boolean twoFactorEnabled) {

    public record OrganizationMe(UUID id, String name, String slug) {}
}
