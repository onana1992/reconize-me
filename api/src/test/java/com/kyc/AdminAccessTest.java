package com.kyc;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyc.entities.StaffSession;
import com.kyc.entities.StaffUser;
import com.kyc.entities.StripeCustomer;
import com.kyc.ports.MailPort;
import com.kyc.repositories.AuditEventRepository;
import com.kyc.repositories.StaffAuditEventRepository;
import com.kyc.repositories.StaffSessionRepository;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.repositories.StripeCustomerRepository;
import com.kyc.repositories.UserRepository;
import com.kyc.security.StaffRole;
import com.kyc.security.StaffStatus;
import com.kyc.services.SessionService;
import com.kyc.services.StaffAuditPayload;
import com.kyc.services.StaffAuditService;
import com.kyc.services.StaffSessionService;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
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
class AdminAccessTest {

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
    private StaffAuditService audit;

    @Autowired
    private AuditEventRepository clientAudit;

    @Autowired
    private UserRepository users;

    @Autowired
    private StripeCustomerRepository stripeCustomers;

    @Autowired
    private EntityManager entityManager;

    @Test
    void consoleCookieDoesNotOpenAdmin() throws Exception {
        Cookie owner = AccountSupport.signupVerified(mockMvc, mailPort, "admin-client@example.com", "Admin Client");
        mockMvc.perform(get("/v1/admin/me").cookie(owner))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("unauthorized"))
                .andExpect(jsonPath("$.error.message").value("Invalid or missing session"));
    }

    @Test
    void bearerKeyDoesNotOpenAdmin() throws Exception {
        Cookie owner = AccountSupport.signupVerified(mockMvc, mailPort, "admin-live@example.com", "Admin Live");
        credit(owner, 5000);
        MvcResult created = mockMvc.perform(post("/v1/console/integrations")
                        .cookie(owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"product\":\"identity\",\"mode\":\"live\",\"name\":\"Admin Live Key\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String key = IdvSupport.JSON.readTree(created.getResponse().getContentAsString()).get("key").asText();

        mockMvc.perform(get("/v1/admin/me").header("Authorization", "Bearer " + key))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("unauthorized"))
                .andExpect(jsonPath("$.error.message").value("Invalid or missing session"));
    }

    @Test
    void staffCookieDoesNotOpenTheConsoleOrThePublicApi() throws Exception {
        Cookie staff = login("gate@example.com", "203.0.113.20");
        mockMvc.perform(get("/v1/console/me").cookie(staff))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.message").value("Invalid or missing session"));
        mockMvc.perform(post("/v1/verifications")
                        .cookie(staff)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("unauthorized"))
                .andExpect(jsonPath("$.error.message").value("Invalid or missing API key"));
    }

    @Test
    void loginThenMeReturnsTheRoleReadFromTheDatabase() throws Exception {
        StaffUser staff = insert("ada@recogniz.me", StaffStatus.ACTIVE);
        MvcResult login = mockMvc.perform(post("/v1/admin/login")
                        .header("X-Forwarded-For", "203.0.113.21")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Ada@Recogniz.me", PASSWORD)))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists(StaffSessionService.COOKIE_NAME))
                .andExpect(cookie().doesNotExist(SessionService.COOKIE_NAME))
                .andExpect(header().exists("Set-Cookie"))
                .andReturn();
        String setCookie = login.getResponse().getHeader("Set-Cookie");
        assertTrue(setCookie.contains("rm_admin_session="));
        assertTrue(setCookie.contains("Max-Age=28800"));
        assertTrue(setCookie.contains("HttpOnly"));
        assertTrue(setCookie.contains("SameSite=Lax"));
        Cookie cookie = login.getResponse().getCookie(StaffSessionService.COOKIE_NAME);
        StaffSession stored = staffSessions.findByStaffUserId(staff.getId()).get(0);
        assertEquals(64, stored.getTokenHash().length());
        assertNotEquals(cookie.getValue(), stored.getTokenHash());
        assertEquals(stored.getCreatedAt(), stored.getLastSeenAt());
        assertEquals(StaffSessionService.TTL, Duration.between(stored.getCreatedAt(), stored.getExpiresAt()));

        mockMvc.perform(get("/v1/admin/me").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ada@recogniz.me"))
                .andExpect(jsonPath("$.role").value("administrateur"));

        staff.setRole(StaffRole.SUPPORT);
        staffUsers.saveAndFlush(staff);
        mockMvc.perform(get("/v1/admin/me").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("support"));
        assertTrue(users.findByEmail("ada@recogniz.me").isEmpty());
    }

    @Test
    void unknownWrongAndDisabledLoginsLookTheSame() throws Exception {
        insert("known@example.com", StaffStatus.ACTIVE);
        insert("disabled@example.com", StaffStatus.DISABLED);
        MvcResult wrong = mockMvc.perform(post("/v1/admin/login")
                        .header("X-Forwarded-For", "203.0.113.22")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("known@example.com", "WrongPassword1!")))
                .andExpect(status().isUnauthorized())
                .andExpect(cookie().doesNotExist(StaffSessionService.COOKIE_NAME))
                .andReturn();
        MvcResult unknown = mockMvc.perform(post("/v1/admin/login")
                        .header("X-Forwarded-For", "203.0.113.23")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("missing@example.com", PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andReturn();
        MvcResult disabled = mockMvc.perform(post("/v1/admin/login")
                        .header("X-Forwarded-For", "203.0.113.24")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("disabled@example.com", PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andReturn();
        assertEquals("invalid_credentials", code(wrong));
        assertEquals(code(wrong), code(unknown));
        assertEquals(code(wrong), code(disabled));
        assertEquals(message(wrong), message(unknown));
        assertEquals(message(wrong), message(disabled));
        assertEquals("Invalid credentials", message(wrong));
        assertTrue(staffSessions.findByStaffUserId(staffUsers.findByEmail("known@example.com").orElseThrow().getId())
                .isEmpty());
    }

    @Test
    void anExpiredSessionIsDeleted() throws Exception {
        Cookie cookie = login("expired@example.com", "203.0.113.25");
        StaffUser staff = staffUsers.findByEmail("expired@example.com").orElseThrow();
        StaffSession session = staffSessions.findByStaffUserId(staff.getId()).get(0);
        Instant expiresAt = session.getExpiresAt();
        session.seenAt(Instant.now());
        session.expire(Instant.EPOCH);
        staffSessions.saveAndFlush(session);
        assertTrue(session.getLastSeenAt().isAfter(expiresAt.minus(StaffSessionService.TTL)));
        entityManager.clear();

        mockMvc.perform(get("/v1/admin/me").cookie(cookie)).andExpect(status().isUnauthorized());
        entityManager.flush();
        entityManager.clear();
        assertTrue(staffSessions.findByStaffUserId(staff.getId()).isEmpty());
    }

    @Test
    void activityInsideTheIdleWindowMovesLastSeenOnly() throws Exception {
        Cookie cookie = login("idle-fresh@example.com", "203.0.113.40");
        StaffUser staff = staffUsers.findByEmail("idle-fresh@example.com").orElseThrow();
        StaffSession session = staffSessions.findByStaffUserId(staff.getId()).get(0);
        Instant expiresAt = session.getExpiresAt();
        Instant idleMark = Instant.now().minus(Duration.ofMinutes(29));
        session.seenAt(idleMark);
        staffSessions.saveAndFlush(session);
        entityManager.clear();

        mockMvc.perform(get("/v1/admin/me").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("idle-fresh@example.com"))
                .andExpect(jsonPath("$.role").value("administrateur"));
        entityManager.flush();
        entityManager.clear();

        StaffSession updated = staffSessions.findByStaffUserId(staff.getId()).get(0);
        assertTrue(updated.getLastSeenAt().isAfter(idleMark));
        assertEquals(expiresAt.truncatedTo(ChronoUnit.MILLIS), updated.getExpiresAt().truncatedTo(ChronoUnit.MILLIS));
    }

    @Test
    void idleAtThirtyMinutesDeletesTheSession() throws Exception {
        Cookie cookie = login("idle-stale@example.com", "203.0.113.41");
        StaffUser staff = staffUsers.findByEmail("idle-stale@example.com").orElseThrow();
        StaffSession session = staffSessions.findByStaffUserId(staff.getId()).get(0);
        session.seenAt(Instant.now().minus(StaffSessionService.IDLE));
        staffSessions.saveAndFlush(session);
        entityManager.clear();

        mockMvc.perform(get("/v1/admin/me").cookie(cookie))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("unauthorized"))
                .andExpect(jsonPath("$.error.message").value("Invalid or missing session"));
        entityManager.flush();
        entityManager.clear();
        assertTrue(staffSessions.findByStaffUserId(staff.getId()).isEmpty());
    }

    @Test
    void logoutDropsTheSession() throws Exception {
        Cookie cookie = login("logout@example.com", "203.0.113.26");
        mockMvc.perform(post("/v1/admin/logout").cookie(cookie)).andExpect(status().isNoContent());
        mockMvc.perform(get("/v1/admin/me").cookie(cookie)).andExpect(status().isUnauthorized());
    }

    @Test
    void bothCookiesStayOnTheirOwnSide() throws Exception {
        Cookie owner = AccountSupport.signupVerified(mockMvc, mailPort, "owner-both@example.com", "Both");
        Cookie staff = login("staff-both@example.com", "203.0.113.27");
        mockMvc.perform(get("/v1/admin/me").cookie(owner, staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("staff-both@example.com"))
                .andExpect(jsonPath("$.role").value("administrateur"));
        mockMvc.perform(get("/v1/console/me").cookie(owner, staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("owner-both@example.com"));
    }

    @Test
    void theSameEmailIsADifferentAccount() throws Exception {
        AccountSupport.signupVerified(mockMvc, mailPort, "shared@example.com", "Shared");
        insert("shared@example.com", StaffStatus.ACTIVE);
        MvcResult staff = mockMvc.perform(post("/v1/admin/login")
                        .header("X-Forwarded-For", "203.0.113.28")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("shared@example.com", PASSWORD)))
                .andExpect(status().isNoContent())
                .andExpect(cookie().doesNotExist(SessionService.COOKIE_NAME))
                .andReturn();
        mockMvc.perform(post("/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("shared@example.com", PASSWORD)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v1/admin/me").cookie(staff.getResponse().getCookie(StaffSessionService.COOKIE_NAME)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("shared@example.com"));
    }

    @Test
    void anUnlistedAdminRouteWithoutASessionIsRejected() throws Exception {
        mockMvc.perform(post("/v1/admin/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("ada@recogniz.me", PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.message").value("Invalid or missing session"));
    }

    @Test
    void loginWritesAStaffLineWithoutAnOrganization() throws Exception {
        long clientBefore = clientAudit.count();
        Cookie cookie = login("journal@example.com", "203.0.113.60");
        entityManager.flush();
        entityManager.clear();

        assertEquals(clientBefore, clientAudit.count());
        var rows = staffAudit.findAll();
        assertEquals(1, rows.size());
        assertEquals("staff.login", rows.get(0).getAction());
        assertEquals("session", rows.get(0).getResourceType());
        assertNull(rows.get(0).getOrganizationId());
        assertNull(rows.get(0).getResourceId());
        assertEquals("{}", rows.get(0).getPayload());
        assertEquals("203.0.113.60", rows.get(0).getIpAddress());

        mockMvc.perform(get("/v1/admin/audit").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events[0].action").value("staff.login"))
                .andExpect(jsonPath("$.events[0].email").value("journal@example.com"))
                .andExpect(jsonPath("$.events[0].organization_id").value(nullValue()))
                .andExpect(jsonPath("$.events[0].payload").isEmpty())
                .andExpect(jsonPath("$.next_cursor").value(nullValue()));
    }

    @Test
    void aFailedLoginWritesNoStaffLine() throws Exception {
        insert("journal-fail@example.com", StaffStatus.ACTIVE);
        mockMvc.perform(post("/v1/admin/login")
                        .header("X-Forwarded-For", "203.0.113.61")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("journal-fail@example.com", "WrongPassword1!")))
                .andExpect(status().isUnauthorized());
        assertEquals(0, staffAudit.count());
    }

    @Test
    void logoutThenReadShowsBothLinesNewestFirst() throws Exception {
        Cookie cookie = login("journal-out@example.com", "203.0.113.62");
        mockMvc.perform(post("/v1/admin/logout").cookie(cookie)).andExpect(status().isNoContent());
        Cookie again = login("journal-reader@example.com", "203.0.113.63");
        mockMvc.perform(get("/v1/admin/audit").cookie(again))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events[0].action").value("staff.login"))
                .andExpect(jsonPath("$.events[0].email").value("journal-reader@example.com"))
                .andExpect(jsonPath("$.events[1].action").value("staff.logout"))
                .andExpect(jsonPath("$.events[1].email").value("journal-out@example.com"))
                .andExpect(jsonPath("$.events[2].action").value("staff.login"));
    }

    @Test
    void auditRequiresAStaffSessionAndAcceptsSupport() throws Exception {
        mockMvc.perform(get("/v1/admin/audit"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("unauthorized"))
                .andExpect(jsonPath("$.error.message").value("Invalid or missing session"));

        Cookie cookie = login("journal-support@example.com", "203.0.113.64");
        StaffUser staff = staffUsers.findByEmail("journal-support@example.com").orElseThrow();
        staff.setRole(StaffRole.SUPPORT);
        staffUsers.saveAndFlush(staff);

        mockMvc.perform(get("/v1/admin/audit").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events[0].action").value("staff.login"));
    }

    @Test
    void aDocumentNumberIsRefusedAndNothingIsStored() {
        StaffUser staff = insert("journal-secret@example.com", StaffStatus.ACTIVE);
        long before = staffAudit.count();
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> audit.record(
                        staff.getId(),
                        "staff.login",
                        "session",
                        null,
                        null,
                        null,
                        Map.of("document_number", "X")));
        assertEquals(StaffAuditPayload.REFUSED, ex.getMessage());
        assertEquals(before, staffAudit.count());
    }

    @Test
    void auditPagesNewestFirst() throws Exception {
        Cookie cookie = login("journal-page@example.com", "203.0.113.65");
        StaffUser staff = staffUsers.findByEmail("journal-page@example.com").orElseThrow();
        audit.record(staff.getId(), "staff.login", "session", null, null, null, Map.of("verification_id", "v1"));
        audit.record(staff.getId(), "staff.login", "session", null, null, null, Map.of("verification_id", "v2"));
        entityManager.flush();
        entityManager.clear();

        MvcResult first = mockMvc.perform(get("/v1/admin/audit").cookie(cookie).param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events.length()").value(2))
                .andReturn();
        var tree = IdvSupport.JSON.readTree(first.getResponse().getContentAsString());
        long newest = tree.get("events").get(0).get("id").asLong();
        long middle = tree.get("events").get(1).get("id").asLong();
        String cursor = tree.get("next_cursor").asText();
        assertTrue(newest > middle);
        assertEquals(String.valueOf(middle), cursor);

        MvcResult second = mockMvc.perform(get("/v1/admin/audit")
                        .cookie(cookie)
                        .param("limit", "2")
                        .param("cursor", cursor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events.length()").value(1))
                .andExpect(jsonPath("$.next_cursor").value(nullValue()))
                .andReturn();
        long oldest = IdvSupport.JSON.readTree(second.getResponse().getContentAsString())
                .get("events")
                .get(0)
                .get("id")
                .asLong();
        assertTrue(oldest < middle);
    }

    private Cookie login(String email, String ip) throws Exception {
        insert(email, StaffStatus.ACTIVE);
        MvcResult result = mockMvc.perform(post("/v1/admin/login")
                        .header("X-Forwarded-For", ip)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(email, PASSWORD)))
                .andExpect(status().isNoContent())
                .andReturn();
        return result.getResponse().getCookie(StaffSessionService.COOKIE_NAME);
    }

    private StaffUser insert(String email, StaffStatus status) {
        return staffUsers.saveAndFlush(new StaffUser(
                UUID.randomUUID(),
                email,
                passwordEncoder.encode(PASSWORD),
                StaffRole.ADMINISTRATEUR,
                status,
                Instant.now()));
    }

    private static String body(String email, String password) {
        return """
                {"email":"%s","password":"%s"}
                """
                .formatted(email, password);
    }

    private static String code(MvcResult result) throws Exception {
        return IdvSupport.JSON.readTree(result.getResponse().getContentAsString())
                .get("error")
                .get("code")
                .asText();
    }

    private static String message(MvcResult result) throws Exception {
        return IdvSupport.JSON.readTree(result.getResponse().getContentAsString())
                .get("error")
                .get("message")
                .asText();
    }

    private void credit(Cookie owner, long pack) throws Exception {
        UUID orgId = AccountSupport.organizationId(mockMvc, owner);
        MvcResult checkout = mockMvc.perform(post("/v1/console/billing/checkout")
                        .cookie(owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pack_minor\":" + pack + "}"))
                .andExpect(status().isCreated())
                .andReturn();
        String url = IdvSupport.JSON.readTree(checkout.getResponse().getContentAsString()).get("url").asText();
        String sessionId = url.substring(url.lastIndexOf('/') + 1);
        String customerId = stripeCustomers.findById(orgId).map(StripeCustomer::getStripeCustomerId).orElseThrow();
        String payload = StripeWebhookSupport.checkoutCompleted(
                "evt_" + sessionId, sessionId, customerId, orgId.toString(), UUID.randomUUID().toString(), pack);
        mockMvc.perform(post("/v1/webhooks/stripe")
                        .header("Stripe-Signature", StripeWebhookSupport.signedHeader(payload))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());
    }
}
