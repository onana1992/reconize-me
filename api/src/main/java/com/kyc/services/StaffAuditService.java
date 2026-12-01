package com.kyc.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.dto.admin.StaffAuditListResponse;
import com.kyc.entities.StaffAuditEvent;
import com.kyc.entities.StaffUser;
import com.kyc.repositories.StaffAuditEventRepository;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffAuditService {

    static final int DEFAULT_LIMIT = 50;
    static final int MAX_LIMIT = 100;

    private final StaffAuditEventRepository events;
    private final StaffUserRepository users;
    private final ObjectMapper objectMapper;

    public StaffAuditService(
            StaffAuditEventRepository events, StaffUserRepository users, ObjectMapper objectMapper) {
        this.events = events;
        this.users = users;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(
            UUID staffUserId,
            String action,
            String resourceType,
            String resourceId,
            UUID organizationId,
            String reason,
            Map<String, ?> payload) {
        Map<String, ?> body = payload == null ? Map.of() : payload;
        StaffAuditPayload.reject(body);
        String json;
        try {
            json = objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException(StaffAuditPayload.REFUSED, ex);
        }
        events.save(new StaffAuditEvent(
                staffUserId,
                action,
                resourceType,
                resourceId,
                organizationId,
                reason,
                json,
                Instant.now()));
        events.flush();
    }

    @Transactional(readOnly = true)
    public StaffAuditListResponse list(String cursor, Integer limit) {
        int size = limit == null ? DEFAULT_LIMIT : Math.min(MAX_LIMIT, Math.max(1, limit));
        Long before = parseCursor(cursor);
        var page = PageRequest.of(0, size + 1);
        List<StaffAuditEvent> rows = before == null
                ? events.findAllByOrderByIdDesc(page)
                : events.findByIdLessThanOrderByIdDesc(before, page);
        boolean more = rows.size() > size;
        List<StaffAuditEvent> pageRows = more ? rows.subList(0, size) : rows;
        String next = more && !pageRows.isEmpty() ? String.valueOf(pageRows.get(pageRows.size() - 1).getId()) : null;
        Map<UUID, String> emails = users
                .findAllById(pageRows.stream().map(StaffAuditEvent::getStaffUserId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(StaffUser::getId, StaffUser::getEmail));
        List<StaffAuditListResponse.Item> items = pageRows.stream()
                .map(event -> new StaffAuditListResponse.Item(
                        event.getId(),
                        event.getStaffUserId(),
                        emails.get(event.getStaffUserId()),
                        event.getAction(),
                        event.getResourceType(),
                        event.getResourceId(),
                        event.getOrganizationId(),
                        event.getReason(),
                        payloadNode(event.getPayload()),
                        event.getIpAddress(),
                        event.getCreatedAt()))
                .toList();
        return new StaffAuditListResponse(items, next);
    }

    private JsonNode payloadNode(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (JsonProcessingException ex) {
            return objectMapper.createObjectNode();
        }
    }

    private static Long parseCursor(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(cursor);
        } catch (NumberFormatException ex) {
            throw ApiException.validation("Invalid cursor", List.of(new ErrorDetail("cursor", "invalid")));
        }
    }
}
