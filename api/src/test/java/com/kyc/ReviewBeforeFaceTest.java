package com.kyc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyc.entities.Verification;
import com.kyc.ports.CompareFacesClient;
import com.kyc.ports.FaceLivenessClient.LivenessResult;
import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.CreditAccountRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.repositories.VerificationRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StreamUtils;

@SpringBootTest(properties = "kyc.authenticity.lab-enabled=false")
@AutoConfigureMockMvc
@Transactional
@Import(ReviewBeforeFaceTest.ReviewFaceConfig.class)
class ReviewBeforeFaceTest {

    private static final String KEY = "ky_live_reviewface";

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
    private VerificationRepository verifications;

    @Test
    void aReadableReviewStillRunsLivenessAndCannotBeApproved() throws Exception {
        IdvSupport.seedLive(organizations, integrations, apiKeys, credits, passwordEncoder, KEY, "Review Face Co", "review-face-co");
        var created = IdvSupport.create(mockMvc, KEY, "{}");
        String id = created.path("id").asText();
        String token = IdvSupport.token(created);
        IdvSupport.flow(mockMvc, token);
        IdvSupport.acceptConsent(mockMvc, token);

        var front = IdvSupport.captureDocument(mockMvc, token, IdvSupport.sharpPng());
        assertEquals(true, front.path("accepted").asBoolean());
        assertEquals("capture_document_back", front.path("next").asText());

        var back = IdvSupport.captureDocumentBack(mockMvc, token, IdvSupport.sharpPng());
        assertEquals("liveness", back.path("next").asText());
        var done = IdvSupport.completeLiveness(mockMvc, token);
        assertEquals("review", done.path("status").asText());

        mockMvc.perform(get("/v1/verifications/" + id).header("Authorization", "Bearer " + KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("review"))
                .andExpect(jsonPath("$.decision_reasons[0]").value("SUSPICIOUS_INDICATOR"))
                .andExpect(jsonPath("$.decision_reasons[1]").value("liveness_pass"))
                .andExpect(jsonPath("$.decision_reasons[2]").value("face_match_pass"));

        Verification verification = verifications.findById(UUID.fromString(id)).orElseThrow();
        verification.recordAuthenticity("conforme", "QUEBEC_DRIVER_LICENSE:2024:FRONT", 1.0, 1);
        verifications.saveAndFlush(verification);

        mockMvc.perform(post("/v1/verifications/" + id + "/review")
                        .header("Authorization", "Bearer " + KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approved\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("approval_blocked"));

        mockMvc.perform(get("/v1/verifications/" + id).header("Authorization", "Bearer " + KEY))
                .andExpect(jsonPath("$.status").value("review"));
    }

    @TestConfiguration
    static class ReviewFaceConfig {
        @Bean
        @Primary
        com.kyc.ports.VisionDocumentPort reviewVision() {
            return (image, mediaType, prompt) -> {
                try {
                    String name = prompt != null && prompt.contains("Capture side: BACK")
                            ? "quebec-back"
                            : "quebec-alteration";
                    return StreamUtils.copyToString(
                            new ClassPathResource("document-ia/" + name + ".json").getInputStream(),
                            StandardCharsets.UTF_8);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            };
        }

        @Bean
        @Primary
        CompareFacesClient passingFaces() {
            return (document, selfie) -> 0.96;
        }

        @Bean
        @Primary
        com.kyc.ports.FaceLivenessClient passingLiveness() {
            return new com.kyc.ports.FaceLivenessClient() {
                @Override
                public String createSession(String clientRequestToken) {
                    return "session";
                }

                @Override
                public LivenessResult getResults(String sessionId) {
                    return new LivenessResult(0.95, "SUCCEEDED", new byte[] {1, 2, 3});
                }
            };
        }

        @Bean
        @Primary
        com.kyc.ports.LivenessCredentialPort testCredentials() {
            return () -> new com.kyc.ports.LivenessCredentialPort.Issued(
                    "AKIA", "secret", "token", Instant.parse("2026-10-13T00:00:00Z"));
        }
    }
}
