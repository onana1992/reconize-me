package com.kyc.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StaffAuditListResponse(List<Item> events, @JsonProperty("next_cursor") String nextCursor) {

    public record Item(
            long id,
            @JsonProperty("staff_user_id") UUID staffUserId,
            String email,
            String action,
            @JsonProperty("resource_type") String resourceType,
            @JsonProperty("resource_id") String resourceId,
            @JsonProperty("organization_id") UUID organizationId,
            String reason,
            JsonNode payload,
            @JsonProperty("ip_address") String ipAddress,
            @JsonProperty("created_at") Instant createdAt) {}
}
