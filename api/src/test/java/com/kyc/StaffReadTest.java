package com.kyc;

import static org.hamcrest.Matchers.closeTo;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.kyc.entities.StaffUser;
import com.kyc.ports.MailPort;
import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.security.StaffRole;
import com.kyc.security.StaffStatus;
import com.kyc.services.ApiKeyAuthenticator;
import com.kyc.services.StaffSessionService;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.Set;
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
class StaffReadTest {

    private static final String PASSWORD = "StaffPassword12!x";
    private static final String KEY = "ky_test_read01xxxx";
    private static final Set<String> FORBIDDEN = Set.of(
            "first_name",
            "last_name",
            "birth_date",
            "date_of_birth",
            "document_number",
            "id_number",
            "hosted_token_hash",
            "hosted_url",
            "extracted_identity",
            "face_id",
            "key_hash",
            "key_cipher",
            "secret",
            "media_url");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MailPort mailPort;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private OrganizationRepository organizations;

    @Autowired
    private IntegrationRepository integrations;

    @Autowired
    private ApiKeyRepository apiKeys;

    @Autowired
    private StaffUserRepository staffUsers;

    @Test
    void aVerificationFicheHasNoIdentityForSupportOrAdministrator() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Read Co", "read-co");
        MvcResult created = mockMvc.perform(post("/v1/verifications")
                        .header("Authorization", "Bearer " + KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"external_id":"ext-read","applicant":{"first_name":"ZzAda","last_name":"ZzLovelace","email":"ada-read@example.com"}}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String id = IdvSupport.JSON.readTree(created.getResponse().getContentAsString()).get("id").asText();
        Cookie admin = login("reader@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.80");

        String adminBody = mockMvc.perform(get("/v1/admin/verifications/" + id).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("created"))
                .andExpect(jsonPath("$.external_id").value("ext-read"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertClean(adminBody);

        StaffUser staff = staffUsers.findByEmail("reader@example.com").orElseThrow();
        staff.setRole(StaffRole.SUPPORT);
        staffUsers.saveAndFlush(staff);
        String supportBody = mockMvc.perform(get("/v1/admin/verifications/" + id).cookie(admin))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertClean(supportBody);
    }

    @Test
    void aKeyIsOnlyItsPrefixAndFloorsAreReadOnly() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Prefix Co", "prefix-co");
        Cookie admin = login("floors@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.81");
        String keys = mockMvc.perform(get("/v1/admin/integrations").cookie(admin))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertFalse(keys.contains(KEY));
        assertTrue(keys.contains(KEY.substring(0, ApiKeyAuthenticator.PREFIX_LENGTH)));
        assertClean(keys);

        mockMvc.perform(get("/v1/admin/references/floors").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identity.ocr_review_at.default").value(closeTo(0.70, 0.001)))
                .andExpect(jsonPath("$.identity.liveness_pass_at.default").value(closeTo(0.80, 0.001)))
                .andExpect(jsonPath("$.identity.face_match_pass_at.default").value(closeTo(0.90, 0.001)))
                .andExpect(jsonPath("$.authentication.liveness_disableable").value(false))
                .andExpect(jsonPath("$.aml.sanction_required").value(true));
        mockMvc.perform(get("/v1/admin/billing").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.packs").isArray());
        mockMvc.perform(post("/v1/admin/references/floors").cookie(admin)).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void anotherOrganizationsDossierIsReadableHereAndHiddenOnTheConsole() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Owner A", "owner-a");
        MvcResult created = mockMvc.perform(post("/v1/verifications")
                        .header("Authorization", "Bearer " + KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"external_id\":\"ext-a\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String id = IdvSupport.JSON.readTree(created.getResponse().getContentAsString()).get("id").asText();
        Cookie other = AccountSupport.signupVerified(mockMvc, mailPort, "other-org@example.com", "Other Org");
        Cookie staff = login("cross@example.com", StaffRole.CONFORMITE, "203.0.113.82");

        mockMvc.perform(get("/v1/admin/verifications/" + id).cookie(staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.organization_name").value("Owner A"));
        mockMvc.perform(get("/v1/console/verifications/" + id).cookie(other))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/v1/admin/organizations").cookie(staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organizations[?(@.slug == 'owner-a')].status").value(org.hamcrest.Matchers.hasItem("active")));
    }

    private void assertClean(String json) throws Exception {
        assertFalse(json.contains("ZzAda"));
        assertFalse(json.contains("ZzLovelace"));
        assertFalse(json.contains("http"));
        walk(IdvSupport.JSON.readTree(json));
    }

    private void walk(JsonNode node) {
        if (node.isObject()) {
            node.fieldNames().forEachRemaining(name -> {
                assertFalse(FORBIDDEN.contains(name), name);
                walk(node.get(name));
            });
        } else if (node.isArray()) {
            node.forEach(this::walk);
        }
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
