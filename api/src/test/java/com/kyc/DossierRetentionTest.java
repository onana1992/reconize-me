package com.kyc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.repositories.VerificationRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.kyc.services.DossierRetention;
import com.kyc.services.DossierRetentionJob;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipInputStream;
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
class DossierRetentionTest {

    private static final String KEY = "ky_test_retain01";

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
    private VerificationRepository verifications;

    @Autowired
    private DossierRetentionJob retention;

    @Test
    void aDossierStaysFiveYearsThenLeavesTheExport() throws Exception {
        IdvSupport.seedBearer(organizations, integrations, apiKeys, passwordEncoder, KEY, "Retain Co", "retain-co");
        var created = IdvSupport.create(mockMvc, KEY, "{}");
        String token = IdvSupport.token(created);
        String id = created.path("id").asText();
        IdvSupport.flow(mockMvc, token);
        IdvSupport.acceptConsent(mockMvc, token);
        IdvSupport.captureDocument(mockMvc, token, IdvSupport.goodJpeg());
        var done = IdvSupport.captureSelfie(mockMvc, token, IdvSupport.goodJpeg());
        assertEquals("approved", done.path("status").asText());
        var fiche = mockMvc.perform(get("/v1/verifications/" + id).header("Authorization", "Bearer " + KEY))
                .andExpect(status().isOk())
                .andReturn();
        var body = IdvSupport.JSON.readTree(fiche.getResponse().getContentAsString());
        Instant decided = Instant.parse(body.path("decided_at").asText());
        assertEquals(DossierRetention.until(decided), Instant.parse(body.path("retained_until").asText()));

        byte[] partial = mockMvc.perform(post("/v1/verifications/export")
                        .header("Authorization", "Bearer " + KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[\"" + id + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/zip"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"dossiers.zip\""))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        Map<String, byte[]> entries = unzip(partial);
        JsonNode manifest = IdvSupport.JSON.readTree(entries.get("dossiers.json"));
        assertEquals("partial", manifest.path("scope").asText());
        assertEquals(1, manifest.path("count").asInt());
        assertEquals(DossierRetention.MONTHS_DEFAULT, manifest.path("retention_months").asInt());
        assertEquals(id, manifest.path("dossiers").get(0).path("id").asText());
        assertEquals("photo_id_remote", manifest.path("dossiers").get(0).path("verification_method").asText());
        assertTrue(entries.containsKey(id + "/document-1.jpg"));
        assertTrue(entries.get(id + "/document-1.jpg").length > 100);
        assertTrue(entries.containsKey(id + "/selfie-1.jpg"));
        assertTrue(manifest.path("dossiers").get(0).path("files").toString().contains("document-1.jpg"));

        mockMvc.perform(post("/v1/verifications/export")
                        .header("Authorization", "Bearer " + KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scope\":\"all\"}"))
                .andExpect(status().isBadRequest());

        StringBuilder tooMany = new StringBuilder("{\"ids\":[");
        for (int i = 0; i < 11; i++) {
            if (i > 0) {
                tooMany.append(',');
            }
            tooMany.append('"').append(UUID.randomUUID()).append('"');
        }
        tooMany.append("]}");
        mockMvc.perform(post("/v1/verifications/export")
                        .header("Authorization", "Bearer " + KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tooMany.toString()))
                .andExpect(status().isBadRequest());

        var stored = verifications.findById(UUID.fromString(id)).orElseThrow();
        stored.retainUntil(Instant.parse("2020-01-01T00:00:00Z"));
        verifications.saveAndFlush(stored);
        assertEquals(1, retention.purge(Instant.parse("2026-12-08T00:00:00Z")));

        mockMvc.perform(get("/v1/verifications/" + id).header("Authorization", "Bearer " + KEY))
                .andExpect(status().isNotFound());
        byte[] gone = mockMvc.perform(post("/v1/verifications/export")
                        .header("Authorization", "Bearer " + KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[\"" + id + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Dossier-Absent-Count", "1"))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        JsonNode missing = IdvSupport.JSON.readTree(unzip(gone).get("dossiers.json"));
        assertEquals(0, missing.path("count").asInt());
        assertEquals(id, missing.path("absent").get(0).asText());
        assertEquals(1, unzip(gone).size());
    }

    private static Map<String, byte[]> unzip(byte[] zip) throws Exception {
        Map<String, byte[]> entries = new HashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            var entry = in.getNextEntry();
            while (entry != null) {
                entries.put(entry.getName(), in.readAllBytes());
                entry = in.getNextEntry();
            }
        }
        return entries;
    }
}
