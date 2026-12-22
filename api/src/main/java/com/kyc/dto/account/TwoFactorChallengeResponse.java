package com.kyc.dto.account;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record TwoFactorChallengeResponse(
        @JsonProperty("two_factor_required") boolean twoFactorRequired,
        @JsonProperty("challenge_token") String challengeToken,
        @JsonProperty("expires_at") Instant expiresAt) {}
