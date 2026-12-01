package com.kyc;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyc.entities.AuditEvent;
import com.kyc.entities.AuthenticationMedia;
import com.kyc.entities.AuthenticationSession;
import com.kyc.entities.Enrollment;
import com.kyc.entities.Screening;
import com.kyc.entities.ScreeningHit;
import com.kyc.entities.StaffAuditEvent;
import com.kyc.entities.StaffUser;
import com.kyc.entities.Verification;
import com.kyc.entities.VerificationMedia;
import com.kyc.enums.AmlCategory;
import com.kyc.enums.EnrollmentSource;
import com.kyc.enums.MediaKind;
import com.kyc.enums.VerificationDecision;
import com.kyc.ports.ObjectStoragePort;
import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.AuditEventRepository;
import com.kyc.repositories.AuthenticationMediaRepository;
import com.kyc.repositories.AuthenticationRepository;
import com.kyc.repositories.EnrollmentRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.repositories.ScreeningHitRepository;
import com.kyc.repositories.ScreeningRepository;
import com.kyc.repositories.StaffAuditEventRepository;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.repositories.VerificationMediaRepository;
import com.kyc.repositories.VerificationRepository;
import com.kyc.security.StaffRole;
import com.kyc.security.StaffStatus;
import com.kyc.services.StaffExtractService;
import com.kyc.services.StaffSessionService;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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
class StaffExtractTest {

    private static final String PASSWORD = "StaffPassword12!x";
    private static final String KEY = "ky_test_extract01x";
    private static final String DOCUMENT_NUMBER = "DOC-884422";
    private static final byte[] DOCUMENT_BYTES = new byte[] {1, 2, 3, 4, 5};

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
    private StaffUserRepository staffUsers;

    @Autowired
    private StaffAuditEventRepository staffAudit;

    @Autowired
    private VerificationRepository verifications;

    @Autowired
    private VerificationMediaRepository verificationMedia;

    @Autowired
    private AuthenticationRepository authentications;

    @Autowired
    private AuthenticationMediaRepository authenticationMedia;

    @Autowired
    private EnrollmentRepository enrollments;

    @Autowired
    private ScreeningRepository screenings;

    @Autowired
    private ScreeningHitRepository screeningHits;

    @Autowired
    private AuditEventRepository clientAudit;

    @Autowired
    private ObjectStoragePort objectStorage;

    @Test
    void anExtractNeedsAReasonAndTheMediaUrlIsSingleUse() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Extract Co", "extract-co");
        MvcResult created = mockMvc.perform(post("/v1/verifications")
                        .header("Authorization", "Bearer " + KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"external_id":"ext-extract","applicant":{"first_name":"ZzAda","last_name":"ZzLovelace","email":"ada-extract@example.com"}}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        UUID id = UUID.fromString(IdvSupport.JSON.readTree(created.getResponse().getContentAsString()).get("id").asText());
        Verification verification = verifications.findById(id).orElseThrow();
        verification.decide(
                VerificationDecision.APPROVED,
                "[\"ok\"]",
                "rules-1",
                """
                {"first_name":"Marie","last_name":"Dupont","birth_date":"1990-04-12","document_type":"passport","document_country":"FR","document_number":"%s","expiration_date":"2030-01-01"}
                """.formatted(DOCUMENT_NUMBER),
                Instant.now());
        verifications.saveAndFlush(verification);
        String objectKey = "kyc/org/" + verification.getOrganizationId() + "/verifications/" + id + "/document.jpg";
        objectStorage.write(objectKey, DOCUMENT_BYTES, "image/jpeg");
        VerificationMedia media = new VerificationMedia(UUID.randomUUID(), id, MediaKind.DOCUMENT, 1, objectKey, Instant.now());
        media.accept("image/jpeg", DOCUMENT_BYTES.length);
        verificationMedia.saveAndFlush(media);

        Cookie support = login("extract-support@example.com", StaffRole.SUPPORT, "203.0.113.90");
        Cookie conformity = login("extract-conformite@example.com", StaffRole.CONFORMITE, "203.0.113.91");
        Cookie admin = login("extract-admin@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.92");

        mockMvc.perform(post("/v1/admin/verifications/" + id + "/extract")
                        .cookie(support)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"contrôle dossier\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/v1/admin/verifications/" + id + "/extract")
                        .cookie(conformity)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/v1/admin/verifications/" + UUID.randomUUID() + "/extract")
                        .cookie(conformity)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"contrôle dossier\"}"))
                .andExpect(status().isNotFound());
        assertEquals(0, openings());

        String body = mockMvc.perform(post("/v1/admin/verifications/" + id + "/extract")
                        .cookie(conformity)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"contrôle dossier\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicant.first_name").value("ZzAda"))
                .andExpect(jsonPath("$.identity.document_number").value(DOCUMENT_NUMBER))
                .andExpect(jsonPath("$.identity.birth_date").value("1990-04-12"))
                .andExpect(jsonPath("$.media[0].kind").value("document"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String mediaUrl = IdvSupport.JSON.readTree(body).get("media").get(0).get("url").asText();
        assertTrue(mediaUrl.startsWith("/v1/admin/media/"));
        assertFalse(body.contains("hosted"));
        assertEquals(1, openings());
        String journal = journal();
        assertTrue(journal.contains("contrôle dossier"));
        assertTrue(journal.contains(id.toString()));
        assertFalse(journal.contains(DOCUMENT_NUMBER));
        assertFalse(journal.contains("ZzAda"));
        assertFalse(journal.contains("Marie"));
        assertFalse(journal.contains(mediaUrl));

        String fiche = mockMvc.perform(get("/v1/admin/verifications/" + id).cookie(support))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertFalse(fiche.contains(DOCUMENT_NUMBER));
        assertFalse(fiche.contains("ZzAda"));
        assertFalse(fiche.contains(mediaUrl));

        mockMvc.perform(get(mediaUrl).cookie(support)).andExpect(status().isForbidden());
        mockMvc.perform(get(mediaUrl).cookie(admin)).andExpect(status().isNotFound());
        byte[] once = mockMvc.perform(get(mediaUrl).cookie(conformity))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertArrayEquals(DOCUMENT_BYTES, once);
        mockMvc.perform(get(mediaUrl).cookie(conformity)).andExpect(status().isNotFound());
        assertFalse(journal().contains(mediaUrl.substring(mediaUrl.lastIndexOf('/') + 1)));

        mockMvc.perform(post("/v1/admin/verifications/" + id + "/extract")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"second regard\"}"))
                .andExpect(status().isOk());

        clientAudit.saveAndFlush(new AuditEvent(
                verification.getOrganizationId(),
                "user",
                UUID.randomUUID(),
                "verification.created",
                "verification",
                id,
                "{}",
                Instant.now()));
        mockMvc.perform(get("/v1/admin/organizations/" + verification.getOrganizationId() + "/audit").cookie(support))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/v1/admin/organizations/" + verification.getOrganizationId() + "/audit").cookie(conformity))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events[0].action").value("verification.created"));
        assertFalse(journal().contains(DOCUMENT_NUMBER));
    }

    @Test
    void authenticationAndScreeningExtractsOmitProviderSecrets() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Extract More", "extract-more");
        MvcResult created = mockMvc.perform(post("/v1/verifications")
                        .header("Authorization", "Bearer " + KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"external_id\":\"ext-more\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        UUID verificationId =
                UUID.fromString(IdvSupport.JSON.readTree(created.getResponse().getContentAsString()).get("id").asText());
        Verification verification = verifications.findById(verificationId).orElseThrow();
        String selfieKey = "kyc/org/" + verification.getOrganizationId() + "/verifications/" + verificationId + "/selfie.jpg";
        objectStorage.write(selfieKey, new byte[] {9, 9}, "image/jpeg");
        VerificationMedia selfie =
                new VerificationMedia(UUID.randomUUID(), verificationId, MediaKind.SELFIE, 1, selfieKey, Instant.now());
        selfie.accept("image/jpeg", 2);
        verificationMedia.saveAndFlush(selfie);

        UUID enrollmentId = UUID.randomUUID();
        enrollments.saveAndFlush(new Enrollment(
                enrollmentId,
                verification.getOrganizationId(),
                "person-1",
                EnrollmentSource.IDV,
                verificationId,
                "face-SECRET-999",
                "collection-1",
                Instant.now()));
        UUID authenticationId = UUID.randomUUID();
        authentications.saveAndFlush(new AuthenticationSession(
                authenticationId,
                verification.getOrganizationId(),
                verification.getIntegrationId(),
                "ext-auth",
                enrollmentId,
                "face-SECRET-999",
                "auth-1",
                "policy-1",
                null,
                "ab".repeat(32),
                Instant.now().plusSeconds(3600),
                Instant.now()));
        String captureKey = "kyc/org/" + verification.getOrganizationId() + "/authentications/" + authenticationId + "/capture.jpg";
        objectStorage.write(captureKey, new byte[] {7, 7, 7}, "image/jpeg");
        AuthenticationMedia capture =
                new AuthenticationMedia(UUID.randomUUID(), authenticationId, MediaKind.SELFIE, 1, captureKey, Instant.now());
        capture.accept("image/jpeg", 3);
        authenticationMedia.saveAndFlush(capture);

        UUID screeningId = UUID.randomUUID();
        Screening screening = new Screening(
                screeningId,
                verification.getOrganizationId(),
                verification.getIntegrationId(),
                "ext-aml",
                verificationId,
                com.kyc.enums.ScreeningOutcome.POTENTIAL_MATCH,
                "aml-1",
                "nora listed",
                "Nora",
                "Listed",
                null,
                LocalDate.parse("1982-11-03"),
                "FR",
                "CA",
                "ID-7711",
                "passport",
                Instant.now());
        screening.rememberProviderResponse("SECRET-OS-KEY");
        screenings.saveAndFlush(screening);
        screeningHits.saveAndFlush(new ScreeningHit(
                UUID.randomUUID(),
                screeningId,
                "ent-1",
                AmlCategory.SANCTION,
                "sanction",
                new BigDecimal("0.910"),
                "Nora Listed",
                "Nora Example",
                "[\"Nora Alias\"]",
                "[\"1982-11-03\"]",
                "[\"FR\"]",
                "[\"opensanctions\"]",
                "[\"name_match\"]"));

        Cookie conformity = login("extract-more@example.com", StaffRole.CONFORMITE, "203.0.113.93");
        String authentication = mockMvc.perform(post("/v1/admin/authentications/" + authenticationId + "/extract")
                        .cookie(conformity)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"revoir la capture\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capture.kind").value("capture"))
                .andExpect(jsonPath("$.reference.kind").value("reference"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertFalse(authentication.contains("face-SECRET-999"));
        assertFalse(authentication.contains("face_id"));

        String enrollment = mockMvc.perform(post("/v1/admin/enrollments/" + enrollmentId + "/extract")
                        .cookie(conformity)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"revoir la référence\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference.kind").value("reference"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertFalse(enrollment.contains("face-SECRET-999"));

        String aml = mockMvc.perform(post("/v1/admin/screenings/" + screeningId + "/extract")
                        .cookie(conformity)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"revoir le sujet\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject.id_number").value("ID-7711"))
                .andExpect(jsonPath("$.hits[0].listed_name").value("Nora Example"))
                .andExpect(jsonPath("$.hits[0].aliases[0]").value("Nora Alias"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertFalse(aml.contains("SECRET-OS-KEY"));
        String written = journal();
        assertFalse(written.contains("ID-7711"));
        assertFalse(written.contains("Nora Example"));
        assertFalse(written.contains("face-SECRET-999"));
        assertFalse(written.contains("SECRET-OS-KEY"));
    }

    private long openings() {
        return staffAudit.findAll().stream()
                .filter(event -> StaffExtractService.EXTRACT_OPENED.equals(event.getAction()))
                .count();
    }

    private String journal() {
        StringBuilder out = new StringBuilder();
        for (StaffAuditEvent event : staffAudit.findAll()) {
            out.append(event.getAction())
                    .append(' ')
                    .append(event.getReason())
                    .append(' ')
                    .append(event.getPayload())
                    .append(' ')
                    .append(event.getResourceId())
                    .append('\n');
        }
        return out.toString();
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
