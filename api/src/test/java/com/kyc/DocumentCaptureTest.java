package com.kyc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyc.enums.MediaKind;
import com.kyc.enums.MediaStatus;
import com.kyc.ports.ObjectStoragePort;
import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.repositories.VerificationMediaRepository;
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
class DocumentCaptureTest {

    private static final String KEY = "ky_test_doc00001";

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
    private VerificationMediaRepository media;

    @Autowired
    private ObjectStoragePort objectStorage;

    @Test
    void uploadWithoutConsentIsConflict() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Doc Co", "doc-co");
        String token = IdvSupport.token(IdvSupport.create(mockMvc, KEY, "{}"));
        mockMvc.perform(post("/v1/flow/" + token + "/document/uploads"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("invalid_status"));
    }

    @Test
    void acceptedDocumentThenQualityFailThenCap() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Doc Co", "doc-co");
        String token = IdvSupport.token(IdvSupport.create(mockMvc, KEY, "{}"));
        var session = IdvSupport.flow(mockMvc, token);
        IdvSupport.acceptConsent(mockMvc, token);

        var ok = IdvSupport.captureDocument(mockMvc, token, IdvSupport.goodJpeg());
        org.junit.jupiter.api.Assertions.assertTrue(ok.path("accepted").asBoolean());
        org.junit.jupiter.api.Assertions.assertEquals("capture_selfie", ok.path("next").asText());
        java.util.UUID verificationId = java.util.UUID.fromString(session.path("verification_id").asText());
        var accepted = media.findByVerificationIdAndKindAndAttempt(verificationId, MediaKind.DOCUMENT, 1).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(MediaStatus.ACCEPTED, accepted.getStatus());
        org.junit.jupiter.api.Assertions.assertTrue(objectStorage.exists(accepted.getObjectKey()));
    }

    @Test
    void qualityRejectedThenThreeFailuresDecline() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Doc Co", "doc-co");
        String token = IdvSupport.token(IdvSupport.create(mockMvc, KEY, "{}"));
        var session = IdvSupport.flow(mockMvc, token);
        IdvSupport.acceptConsent(mockMvc, token);

        byte[] tiny = IdvSupport.tinyJpeg();
        var first = IdvSupport.captureDocument(mockMvc, token, tiny);
        org.junit.jupiter.api.Assertions.assertFalse(first.path("accepted").asBoolean());
        org.junit.jupiter.api.Assertions.assertEquals("recapture_requested", first.path("status").asText());
        org.junit.jupiter.api.Assertions.assertEquals("capture_document", first.path("next").asText());
        org.junit.jupiter.api.Assertions.assertEquals("TOO_SMALL", first.path("reason").asText());

        java.util.UUID verificationId = java.util.UUID.fromString(session.path("verification_id").asText());
        var rejected = media.findByVerificationIdAndKindAndAttempt(verificationId, MediaKind.DOCUMENT, 1).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(MediaStatus.REJECTED_QUALITY, rejected.getStatus());
        org.junit.jupiter.api.Assertions.assertFalse(objectStorage.exists(rejected.getObjectKey()));

        var second = IdvSupport.captureDocument(mockMvc, token, tiny);
        org.junit.jupiter.api.Assertions.assertFalse(second.path("accepted").asBoolean());

        var third = IdvSupport.captureDocument(mockMvc, token, tiny);
        org.junit.jupiter.api.Assertions.assertFalse(third.path("accepted").asBoolean());
        org.junit.jupiter.api.Assertions.assertEquals("declined", third.path("status").asText());
        org.junit.jupiter.api.Assertions.assertEquals("done", third.path("next").asText());
        org.junit.jupiter.api.Assertions.assertEquals("TOO_SMALL", third.path("reason").asText());
        mockMvc.perform(get("/v1/verifications/" + verificationId).header("Authorization", "Bearer " + KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("declined"))
                .andExpect(jsonPath("$.decision_reasons[0]").value("TOO_SMALL"));
        org.junit.jupiter.api.Assertions.assertFalse(
                objectStorage.exists(media.findByVerificationIdAndKindAndAttempt(verificationId, MediaKind.DOCUMENT, 3)
                        .orElseThrow()
                        .getObjectKey()));
    }

    @Test
    void completeWithoutObjectKeepsPending() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Doc Co", "doc-co");
        String token = IdvSupport.token(IdvSupport.create(mockMvc, KEY, "{}"));
        IdvSupport.flow(mockMvc, token);
        IdvSupport.acceptConsent(mockMvc, token);
        mockMvc.perform(post("/v1/flow/" + token + "/document/uploads")).andExpect(status().isOk());
        mockMvc.perform(post("/v1/flow/" + token + "/document/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"attempt\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("validation_error"));
    }
}
