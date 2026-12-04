package com.kyc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyc.entities.IdvPolicy;
import com.kyc.entities.IdvPolicyDocument;
import com.kyc.entities.Integration;
import com.kyc.enums.IdentityScreeningEffect;
import com.kyc.enums.VerificationDecision;
import com.kyc.ports.CompareFacesClient;
import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.CreditAccountRepository;
import com.kyc.repositories.IdvPolicyDocumentRepository;
import com.kyc.repositories.IdvPolicyRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.services.documentia.SchemaRegistry;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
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
@Import(ExpiredLiveTest.ExpiredAwsConfig.class)
class ExpiredLiveTest {

    private static final String KEY = "ky_live_expired01";
    private static final String REVIEW_KEY = "ky_live_expired02";
    private static final String CORRIDOR_KEY = "ky_live_expired03";
    static final AtomicReference<String> FRONT = new AtomicReference<>("quebec-expired");

    @BeforeEach
    void resetFront() {
        FRONT.set("quebec-expired");
    }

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
    private IdvPolicyRepository policies;

    @Autowired
    private IdvPolicyDocumentRepository policyDocuments;

    @Test
    void expiredPermitIsDeclined() throws Exception {
        IdvSupport.seedLive(organizations, integrations, apiKeys, credits, passwordEncoder, KEY, "Exp Co", "exp-co");
        var created = IdvSupport.create(mockMvc, KEY, "{}");
        String id = created.path("id").asText();
        String token = IdvSupport.token(created);
        IdvSupport.flow(mockMvc, token);
        IdvSupport.acceptConsent(mockMvc, token);
        var first = IdvSupport.captureDocument(mockMvc, token, IdvSupport.sharpPng());
        assertEquals("recapture_requested", first.path("status").asText());
        assertEquals("document_expired", first.path("reason").asText());
        var done = IdvSupport.captureDocument(mockMvc, token, IdvSupport.sharpPng());
        assertEquals("declined", done.path("status").asText());
        assertEquals("done", done.path("next").asText());
        assertEquals("document_expired", done.path("reason").asText());

        mockMvc.perform(get("/v1/verifications/" + id).header("Authorization", "Bearer " + KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("declined"))
                .andExpect(jsonPath("$.rules_version").value("vision-1"))
                .andExpect(jsonPath("$.decision_reasons[0]").value("document_expired"));
    }

    @Test
    void expiredReviewAsksForTheBackThenStaysReview() throws Exception {
        UUID organizationId = IdvSupport.seedLive(
                organizations, integrations, apiKeys, credits, passwordEncoder, REVIEW_KEY, "Exp Review Co", "exp-review");
        Integration integration = integrations.findByOrganizationIdOrderByCreatedAtAsc(organizationId).get(0);
        Instant now = Instant.parse("2026-12-04T12:00:00Z");
        IdvPolicy policy = policies.save(new IdvPolicy(
                UUID.randomUUID(),
                organizationId,
                integration.getId(),
                1,
                VerificationDecision.REVIEW,
                VerificationDecision.DECLINED,
                new BigDecimal("0.700"),
                new BigDecimal("0.800"),
                new BigDecimal("0.750"),
                new BigDecimal("0.900"),
                3600,
                3,
                3,
                false,
                IdentityScreeningEffect.REVIEW,
                false,
                UUID.randomUUID(),
                now));
        policyDocuments.save(new IdvPolicyDocument(policy.getId(), SchemaRegistry.QUEBEC_CODE));

        var created = IdvSupport.create(mockMvc, REVIEW_KEY, "{}");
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
        assertEquals("done", done.path("next").asText());

        mockMvc.perform(get("/v1/verifications/" + id).header("Authorization", "Bearer " + REVIEW_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("review"))
                .andExpect(jsonPath("$.decision_reasons[0]").value("document_expired"))
                .andExpect(jsonPath("$.decision_reasons[1]").value("liveness_pass"))
                .andExpect(jsonPath("$.decision_reasons[2]").value("face_match_pass"));
    }

    @Test
    void sameUnsupportedDocumentStops() throws Exception {
        FRONT.set("canada-pr-front");
        UUID organizationId = IdvSupport.seedLive(
                organizations, integrations, apiKeys, credits, passwordEncoder, CORRIDOR_KEY, "Corridor Co", "corridor-co");
        Integration integration = integrations.findByOrganizationIdOrderByCreatedAtAsc(organizationId).get(0);
        Instant now = Instant.parse("2026-12-04T12:00:00Z");
        IdvPolicy policy = policies.save(new IdvPolicy(
                UUID.randomUUID(),
                organizationId,
                integration.getId(),
                1,
                VerificationDecision.DECLINED,
                VerificationDecision.DECLINED,
                new BigDecimal("0.700"),
                new BigDecimal("0.800"),
                new BigDecimal("0.750"),
                new BigDecimal("0.900"),
                3600,
                3,
                3,
                false,
                IdentityScreeningEffect.REVIEW,
                false,
                UUID.randomUUID(),
                now));
        policyDocuments.save(new IdvPolicyDocument(policy.getId(), SchemaRegistry.QUEBEC_CODE));

        var created = IdvSupport.create(mockMvc, CORRIDOR_KEY, "{}");
        String token = IdvSupport.token(created);
        IdvSupport.flow(mockMvc, token);
        IdvSupport.acceptConsent(mockMvc, token);

        var first = IdvSupport.captureDocument(mockMvc, token, IdvSupport.sharpPng());
        assertEquals("recapture_requested", first.path("status").asText());
        assertEquals("unsupported_document", first.path("reason").asText());

        var second = IdvSupport.captureDocument(mockMvc, token, IdvSupport.sharpPng());
        assertEquals("declined", second.path("status").asText());
        assertEquals("done", second.path("next").asText());
        assertEquals("unsupported_document", second.path("reason").asText());
    }

    @TestConfiguration
    static class ExpiredAwsConfig {
        @Bean
        @Primary
        com.kyc.ports.VisionDocumentPort expiredVision() {
            return (image, mediaType, prompt) -> {
                try {
                    String name = prompt != null && prompt.contains("Capture side: BACK")
                            ? "quebec-back"
                            : FRONT.get();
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
