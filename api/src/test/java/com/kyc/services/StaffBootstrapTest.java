package com.kyc.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kyc.entities.StaffUser;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.security.StaffRole;
import com.kyc.security.StaffStatus;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StaffBootstrapTest {

    private static final Instant NOW = Instant.parse("2026-11-29T12:00:00Z");
    private static final String HASH = "$2a$10$012345678901234567890u0123456789012345678901234567890";

    @Mock
    private StaffUserRepository users;

    @Test
    void emptyConfigurationLeavesAnEmptyTableAlone() {
        when(users.count()).thenReturn(0L);
        StaffBootstrap.ensure(users, "  ", null, NOW);
        verify(users, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void emailWithoutHashRefusesToStart() {
        when(users.count()).thenReturn(0L);
        IllegalStateException error = assertThrows(
                IllegalStateException.class, () -> StaffBootstrap.ensure(users, "ada@recogniz.me", "", NOW));
        assertEquals(
                "kyc.admin.bootstrap-password-hash is required when kyc.admin.bootstrap-email is set",
                error.getMessage());
    }

    @Test
    void hashWithoutEmailRefusesToStart() {
        when(users.count()).thenReturn(0L);
        IllegalStateException error =
                assertThrows(IllegalStateException.class, () -> StaffBootstrap.ensure(users, "", HASH, NOW));
        assertEquals(
                "kyc.admin.bootstrap-email is required when kyc.admin.bootstrap-password-hash is set",
                error.getMessage());
    }

    @Test
    void aNonBcryptHashRefusesToStart() {
        when(users.count()).thenReturn(0L);
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> StaffBootstrap.ensure(users, "ada@recogniz.me", "plain-secret", NOW));
        assertEquals("kyc.admin.bootstrap-password-hash must be a BCrypt hash", error.getMessage());
    }

    @Test
    void firstStartInsertsAnActiveAdministrator() {
        when(users.count()).thenReturn(0L);
        StaffBootstrap.ensure(users, "  Ada@Recogniz.me ", HASH, NOW);
        ArgumentCaptor<StaffUser> saved = ArgumentCaptor.forClass(StaffUser.class);
        verify(users).save(saved.capture());
        assertEquals("ada@recogniz.me", saved.getValue().getEmail());
        assertEquals(HASH, saved.getValue().getPasswordHash());
        assertEquals(StaffRole.ADMINISTRATEUR, saved.getValue().getRole());
        assertEquals(StaffStatus.ACTIVE, saved.getValue().getStatus());
    }

    @Test
    void aLaterStartDoesNotReplaceTheHash() {
        when(users.count()).thenReturn(1L);
        StaffBootstrap.ensure(users, "other@recogniz.me", "$2b$10$different", NOW);
        verify(users, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
