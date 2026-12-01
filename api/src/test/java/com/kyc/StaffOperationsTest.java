package com.kyc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.kyc.entities.ApiKey;
import com.kyc.entities.StaffAuditEvent;
import com.kyc.entities.StaffUser;
import com.kyc.entities.WebhookDelivery;
import com.kyc.enums.OrganizationStatus;
import com.kyc.enums.WebhookDeliveryStatus;
import com.kyc.ports.MailPort;
import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.CreditAccountRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.repositories.StaffAuditEventRepository;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.repositories.WebhookDeliveryRepository;
import com.kyc.security.StaffRole;
import com.kyc.security.StaffStatus;
import com.kyc.services.StaffSessionService;
import com.kyc.services.WebhookDispatcher;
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
class StaffOperationsTest {

    private static final String PASSWORD = "StaffPassword12!x";
    private static final String LIVE_KEY = "ky_live_ad7ops01";
    private static final String REVOKE_KEY = "ky_live_ad8ops01";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private OrganizationRepository organizations;

    @Autowired
    private IntegrationRepository integrations;

    @Autowired
    private ApiKeyRepository apiKeys;

    @Autowired
    private CreditAccountRepository credits;

    @Autowired
    private StaffUserRepository staffUsers;

    @Autowired
    private StaffAuditEventRepository staffAudit;

    @Autowired
    private WebhookDeliveryRepository deliveries;

    @Autowired
    private WebhookDispatcher dispatcher;

    @Autowired
    private MailPort mailPort;

    @Test
    void suspensionBlocksTheClientAndReactivationDoesNotRestoreTheSession() throws Exception {
        UUID organizationId = IdvSupport.seedLive(
                organizations, integrations, apiKeys, credits, passwordEncoder, LIVE_KEY, "Suspend Co", "suspend-co");
        Cookie support = login("support-ad7@example.com", StaffRole.SUPPORT, "203.0.113.7");
        Cookie admin = login("admin-ad7@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.8");

        mockMvc.perform(post("/v1/admin/organizations/" + organizationId + "/suspend")
                        .cookie(support)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"motif support\"}"))
                .andExpect(status().isForbidden());
        assertEquals(OrganizationStatus.ACTIVE, organizations.findById(organizationId).orElseThrow().getStatus());

        JsonNode created = IdvSupport.create(mockMvc, LIVE_KEY, "{\"external_id\":\"ext-ad7\"}");
        String verificationId = created.get("id").asText();
        String token = IdvSupport.token(created);

        mockMvc.perform(get("/v1/admin/home").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.live_today.identity").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mockMvc.perform(post("/v1/admin/organizations/" + organizationId + "/suspend")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"  \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/v1/admin/organizations/" + organizationId + "/suspend")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"impayé\"}"))
                .andExpect(status().isNoContent());
        assertEquals(OrganizationStatus.SUSPENDED, organizations.findById(organizationId).orElseThrow().getStatus());

        mockMvc.perform(post("/v1/verifications")
                        .header("Authorization", "Bearer " + LIVE_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"external_id\":\"ext-ad7-blocked\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/v1/admin/verifications/" + verificationId).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").exists());

        mockMvc.perform(post("/v1/flow/" + token + "/consent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"accepted\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("organization_suspended"));
        mockMvc.perform(get("/v1/admin/verifications/" + verificationId).cookie(admin))
                .andExpect(jsonPath("$.status").value(org.hamcrest.Matchers.not("approved")));

        StaffAuditEvent suspended = staffAudit.findAll().stream()
                .filter(event -> "staff.suspended".equals(event.getAction()))
                .findFirst()
                .orElseThrow();
        assertEquals("impayé", suspended.getReason());
        assertFalse(suspended.getPayload().contains("document_number"));
        assertFalse(suspended.getPayload().contains("DOC-"));

        mockMvc.perform(post("/v1/admin/organizations/" + organizationId + "/reactivate")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"réglé\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/v1/verifications")
                        .header("Authorization", "Bearer " + LIVE_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"external_id\":\"ext-ad7-again\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void aSuspendedConsoleSessionStaysDeadAfterReactivation() throws Exception {
        Cookie client = AccountSupport.signupVerified(mockMvc, mailPort, "member-ad7@example.com", "Console Suspend");
        MvcResult me = mockMvc.perform(get("/v1/console/me").cookie(client))
                .andExpect(status().isOk())
                .andReturn();
        String organizationId = IdvSupport.JSON.readTree(me.getResponse().getContentAsString())
                .get("organization")
                .get("id")
                .asText();
        Cookie admin = login("admin-ad7-console@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.9");

        mockMvc.perform(post("/v1/admin/organizations/" + organizationId + "/suspend")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"gel\"}"))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/v1/console/me").cookie(client)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"member-ad7@example.com","password":"%s"}
                                """.formatted(AccountSupport.PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("organization_suspended"));

        mockMvc.perform(post("/v1/admin/organizations/" + organizationId + "/reactivate")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"reprise\"}"))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/v1/console/me").cookie(client)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"member-ad7@example.com","password":"%s"}
                                """.formatted(AccountSupport.PASSWORD)))
                .andExpect(status().isNoContent());
    }

    @Test
    void revocationDropsTheSecretAndSurvivesReactivation() throws Exception {
        UUID organizationId = IdvSupport.seedLive(
                organizations, integrations, apiKeys, credits, passwordEncoder, REVOKE_KEY, "Revoke Co", "revoke-co");
        ApiKey key = apiKeys.findByOrganizationIdOrderByCreatedAtDesc(organizationId).get(0);
        Cookie support = login("support-ad8@example.com", StaffRole.SUPPORT, "203.0.113.10");
        Cookie admin = login("admin-ad8@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.11");

        mockMvc.perform(post("/v1/verifications")
                        .header("Authorization", "Bearer " + REVOKE_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"external_id\":\"ext-ad8\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/v1/admin/api-keys/" + key.getId() + "/revoke")
                        .cookie(support)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"support\"}"))
                .andExpect(status().isForbidden());
        assertFalse(apiKeys.findById(key.getId()).orElseThrow().isRevoked());

        MvcResult revoked = mockMvc.perform(post("/v1/admin/api-keys/" + key.getId() + "/revoke")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"fuite\"}"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""))
                .andReturn();
        assertFalse(revoked.getResponse().getContentAsString().contains(REVOKE_KEY));
        assertTrue(apiKeys.findById(key.getId()).orElseThrow().isRevoked());

        StaffAuditEvent line = staffAudit.findAll().stream()
                .filter(event -> "staff.key_revoked".equals(event.getAction()))
                .findFirst()
                .orElseThrow();
        assertTrue(line.getPayload().contains(key.getKeyPrefix()));
        assertFalse(line.getPayload().contains(REVOKE_KEY));

        mockMvc.perform(post("/v1/verifications")
                        .header("Authorization", "Bearer " + REVOKE_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"external_id\":\"ext-ad8-dead\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/v1/admin/organizations/" + organizationId + "/reactivate")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"retour\"}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/v1/verifications")
                        .header("Authorization", "Bearer " + REVOKE_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"external_id\":\"ext-ad8-still\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyAFailedDeliveryOfAnActiveOrganizationCanBeRetried() throws Exception {
        UUID organizationId = IdvSupport.seedLive(
                organizations, integrations, apiKeys, credits, passwordEncoder, "ky_live_ad9ops01", "Hook Co", "hook-co");
        UUID integrationId = integrations.findAll().stream()
                .filter(row -> row.getOrganizationId().equals(organizationId))
                .findFirst()
                .orElseThrow()
                .getId();
        Instant now = Instant.parse("2026-11-29T12:00:00Z");
        String payload = "{\"event\":\"verification.completed\",\"marker\":\"ad9-body\"}";
        WebhookDelivery failed = delivery(organizationId, integrationId, payload, now);
        failed.markAttempt(5, 500, "http_5xx", now, now);
        deliveries.saveAndFlush(failed);
        WebhookDelivery delivered = delivery(organizationId, integrationId, payload, now);
        delivered.markDelivered(200, now);
        deliveries.saveAndFlush(delivered);

        Cookie support = login("support-ad9@example.com", StaffRole.SUPPORT, "203.0.113.12");
        Cookie admin = login("admin-ad9@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.13");

        mockMvc.perform(post("/v1/admin/webhooks/" + failed.getId() + "/retry")
                        .cookie(support)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\" \"}"))
                .andExpect(status().isBadRequest());
        assertEquals(WebhookDeliveryStatus.FAILED, deliveries.findById(failed.getId()).orElseThrow().getStatus());

        mockMvc.perform(post("/v1/admin/webhooks/" + delivered.getId() + "/retry")
                        .cookie(support)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"encore\"}"))
                .andExpect(status().isConflict());
        assertEquals(WebhookDeliveryStatus.DELIVERED, deliveries.findById(delivered.getId()).orElseThrow().getStatus());

        mockMvc.perform(post("/v1/admin/webhooks/" + failed.getId() + "/retry")
                        .cookie(support)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"relance\"}"))
                .andExpect(status().isNoContent());
        WebhookDelivery retried = deliveries.findById(failed.getId()).orElseThrow();
        assertEquals(WebhookDeliveryStatus.PENDING, retried.getStatus());
        assertEquals(payload, retried.getPayloadJson());

        StaffAuditEvent line = staffAudit.findAll().stream()
                .filter(event -> "staff.webhook_retried".equals(event.getAction()))
                .findFirst()
                .orElseThrow();
        assertTrue(line.getPayload().contains(failed.getId().toString()));
        assertFalse(line.getPayload().contains("ad9-body"));

        mockMvc.perform(post("/v1/admin/organizations/" + organizationId + "/suspend")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"pause\"}"))
                .andExpect(status().isNoContent());
        WebhookDelivery held = delivery(organizationId, integrationId, payload, now);
        held.markAttempt(5, 500, "http_5xx", now, now);
        deliveries.saveAndFlush(held);
        mockMvc.perform(post("/v1/admin/webhooks/" + held.getId() + "/retry")
                        .cookie(support)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"pendant la pause\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("organization_suspended"));
        assertEquals(WebhookDeliveryStatus.FAILED, deliveries.findById(held.getId()).orElseThrow().getStatus());

        WebhookDelivery pending = delivery(organizationId, integrationId, payload, now);
        deliveries.saveAndFlush(pending);
        dispatcher.deliverOne(pending, now);
        WebhookDelivery skipped = deliveries.findById(pending.getId()).orElseThrow();
        assertEquals(WebhookDeliveryStatus.PENDING, skipped.getStatus());
        assertEquals(0, skipped.getAttempt());
    }

    @Test
    void anAdjustmentShowsTheReasonToTheClientAndHomeHasNoIdentity() throws Exception {
        Cookie client = AccountSupport.signupVerified(mockMvc, mailPort, "owner-ad10@example.com", "Adjust Co");
        MvcResult me = mockMvc.perform(get("/v1/console/me").cookie(client))
                .andExpect(status().isOk())
                .andReturn();
        String organizationId = IdvSupport.JSON.readTree(me.getResponse().getContentAsString())
                .get("organization")
                .get("id")
                .asText();
        Cookie admin = login("adjust-admin@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.14");

        mockMvc.perform(post("/v1/admin/organizations/" + organizationId + "/adjustments")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"direction\":\"debit\",\"amount_minor\":100,\"reason\":\"trop\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("insufficient_balance"));
        mockMvc.perform(get("/v1/console/billing").cookie(client))
                .andExpect(jsonPath("$.balance_minor").value(0));

        mockMvc.perform(post("/v1/admin/organizations/" + organizationId + "/adjustments")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"direction\":\"credit\",\"amount_minor\":5000,\"reason\":\"geste commercial\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance_minor").value(5000));

        MvcResult billing = mockMvc.perform(get("/v1/console/billing").cookie(client))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ledger.entries[0].entry_type").value("adjustment"))
                .andExpect(jsonPath("$.ledger.entries[0].reason").value("geste commercial"))
                .andReturn();
        assertFalse(billing.getResponse().getContentAsString().contains("adjust-admin@example.com"));

        mockMvc.perform(post("/v1/admin/billing").cookie(admin)).andExpect(status().isMethodNotAllowed());

        String home = mockMvc.perform(get("/v1/admin/home").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organizations_active").isNumber())
                .andExpect(jsonPath("$.organizations_suspended").isNumber())
                .andExpect(jsonPath("$.live_today.identity").isNumber())
                .andExpect(jsonPath("$.live_today.authentication").isNumber())
                .andExpect(jsonPath("$.live_today.aml").isNumber())
                .andExpect(jsonPath("$.webhooks_failed").isNumber())
                .andExpect(jsonPath("$.balance_minor").isNumber())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertFalse(home.contains("first_name"));
        assertFalse(home.contains("last_name"));
        assertFalse(home.contains("birth_date"));
        assertFalse(home.contains("document_number"));
    }

    private WebhookDelivery delivery(UUID organizationId, UUID integrationId, String payload, Instant now) {
        return new WebhookDelivery(
                UUID.randomUUID(),
                organizationId,
                integrationId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "fp-" + UUID.randomUUID(),
                payload,
                "hash",
                now);
    }

    private Cookie login(String email, StaffRole role, String ip) throws Exception {
        staffUsers.saveAndFlush(new StaffUser(
                UUID.randomUUID(), email, passwordEncoder.encode(PASSWORD), role, StaffStatus.ACTIVE, Instant.now()));
        MvcResult result = mockMvc.perform(post("/v1/admin/login")
                        .header("X-Forwarded-For", ip)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isNoContent())
                .andReturn();
        return result.getResponse().getCookie(StaffSessionService.COOKIE_NAME);
    }
}
