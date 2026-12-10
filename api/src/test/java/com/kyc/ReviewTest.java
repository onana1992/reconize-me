package com.kyc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyc.entities.Verification;
import com.kyc.entities.VerificationSignal;
import com.kyc.enums.SignalOutcome;
import com.kyc.enums.VerificationDecision;
import com.kyc.ports.MailPort;
import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.repositories.VerificationRepository;
import com.kyc.repositories.VerificationSignalRepository;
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
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReviewTest {

    private static final String KEY = "ky_test_review01";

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
    private VerificationRepository verifications;

    @Autowired
    private VerificationSignalRepository signals;

    @Test
    void reviewThenApproveAndRejectOutOfWindow() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Review Co", "review-co");
        var created = IdvSupport.create(mockMvc, KEY, "{\"metadata\":{\"sandbox_scenario\":\"review\"}}");
        String token = IdvSupport.token(created);
        String id = created.path("id").asText();
        IdvSupport.flow(mockMvc, token);
        IdvSupport.acceptConsent(mockMvc, token);
        IdvSupport.captureDocument(mockMvc, token, IdvSupport.goodJpeg());
        IdvSupport.captureSelfie(mockMvc, token, IdvSupport.goodJpeg());

        mockMvc.perform(get("/v1/verifications/" + id).header("Authorization", "Bearer " + KEY))
                .andExpect(jsonPath("$.status").value("review"));

        acceptAuthenticity(id);

        var owner = AccountSupport.signupVerified(mockMvc, mailPort, "review-owner@example.com", "Review Console");
        mockMvc.perform(post("/v1/console/verifications/" + id + "/review")
                        .cookie(owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approved\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/v1/verifications/" + id + "/review")
                        .header("Authorization", "Bearer " + KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("approved"))
                .andExpect(jsonPath("$.decision").value("approved"))
                .andExpect(jsonPath("$.face_confirmed_at").exists())
                .andExpect(jsonPath("$.face_confirmed_by").exists());

        mockMvc.perform(post("/v1/verifications/" + id + "/review")
                        .header("Authorization", "Bearer " + KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"declined\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("invalid_status"));
    }

    @Test
    void developerCannotReviewOnConsole() throws Exception {
        var owner = AccountSupport.signupVerified(mockMvc, mailPort, "review-dev-owner@example.com", "Dev Review");
        AccountSupport.invite(mockMvc, owner, "review-dev@example.com", "developer");
        var developer = AccountSupport.acceptInvite(mockMvc, mailPort, "review-dev@example.com");
        mockMvc.perform(post("/v1/console/verifications")
                        .cookie(developer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void consoleOwnerReviewsOwnSessionAndMediaIsIsolated() throws Exception {
        var owner = AccountSupport.signupVerified(mockMvc, mailPort, "review-media@example.com", "Media Review");
        var created = IdvSupport.createConsole(
                mockMvc, owner, "{\"metadata\":{\"sandbox_scenario\":\"review\"}}");
        String token = IdvSupport.token(created);
        String id = created.path("id").asText();
        IdvSupport.flow(mockMvc, token);
        IdvSupport.acceptConsent(mockMvc, token);
        IdvSupport.captureDocument(mockMvc, token, IdvSupport.goodJpeg());
        IdvSupport.captureSelfie(mockMvc, token, IdvSupport.goodJpeg());

        mockMvc.perform(get("/v1/console/verifications/" + id).cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("review"));

        mockMvc.perform(get("/v1/console/verifications/" + id + "/media/document").cookie(owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").exists())
                .andExpect(jsonPath("$.expires_at").exists());

        var other = AccountSupport.signupVerified(mockMvc, mailPort, "review-other@example.com", "Other Review");
        mockMvc.perform(get("/v1/console/verifications/" + id + "/media/document").cookie(other))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/v1/console/verifications/" + id + "/review")
                        .cookie(owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"declined\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("declined"))
                .andExpect(jsonPath("$.face_confirmed_at").doesNotExist());
    }

    @Test
    void reviewCannotApproveWhenAuthenticityIsMissing() throws Exception {
        String id = openSandboxReview("ky_test_review05", "review-auth", "review-auth");

        mockMvc.perform(post("/v1/verifications/" + id + "/review")
                        .header("Authorization", "Bearer ky_test_review05")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approved\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("approval_blocked"));

        mockMvc.perform(get("/v1/verifications/" + id).header("Authorization", "Bearer ky_test_review05"))
                .andExpect(jsonPath("$.status").value("review"))
                .andExpect(jsonPath("$.decision").value("review"))
                .andExpect(jsonPath("$.authenticity_verdict").doesNotExist());
    }

    @Test
    void reviewCannotApproveWithoutPresence() throws Exception {
        String id = openSandboxReview("ky_test_review02", "review-presence", "review-presence");
        acceptAuthenticity(id);
        dropSignals(UUID.fromString(id), Set.of("liveness_pass", "face_match_pass", "face_match_borderline", "face_match_fail"));

        mockMvc.perform(post("/v1/verifications/" + id + "/review")
                        .header("Authorization", "Bearer ky_test_review02")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approved\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("approval_blocked"));
    }

    @Test
    void reviewCannotApproveAFaceBelowTheFloor() throws Exception {
        String id = openSandboxReview("ky_test_review03", "review-face", "review-face");
        acceptAuthenticity(id);
        UUID verificationId = UUID.fromString(id);
        dropSignals(verificationId, Set.of("face_match_pass", "face_match_borderline", "face_match_fail"));
        signals.saveAndFlush(new VerificationSignal(
                UUID.randomUUID(),
                verificationId,
                "face_match_fail",
                SignalOutcome.FAIL,
                0.50,
                Instant.parse("2026-12-08T12:00:00Z")));

        mockMvc.perform(post("/v1/verifications/" + id + "/review")
                        .header("Authorization", "Bearer ky_test_review03")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approved\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("approval_blocked"));
    }

    @Test
    void reviewCannotApproveWithoutADocumentNumber() throws Exception {
        String id = openSandboxReview("ky_test_review06", "review-number", "review-number");
        acceptAuthenticity(id);
        Verification verification = verifications.findById(UUID.fromString(id)).orElseThrow();
        verification.decide(
                VerificationDecision.REVIEW,
                verification.getDecisionReasons(),
                "m4-1",
                "{\"first_name\":\"Marie\",\"last_name\":\"Dupont\",\"document_type\":\"passport\",\"issuing_jurisdiction\":\"FR\"}",
                Instant.parse("2026-12-08T12:00:00Z"));
        verifications.saveAndFlush(verification);

        mockMvc.perform(post("/v1/verifications/" + id + "/review")
                        .header("Authorization", "Bearer ky_test_review06")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approved\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("approval_blocked"));
    }

    @Test
    void reviewCannotApproveAnExpiredDocument() throws Exception {
        String id = openSandboxReview("ky_test_review04", "review-expired", "review-expired");
        acceptAuthenticity(id);
        Verification verification = verifications.findById(UUID.fromString(id)).orElseThrow();
        verification.reviseDecision(
                VerificationDecision.REVIEW,
                "[\"document_expired\",\"liveness_pass\",\"face_match_pass\"]",
                Instant.parse("2026-12-08T12:00:00Z"));
        verifications.saveAndFlush(verification);

        mockMvc.perform(post("/v1/verifications/" + id + "/review")
                        .header("Authorization", "Bearer ky_test_review04")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"approved\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("approval_blocked"));
    }

    private void dropSignals(UUID verificationId, Set<String> codes) {
        var rows = signals.findByVerificationIdOrderByCreatedAtAsc(verificationId).stream()
                .filter(signal -> codes.contains(signal.getCode()))
                .toList();
        signals.deleteAll(rows);
        signals.flush();
    }

    private void acceptAuthenticity(String id) {
        Verification verification = verifications.findById(UUID.fromString(id)).orElseThrow();
        verification.recordAuthenticity("conforme", "SANDBOX:FRONT", 1.0, 1);
        verifications.saveAndFlush(verification);
    }

    private String openSandboxReview(String key, String org, String slug) throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, key, org, slug);
        var created = IdvSupport.create(mockMvc, key, "{\"metadata\":{\"sandbox_scenario\":\"review\"}}");
        String token = IdvSupport.token(created);
        String id = created.path("id").asText();
        IdvSupport.flow(mockMvc, token);
        IdvSupport.acceptConsent(mockMvc, token);
        IdvSupport.captureDocument(mockMvc, token, IdvSupport.goodJpeg());
        IdvSupport.captureSelfie(mockMvc, token, IdvSupport.goodJpeg());
        return id;
    }
}
