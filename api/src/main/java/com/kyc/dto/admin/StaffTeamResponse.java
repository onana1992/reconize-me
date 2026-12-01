package com.kyc.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StaffTeamResponse(List<Member> members, List<Invite> invites) {

    public record Member(
            UUID id,
            String email,
            String role,
            String status,
            @JsonProperty("last_seen_at") Instant lastSeenAt,
            @JsonProperty("created_at") Instant createdAt) {}

    public record Invite(UUID id, String email, String role, @JsonProperty("expires_at") Instant expiresAt) {}
}
