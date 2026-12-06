package com.kyc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.kyc.entities.VerificationDeviceCheck;
import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.repositories.VerificationDeviceCheckRepository;
import com.kyc.repositories.VerificationMediaRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DeviceRiskFlowTest {

    private static final String KEY = "ky_test_devrisk1";
    private static final String IP = "203.0.113.50";
    private static final String WEBDRIVER = IdvSupport.ORDINARY_DEVICE.replace("\"webdriver\":false", "\"webdriver\":true");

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
    private VerificationDeviceCheckRepository checks;

    @Autowired
    private VerificationMediaRepository media;

    @Test
    void ordinarySheetOpensThePhotoAndLeavesNetworkUnavailable() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Device Co", "device-co");
        String token = open();
        mockMvc.perform(post("/v1/flow/" + token + "/device")
                        .header("X-Forwarded-For", IP)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(IdvSupport.ORDINARY_DEVICE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("capture_document"))
                .andExpect(jsonPath("$.reason").value(nullValue()));
        JsonNode detail = verification(token);
        assertEquals("pass", signal(detail, "device_fingerprint"));
        assertEquals("unavailable", signal(detail, "ip_vpn"));
        assertEquals("unavailable", signal(detail, "ip_tor"));
        VerificationDeviceCheck row = checks.findById(UUID.fromString(detail.path("id").asText())).orElseThrow();
        assertEquals(64, row.getFingerprintHash().length());
        assertNotEquals(IP, row.getIpHash());
        assertFalse(detail.toString().contains(IP));
    }

    @Test
    void webdriverDeclinesBeforeAnyPhoto() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Device Co", "device-co");
        String token = open();
        mockMvc.perform(post("/v1/flow/" + token + "/device")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(WEBDRIVER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("declined"))
                .andExpect(jsonPath("$.next").value("done"))
                .andExpect(jsonPath("$.reason").value("device_risk"));
        JsonNode detail = verification(token);
        assertEquals("declined", detail.path("decision").asText());
        assertEquals("device-1", detail.path("rules_version").asText());
        assertEquals("device_risk", detail.path("decision_reasons").get(0).asText());
        assertEquals("device_automation", detail.path("decision_reasons").get(1).asText());
        assertEquals("fail", signal(detail, "device_automation"));
        assertEquals(0, media.findByVerificationIdOrderByCreatedAtAsc(UUID.fromString(detail.path("id").asText())).size());
        mockMvc.perform(post("/v1/flow/" + token + "/document/uploads"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("invalid_status"));
    }

    @Test
    void uploadWithoutDeviceCheckIsConflict() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Device Co", "device-co");
        String token = open();
        mockMvc.perform(post("/v1/flow/" + token + "/document/uploads"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.message").value("Device check is required"));
    }

    @Test
    void fourthSameFingerprintStaysOpenThenReviews() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Device Co", "device-co");
        for (int i = 0; i < 3; i++) {
            IdvSupport.declareDevice(mockMvc, open());
        }
        String token = open();
        IdvSupport.declareDevice(mockMvc, token);
        mockMvc.perform(post("/v1/flow/" + token + "/document/uploads")).andExpect(status().isOk());
        JsonNode front = IdvSupport.captureDocument(mockMvc, token, IdvSupport.goodJpeg());
        assertEquals("capture_selfie", front.path("next").asText());
        JsonNode done = IdvSupport.captureSelfie(mockMvc, token, IdvSupport.goodJpeg());
        assertEquals("review", done.path("status").asText());
        JsonNode detail = verification(token);
        assertEquals("review", detail.path("decision").asText());
        assertEquals("velocity_device", detail.path("decision_reasons").get(0).asText());
    }

    @Test
    void identicalPhonesKeepSeparateSessionCounters() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Device Co", "device-co");
        String phoneA = "11111111-1111-4111-8111-111111111111";
        String phoneB = "22222222-2222-4222-8222-222222222222";
        Started first = null;
        for (int i = 0; i < 3; i++) {
            first = start("person-a-" + i);
            IdvSupport.declareDevice(mockMvc, first.token(), deviceWith(phoneA));
        }
        Started other = start("person-b");
        IdvSupport.declareDevice(mockMvc, other.token(), deviceWith(phoneB));
        JsonNode right = verificationById(other.id());
        assertEquals("pass", signal(right, "velocity_device"));
        assertEquals("pass", signal(right, "velocity_account"));
        assertFalse(right.toString().contains(phoneB));
        VerificationDeviceCheck leftRow = checks.findById(UUID.fromString(first.id())).orElseThrow();
        VerificationDeviceCheck rightRow = checks.findById(UUID.fromString(other.id())).orElseThrow();
        assertEquals(leftRow.getFingerprintHash(), rightRow.getFingerprintHash());
        assertNotEquals(leftRow.getInstallationHash(), rightRow.getInstallationHash());
        assertEquals(64, rightRow.getInstallationHash().length());
    }

    @Test
    void fourthSessionOnTheSameInstallationReviewsDifferentPeople() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Device Co", "device-co");
        String installation = "33333333-3333-4333-8333-333333333333";
        Started last = null;
        for (int i = 1; i <= 4; i++) {
            last = start("person-" + i);
            IdvSupport.declareDevice(mockMvc, last.token(), deviceWith(installation));
        }
        JsonNode detail = verificationById(last.id());
        assertEquals("fail", signal(detail, "velocity_device"));
        assertEquals("pass", signal(detail, "velocity_account"));
        mockMvc.perform(post("/v1/flow/" + last.token() + "/document/uploads")).andExpect(status().isOk());
    }

    @Test
    void virtualCameraDeclinesAndEmptyLabelsStayOpen() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Device Co", "device-co");
        String blocked = open();
        IdvSupport.declareDevice(mockMvc, blocked);
        mockMvc.perform(post("/v1/flow/" + blocked + "/device/camera")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"labels\":[\"Caméra arrière\",\"OBS Virtual Camera\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reason").value("device_risk"));
        assertEquals("fail", signal(verification(blocked), "virtual_camera"));

        String open = open();
        IdvSupport.declareDevice(mockMvc, open);
        mockMvc.perform(post("/v1/flow/" + open + "/device/camera")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"labels\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next").value("capture_document"));
        assertEquals("unavailable", signal(verification(open), "virtual_camera"));
        mockMvc.perform(post("/v1/flow/" + open + "/document/uploads")).andExpect(status().isOk());
    }

    private static String deviceWith(String installationId) {
        return IdvSupport.ORDINARY_DEVICE.replace(
                "\"headless\":false", "\"headless\":false,\"installation_id\":\"" + installationId + "\"");
    }

    private Started start(String externalId) throws Exception {
        JsonNode created = IdvSupport.create(mockMvc, KEY, "{\"external_id\":\"" + externalId + "\"}");
        String token = IdvSupport.token(created);
        IdvSupport.flow(mockMvc, token);
        mockMvc.perform(post("/v1/flow/" + token + "/consent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"accepted\"}"))
                .andExpect(status().isCreated());
        return new Started(created.path("id").asText(), token);
    }

    private JsonNode verificationById(String id) throws Exception {
        var result = mockMvc.perform(get("/v1/verifications/" + id).header("Authorization", "Bearer " + KEY))
                .andExpect(status().isOk())
                .andReturn();
        return IdvSupport.JSON.readTree(result.getResponse().getContentAsString());
    }

    private record Started(String id, String token) {}

    private String open() throws Exception {
        var created = IdvSupport.create(mockMvc, KEY, "{}");
        String token = IdvSupport.token(created);
        IdvSupport.flow(mockMvc, token);
        mockMvc.perform(post("/v1/flow/" + token + "/consent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"accepted\"}"))
                .andExpect(status().isCreated());
        openedId = created.path("id").asText();
        return token;
    }

    private String openedId;

    private JsonNode verification(String token) throws Exception {
        String id = openedId;
        if (id == null) {
            id = IdvSupport.flow(mockMvc, token).path("verification_id").asText();
        }
        var result = mockMvc.perform(get("/v1/verifications/" + id)
                        .header("Authorization", "Bearer " + KEY))
                .andExpect(status().isOk())
                .andReturn();
        return IdvSupport.JSON.readTree(result.getResponse().getContentAsString());
    }

    private static String signal(JsonNode detail, String code) {
        for (JsonNode signal : detail.path("signals")) {
            if (code.equals(signal.path("code").asText())) {
                return signal.path("outcome").asText();
            }
        }
        return "";
    }
}
