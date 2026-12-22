package com.kyc.dto.account;

import java.time.Instant;

public sealed interface LoginResult {

    record Session(String raw) implements LoginResult {}

    record Challenge(String challengeToken, Instant expiresAt) implements LoginResult {}
}
