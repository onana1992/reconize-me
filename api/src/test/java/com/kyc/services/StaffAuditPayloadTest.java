package com.kyc.services;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StaffAuditPayloadTest {

    @Test
    void aDocumentNumberIsRefused() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> StaffAuditPayload.reject(Map.of("document_number", "AB123456")));
        assertEquals(StaffAuditPayload.REFUSED, ex.getMessage());
    }

    @Test
    void nestedIdentitySecretAndImageContentAreRefused() {
        assertThrows(
                IllegalArgumentException.class,
                () -> StaffAuditPayload.reject(Map.of("subject", Map.of("first_name", "Ada"))));
        assertThrows(
                IllegalArgumentException.class,
                () -> StaffAuditPayload.reject(Map.of("fields", List.of(Map.of("birth_date", "1990-01-01")))));
        assertThrows(
                IllegalArgumentException.class, () -> StaffAuditPayload.reject(Map.of("secret", "live_key")));
        assertThrows(
                IllegalArgumentException.class,
                () -> StaffAuditPayload.reject(Map.of("note", "data:image/png;base64,aaaa")));
        assertThrows(IllegalArgumentException.class, () -> StaffAuditPayload.reject(Map.of("Name", "Ada")));
    }

    @Test
    void anIdentifierPayloadIsAccepted() {
        assertDoesNotThrow(() -> StaffAuditPayload.reject(Map.of()));
        assertDoesNotThrow(() -> StaffAuditPayload.reject(Map.of("verification_id", "ver_123")));
    }
}
