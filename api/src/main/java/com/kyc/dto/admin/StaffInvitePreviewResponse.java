package com.kyc.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record StaffInvitePreviewResponse(String email, String role, @JsonProperty("expires_at") Instant expiresAt) {}
