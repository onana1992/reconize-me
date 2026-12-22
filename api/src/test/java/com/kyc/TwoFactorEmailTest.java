package com.kyc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.entities.AuditEvent;
import com.kyc.ports.MailPort;
import com.kyc.repositories.AuditEventRepository;
import com.kyc.services.SessionService;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TwoFactorEmailTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MailPort mailPort;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AuditEventRepository auditEvents;

    @Autowired
    private EntityManager entityManager;

    @Test
    void loginWithoutTwoFactorStillOpensSession() throws Exception {
        Cookie session = AccountSupport.signupVerified(mockMvc, mailPort, "plain-2fa@example.com", "Plain 2FA");
        mockMvc.perform(get("/v1/console/me").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.two_factor_enabled").value(false));
    }

    @Test
    void enableThenLoginRequiresEmailCode() throws Exception {
        String email = "enable-2fa@example.com";
        Cookie session = AccountSupport.signupVerified(mockMvc, mailPort, email, "Enable 2FA");
        String userId = userId(session);

        enable(session, userId);

        mockMvc.perform(get("/v1/console/me").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.two_factor_enabled").value(true));

        MvcResult challenge = mockMvc.perform(post("/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.two_factor_required").value(true))
                .andExpect(jsonPath("$.challenge_token").isString())
                .andExpect(cookie().doesNotExist(SessionService.COOKIE_NAME))
                .andReturn();

        mockMvc.perform(get("/v1/console/me")).andExpect(status().isUnauthorized());

        String token = JSON.readTree(challenge.getResponse().getContentAsString()).get("challenge_token").asText();
        String code = mailPort.lastCode(userId).orElseThrow();

        mockMvc.perform(post("/v1/account/login/2fa")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"challenge_token":"%s","code":"%s"}
                                """
                                .formatted(token, code)))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists(SessionService.COOKIE_NAME));

        mockMvc.perform(post("/v1/account/login/2fa")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"challenge_token":"%s","code":"%s"}
                                """
                                .formatted(token, code)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("invalid_or_expired_token"));

        assertAuditHasNoSecrets(UUID.fromString(userId), code, token);
    }

    @Test
    void wrongCodeDoesNotOpenSessionAndLocksAfterFiveFailures() throws Exception {
        String email = "lock-2fa@example.com";
        Cookie session = AccountSupport.signupVerified(mockMvc, mailPort, email, "Lock 2FA");
        String userId = userId(session);
        enable(session, userId);

        MvcResult challenge = passwordLogin(email);
        String token = JSON.readTree(challenge.getResponse().getContentAsString()).get("challenge_token").asText();
        String good = mailPort.lastCode(userId).orElseThrow();
        String bad = good.equals("000000") ? "000001" : "000000";

        for (int i = 0; i < 4; i++) {
            mockMvc.perform(post("/v1/account/login/2fa")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"challenge_token":"%s","code":"%s"}
                                    """
                                    .formatted(token, bad)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("invalid_two_factor_code"))
                    .andExpect(cookie().doesNotExist(SessionService.COOKIE_NAME));
        }
        mockMvc.perform(post("/v1/account/login/2fa")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"challenge_token":"%s","code":"%s"}
                                """
                                .formatted(token, bad)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("two_factor_locked"));
        mockMvc.perform(post("/v1/account/login/2fa")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"challenge_token":"%s","code":"%s"}
                                """
                                .formatted(token, good)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("invalid_or_expired_token"));
    }

    @Test
    void expiredCodeIsRejectedAndResendRotatesAfterWait() throws Exception {
        String email = "resend-2fa@example.com";
        Cookie session = AccountSupport.signupVerified(mockMvc, mailPort, email, "Resend 2FA");
        String userId = userId(session);
        enable(session, userId);

        MvcResult challenge = passwordLogin(email);
        String token = JSON.readTree(challenge.getResponse().getContentAsString()).get("challenge_token").asText();
        String first = mailPort.lastCode(userId).orElseThrow();

        mockMvc.perform(post("/v1/account/login/2fa/resend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"challenge_token":"%s"}
                                """
                                .formatted(token)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("rate_limited"));

        entityManager.flush();
        jdbc.update(
                "update two_factor_challenges set last_sent_at = ? where user_id = ?",
                Timestamp.from(Instant.now().minusSeconds(61)),
                userId);
        entityManager.clear();
        mockMvc.perform(post("/v1/account/login/2fa/resend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"challenge_token":"%s"}
                                """
                                .formatted(token)))
                .andExpect(status().isNoContent());
        String second = mailPort.lastCode(userId).orElseThrow();
        assertNotEquals(first, second);

        mockMvc.perform(post("/v1/account/login/2fa")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"challenge_token":"%s","code":"%s"}
                                """
                                .formatted(token, first)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("invalid_two_factor_code"));

        entityManager.flush();
        jdbc.update(
                "update two_factor_challenges set expires_at = ? where user_id = ? and consumed_at is null",
                Timestamp.from(Instant.now().minusSeconds(5)),
                userId);
        entityManager.clear();
        mockMvc.perform(post("/v1/account/login/2fa")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"challenge_token":"%s","code":"%s"}
                                """
                                .formatted(token, second)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("invalid_or_expired_token"));
    }

    @Test
    void wrongPasswordDoesNotSendCodeAndWrongEnablePasswordKeepsTwoFactorOff() throws Exception {
        String email = "guard-2fa@example.com";
        Cookie session = AccountSupport.signupVerified(mockMvc, mailPort, email, "Guard 2FA");
        String userId = userId(session);

        mockMvc.perform(post("/v1/console/account/2fa/enable/start")
                        .cookie(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"WrongPassword12!\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("invalid_credentials"));
        mockMvc.perform(get("/v1/console/me").cookie(session))
                .andExpect(jsonPath("$.two_factor_enabled").value(false));

        enable(session, userId);
        mailPort.lastCode(userId).orElseThrow();
        mockMvc.perform(post("/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"WrongPassword12!"}
                                """
                                .formatted(email)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("invalid_credentials"));
    }

    @Test
    void disableAndPasswordResetKeepExpectedLoginRules() throws Exception {
        String email = "reset-2fa@example.com";
        Cookie session = AccountSupport.signupVerified(mockMvc, mailPort, email, "Reset 2FA");
        String userId = userId(session);
        enable(session, userId);

        mockMvc.perform(post("/v1/console/account/2fa/enable/start")
                        .cookie(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"password":"%s"}
                                """
                                .formatted(AccountSupport.PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("two_factor_already_enabled"));

        mockMvc.perform(post("/v1/account/password/forgot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s"}
                                """
                                .formatted(email)))
                .andExpect(status().isNoContent());
        String reset = AccountSupport.tokenFromMail(mailPort, userId, "token=");
        mockMvc.perform(post("/v1/account/password/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","password":"Password12!y"}
                                """
                                .formatted(reset)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"Password12!y"}
                                """
                                .formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.two_factor_required").value(true))
                .andExpect(cookie().doesNotExist(SessionService.COOKIE_NAME));

        mockMvc.perform(post("/v1/console/account/2fa/disable/start")
                        .cookie(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"password":"Password12!y"}
                                """
                                .formatted()))
                .andExpect(status().isNoContent());
        String disableCode = mailPort.lastCode(userId).orElseThrow();
        mockMvc.perform(post("/v1/console/account/2fa/disable/confirm")
                        .cookie(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"%s"}
                                """
                                .formatted(disableCode)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/v1/console/me").cookie(session))
                .andExpect(jsonPath("$.two_factor_enabled").value(false));
        mockMvc.perform(post("/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"Password12!y"}
                                """
                                .formatted(email)))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists(SessionService.COOKIE_NAME));
    }

    @Test
    void otherOrganizationCannotToggleSomeoneElsesTwoFactor() throws Exception {
        Cookie ownerA = AccountSupport.signupVerified(mockMvc, mailPort, "owner-a-2fa@example.com", "Org A 2FA");
        Cookie ownerB = AccountSupport.signupVerified(mockMvc, mailPort, "owner-b-2fa@example.com", "Org B 2FA");
        enable(ownerA, userId(ownerA));

        mockMvc.perform(get("/v1/console/me").cookie(ownerB))
                .andExpect(jsonPath("$.two_factor_enabled").value(false));
        mockMvc.perform(post("/v1/console/account/2fa/disable/start")
                        .cookie(ownerB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"password":"%s"}
                                """
                                .formatted(AccountSupport.PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("two_factor_not_enabled"));
        mockMvc.perform(get("/v1/console/me").cookie(ownerA))
                .andExpect(jsonPath("$.two_factor_enabled").value(true));
    }

    private void enable(Cookie session, String userId) throws Exception {
        mockMvc.perform(post("/v1/console/account/2fa/enable/start")
                        .cookie(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"password":"%s"}
                                """
                                .formatted(AccountSupport.PASSWORD)))
                .andExpect(status().isNoContent());
        String code = mailPort.lastCode(userId).orElseThrow();
        mockMvc.perform(post("/v1/console/account/2fa/enable/confirm")
                        .cookie(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"%s"}
                                """
                                .formatted(code)))
                .andExpect(status().isNoContent());
    }

    private MvcResult passwordLogin(String email) throws Exception {
        return mockMvc.perform(post("/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(email)))
                .andExpect(status().isOk())
                .andReturn();
    }

    private String userId(Cookie session) throws Exception {
        MvcResult me = mockMvc.perform(get("/v1/console/me").cookie(session)).andExpect(status().isOk()).andReturn();
        JsonNode node = JSON.readTree(me.getResponse().getContentAsString());
        String email = node.get("email").asText();
        return jdbc.queryForObject("select id from users where email = ?", String.class, email);
    }

    private void assertAuditHasNoSecrets(UUID userId, String code, String token) {
        for (AuditEvent event : auditEvents.findByResourceIdOrderByIdAsc(userId)) {
            String payload = event.getPayload() == null ? "" : event.getPayload();
            assertFalse(payload.contains(code));
            assertFalse(payload.contains(token));
            assertFalse(payload.contains("@"));
            assertEquals("{}", payload);
        }
        assertTrue(auditEvents.findByResourceIdOrderByIdAsc(userId).stream()
                .anyMatch(event -> "user.two_factor_enabled".equals(event.getAction())));
    }

    private static String loginBody(String email) {
        return """
                {"email":"%s","password":"%s"}
                """
                .formatted(email, AccountSupport.PASSWORD);
    }
}
