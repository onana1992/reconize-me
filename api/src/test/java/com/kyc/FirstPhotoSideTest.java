package com.kyc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.kyc.ports.CompareFacesClient;
import com.kyc.ports.VisionDocumentPort;
import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.CreditAccountRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.OrganizationRepository;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StreamUtils;

@SpringBootTest(properties = "kyc.authenticity.lab-enabled=false")
@AutoConfigureMockMvc
@Transactional
@Import(FirstPhotoSideTest.BackFirstConfig.class)
class FirstPhotoSideTest {

    private static final String KEY = "ky_live_front01xx";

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

    @Test
    void recognizedBackAsksForTheFrontThenDeclines() throws Exception {
        IdvSupport.seedLive(organizations, integrations, apiKeys, credits, passwordEncoder, KEY, "Front Co", "front-co");
        var created = IdvSupport.create(mockMvc, KEY, "{}");
        String id = created.path("id").asText();
        String token = IdvSupport.token(created);
        IdvSupport.flow(mockMvc, token);
        IdvSupport.acceptConsent(mockMvc, token);

        JsonNode first = IdvSupport.captureDocument(mockMvc, token, IdvSupport.sharpPng());
        assertFalse(first.path("accepted").asBoolean());
        assertEquals("recapture_requested", first.path("status").asText());
        assertEquals("capture_document", first.path("next").asText());
        assertEquals("FRONT_FIRST", first.path("reason").asText());

        JsonNode second = IdvSupport.captureDocument(mockMvc, token, IdvSupport.sharpPng());
        assertEquals("FRONT_FIRST", second.path("reason").asText());
        assertEquals("capture_document", second.path("next").asText());

        JsonNode third = IdvSupport.captureDocument(mockMvc, token, IdvSupport.sharpPng());
        assertEquals("declined", third.path("status").asText());
        assertEquals("done", third.path("next").asText());
        assertEquals("FRONT_FIRST", third.path("reason").asText());

        mockMvc.perform(get("/v1/verifications/" + id).header("Authorization", "Bearer " + KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("declined"))
                .andExpect(jsonPath("$.decision_reasons[0]").value("FRONT_FIRST"));
    }

    @TestConfiguration
    static class BackFirstConfig {
        @Bean
        @Primary
        VisionDocumentPort backVision() {
            return (image, mediaType, prompt) -> {
                try {
                    return StreamUtils.copyToString(
                            new ClassPathResource("document-ia/quebec-back.json").getInputStream(),
                            StandardCharsets.UTF_8);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            };
        }

        @Bean
        @Primary
        CompareFacesClient unusedCompare() {
            return (document, selfie) -> 0.96;
        }

        @Bean
        @Primary
        com.kyc.ports.FaceLivenessClient unusedLiveness() {
            return new com.kyc.ports.FaceLivenessClient() {
                @Override
                public String createSession(String clientRequestToken) {
                    return "session";
                }

                @Override
                public LivenessResult getResults(String sessionId) {
                    return new LivenessResult(0.99, "SUCCEEDED", new byte[] {1});
                }
            };
        }
    }
}
