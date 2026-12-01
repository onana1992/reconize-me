package com.kyc;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyc.entities.StaffAuditEvent;
import com.kyc.entities.StaffUser;
import com.kyc.ports.MailPort;
import com.kyc.repositories.AuditEventRepository;
import com.kyc.repositories.MembershipInviteRepository;
import com.kyc.repositories.StaffAuditEventRepository;
import com.kyc.repositories.StaffSessionRepository;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.repositories.UserRepository;
import com.kyc.security.StaffRole;
import com.kyc.security.StaffStatus;
import com.kyc.services.StaffSessionService;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StaffTeamTest {

    private static final String PASSWORD = "StaffPassword12!x";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MailPort mailPort;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private StaffUserRepository staffUsers;

    @Autowired
    private StaffSessionRepository staffSessions;

    @Autowired
    private StaffAuditEventRepository staffAudit;

    @Autowired
    private AuditEventRepository clientAudit;

    @Autowired
    private UserRepository users;

    @Autowired
    private MembershipInviteRepository membershipInvites;

    @Autowired
    private EntityManager entityManager;

    @Test
    void anInvitedSupportCanReadTheTeamButCannotInvite() throws Exception {
        Cookie admin = login("lead@example.com", "203.0.113.70");
        long clientBefore = clientAudit.count();
        long usersBefore = users.count();
        long membershipInvitesBefore = membershipInvites.count();

        mockMvc.perform(post("/v1/admin/staff")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invite("bea@example.com", "support")))
                .andExpect(status().isNoContent());
        String token = AccountSupport.tokenFromTemplate(mailPort, "staff_invite", "token=");

        MvcResult accepted = mockMvc.perform(post("/v1/admin/invites/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accept(token, PASSWORD)))
                .andExpect(status().isNoContent())
                .andReturn();
        Cookie support = accepted.getResponse().getCookie(StaffSessionService.COOKIE_NAME);
        mockMvc.perform(get("/v1/admin/me").cookie(support))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("bea@example.com"))
                .andExpect(jsonPath("$.role").value("support"));
        mockMvc.perform(post("/v1/admin/staff")
                        .cookie(support)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invite("other@example.com", "support")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("forbidden"))
                .andExpect(jsonPath("$.error.message").value("Administrator role required"));
        mockMvc.perform(get("/v1/admin/staff").cookie(support))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[?(@.email == 'bea@example.com')].role").value(hasItem("support")));

        assertEquals(usersBefore, users.count());
        assertEquals(membershipInvitesBefore, membershipInvites.count());
        assertEquals(clientBefore, clientAudit.count());
        assertTrue(staffAudit.findAll().stream().anyMatch(event -> "staff.invited".equals(event.getAction())));
        assertTrue(staffAudit.findAll().stream().allMatch(event -> payloadHidesTheLink(event, token)));
    }

    @Test
    void aSecondInviteInvalidatesThePreviousLink() throws Exception {
        Cookie admin = login("lead-rotate@example.com", "203.0.113.75");
        mockMvc.perform(post("/v1/admin/staff")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invite("turn@example.com", "support")))
                .andExpect(status().isNoContent());
        String first = AccountSupport.tokenFromTemplate(mailPort, "staff_invite", "token=");
        mockMvc.perform(post("/v1/admin/staff")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invite("turn@example.com", "conformite")))
                .andExpect(status().isNoContent());
        String second = AccountSupport.tokenFromTemplate(mailPort, "staff_invite", "token=");
        mockMvc.perform(post("/v1/admin/invites/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accept(first, PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("invalid_or_expired_token"));
        MvcResult accepted = mockMvc.perform(post("/v1/admin/invites/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accept(second, PASSWORD)))
                .andExpect(status().isNoContent())
                .andReturn();
        mockMvc.perform(get("/v1/admin/me").cookie(accepted.getResponse().getCookie(StaffSessionService.COOKIE_NAME)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("conformite"));
    }

    @Test
    void removingTheInvitedSupportRejectsTheNextRequest() throws Exception {
        Cookie admin = login("lead-remove@example.com", "203.0.113.71");
        mockMvc.perform(post("/v1/admin/staff")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invite("gone@example.com", "support")))
                .andExpect(status().isNoContent());
        String token = AccountSupport.tokenFromTemplate(mailPort, "staff_invite", "token=");
        MvcResult accepted = mockMvc.perform(post("/v1/admin/invites/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accept(token, PASSWORD)))
                .andExpect(status().isNoContent())
                .andReturn();
        Cookie support = accepted.getResponse().getCookie(StaffSessionService.COOKIE_NAME);
        String supportId = staffUsers.findByEmail("gone@example.com").orElseThrow().getId().toString();

        mockMvc.perform(post("/v1/admin/staff/" + supportId + "/remove").cookie(admin))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/v1/admin/me").cookie(support)).andExpect(status().isUnauthorized());
        entityManager.flush();
        entityManager.clear();
        StaffUser removed = staffUsers.findByEmail("gone@example.com").orElseThrow();
        assertEquals(StaffStatus.DISABLED, removed.getStatus());
        assertTrue(staffSessions.findByStaffUserId(removed.getId()).isEmpty());
        assertTrue(staffAudit.findAll().stream().anyMatch(event -> "staff.removed".equals(event.getAction())));
        assertTrue(staffAudit.findAll().stream().allMatch(event -> payloadHidesTheLink(event, token)));
    }

    @Test
    void theOnlyAdministratorStays() throws Exception {
        Cookie admin = login("solo@example.com", "203.0.113.72");
        String id = staffUsers.findByEmail("solo@example.com").orElseThrow().getId().toString();

        mockMvc.perform(post("/v1/admin/staff/" + id + "/remove").cookie(admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("last_administrator"));
        mockMvc.perform(post("/v1/admin/staff/" + id + "/role")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"support\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("last_administrator"));

        mockMvc.perform(get("/v1/admin/me").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("administrateur"));
        entityManager.flush();
        entityManager.clear();
        StaffUser solo = staffUsers.findByEmail("solo@example.com").orElseThrow();
        assertEquals(StaffStatus.ACTIVE, solo.getStatus());
        assertEquals(StaffRole.ADMINISTRATEUR, solo.getRole());
        assertFalse(staffSessions.findByStaffUserId(solo.getId()).isEmpty());
    }

    @Test
    void changingARoleDropsTheSession() throws Exception {
        Cookie admin = login("first@example.com", "203.0.113.73");
        mockMvc.perform(post("/v1/admin/staff")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invite("second@example.com", "administrateur")))
                .andExpect(status().isNoContent());
        String token = AccountSupport.tokenFromTemplate(mailPort, "staff_invite", "token=");
        mockMvc.perform(post("/v1/admin/invites/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accept(token, PASSWORD)))
                .andExpect(status().isNoContent());
        String firstId = staffUsers.findByEmail("first@example.com").orElseThrow().getId().toString();

        mockMvc.perform(post("/v1/admin/staff/" + firstId + "/role")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"support\"}"))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/v1/admin/me").cookie(admin)).andExpect(status().isUnauthorized());

        MvcResult again = mockMvc.perform(post("/v1/admin/login")
                        .header("X-Forwarded-For", "203.0.113.74")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("first@example.com")))
                .andExpect(status().isNoContent())
                .andReturn();
        mockMvc.perform(get("/v1/admin/me").cookie(again.getResponse().getCookie(StaffSessionService.COOKIE_NAME)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("support"));
        assertTrue(staffAudit.findAll().stream().anyMatch(event -> "staff.role_changed".equals(event.getAction())));
    }

    @Test
    void aDeadInviteIsRejectedWithoutASession() throws Exception {
        mockMvc.perform(get("/v1/admin/invites").param("token", "missing"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("invalid_or_expired_token"));
        mockMvc.perform(post("/v1/admin/invites/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(accept("missing", PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("invalid_or_expired_token"));
        mockMvc.perform(post("/v1/admin/staff")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invite("nobody@example.com", "support")))
                .andExpect(status().isUnauthorized());
    }

    private boolean payloadHidesTheLink(StaffAuditEvent event, String token) {
        String payload = event.getPayload();
        return !payload.contains(token) && !payload.contains("http");
    }

    private Cookie login(String email, String ip) throws Exception {
        staffUsers.saveAndFlush(new StaffUser(
                UUID.randomUUID(), email, passwordEncoder.encode(PASSWORD), StaffRole.ADMINISTRATEUR, StaffStatus.ACTIVE, Instant.now()));
        MvcResult result = mockMvc.perform(post("/v1/admin/login")
                        .header("X-Forwarded-For", ip)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(email)))
                .andExpect(status().isNoContent())
                .andReturn();
        return result.getResponse().getCookie(StaffSessionService.COOKIE_NAME);
    }

    private static String loginBody(String email) {
        return """
                {"email":"%s","password":"%s"}
                """
                .formatted(email, PASSWORD);
    }

    private static String invite(String email, String role) {
        return """
                {"email":"%s","role":"%s"}
                """
                .formatted(email, role);
    }

    private static String accept(String token, String password) {
        return """
                {"token":"%s","password":"%s"}
                """
                .formatted(token, password);
    }
}
