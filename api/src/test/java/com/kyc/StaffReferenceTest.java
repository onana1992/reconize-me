package com.kyc;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kyc.entities.StaffAuditEvent;
import com.kyc.entities.StaffUser;
import com.kyc.services.documentia.SchemaRegistry;
import com.kyc.repositories.StaffAuditEventRepository;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.security.StaffRole;
import com.kyc.security.StaffStatus;
import com.kyc.services.StaffSessionService;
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
class StaffReferenceTest {

    private static final String PASSWORD = "StaffPassword12!x";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private StaffUserRepository staffUsers;

    @Autowired
    private StaffAuditEventRepository staffAudit;

    @Test
    void anAdministratorCanCreateUpdateAndDeleteADocument() throws Exception {
        Cookie support = login("support-ref@example.com", StaffRole.SUPPORT, "203.0.113.40");
        Cookie admin = login("admin-ref@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.41");
        String body = """
                {"code":"ONTARIO_DRIVER_LICENSE","country":"CA","document_type":"DRIVING_LICENSE","side":"FRONT","version":"2018","mrz_format":"NONE","reason":"nouvelle pièce"}
                """;

        mockMvc.perform(post("/v1/admin/references/documents")
                        .cookie(support)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/v1/admin/references/documents")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("nouvelle pièce", " ")))
                .andExpect(status().isBadRequest());

        MvcResult created = mockMvc.perform(post("/v1/admin/references/documents")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("ONTARIO_DRIVER_LICENSE"))
                .andExpect(jsonPath("$.version").value("2018"))
                .andExpect(jsonPath("$.enabled").value(true))
                .andReturn();
        String id = IdvSupport.JSON.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/v1/admin/references/documents")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/v1/admin/references/documents/" + id)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"country":"US","document_type":"DRIVING_LICENSE","version":"2019","mrz_format":"NONE","enabled":false,"reason":"correction"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.country").value("US"))
                .andExpect(jsonPath("$.version").value("2019"))
                .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(get("/v1/admin/references/documents").cookie(admin))
                .andExpect(jsonPath("$.documents[?(@.code == 'ONTARIO_DRIVER_LICENSE' && @.country == 'US')]").isNotEmpty());

        mockMvc.perform(delete("/v1/admin/references/documents/" + id)
                        .cookie(support)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"non\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/v1/admin/references/documents/" + id)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"retrait\"}"))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/v1/admin/references/documents").cookie(admin))
                .andExpect(jsonPath("$.documents[?(@.code == 'ONTARIO_DRIVER_LICENSE')]").isEmpty());

        String journal = staffAudit.findAll().stream()
                .filter(event -> event.getAction().startsWith("staff.document_"))
                .map(StaffAuditEvent::getPayload)
                .reduce("", String::concat);
        assertTrue(journal.contains("ONTARIO_DRIVER_LICENSE"));
        assertFalse(journal.contains("document_number"));
    }

    @Test
    void anAdministratorCanReadAndPublishADocumentSchema() throws Exception {
        Cookie support = login("support-schema@example.com", StaffRole.SUPPORT, "203.0.113.50");
        Cookie admin = login("admin-schema@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.51");

        mockMvc.perform(get("/v1/admin/references/documents/" + SchemaRegistry.QUEBEC_DEFINITION_ID).cookie(support))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("QUEBEC_DRIVER_LICENSE"))
                .andExpect(jsonPath("$.side").value("FRONT"))
                .andExpect(jsonPath("$.versions[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.versions[0].issuing_jurisdiction").value("QC"))
                .andExpect(jsonPath("$.versions[0].fields[?(@.name == 'licenseClass')].hint").value(hasItem("labeled Classe(s)")))
                .andExpect(jsonPath("$.versions[0].rules[0].code").value("DOB_AFTER_ISSUE"))
                .andExpect(jsonPath("$.versions[0].rules[0].expression").value("dateOfBirth > dateOfIssue"));

        mockMvc.perform(put("/v1/admin/references/documents/" + SchemaRegistry.QUEBEC_DEFINITION_ID)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"country":"CA","document_type":"DRIVING_LICENSE","version":"2024","mrz_format":"NONE","enabled":true,"reason":"en-tête"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(get("/v1/admin/references/documents/" + SchemaRegistry.QUEBEC_DEFINITION_ID).cookie(admin))
                .andExpect(jsonPath("$.versions[0].fields[?(@.name == 'licenseClass')]").isNotEmpty())
                .andExpect(jsonPath("$.versions[0].rules[?(@.code == 'DOB_AFTER_ISSUE')]").isNotEmpty())
                .andExpect(jsonPath("$.versions[0].issuing_jurisdiction").value("QC"));

        MvcResult created = mockMvc.perform(post("/v1/admin/references/documents")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"ALBERTA_DRIVER_LICENSE","country":"CA","document_type":"DRIVING_LICENSE","side":"FRONT","version":"2018","mrz_format":"NONE","reason":"nouvelle pièce"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String id = IdvSupport.JSON.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/v1/admin/references/documents/" + id).cookie(support))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versions[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.versions[0].fields[?(@.name == 'documentNumber')]").isNotEmpty())
                .andExpect(jsonPath("$.versions[0].rules").isEmpty());

        String published = """
                {
                  "version":"2020",
                  "country":"CA",
                  "document_type":"DRIVING_LICENSE",
                  "mrz_format":"NONE",
                  "enabled":true,
                  "issuing_jurisdiction":"AB",
                  "reading":"Alberta driver license front.",
                  "marks":["title Driver's licence", "issued by Alberta"],
                  "reason":"schéma 2020",
                  "fields":[
                    {"name":"firstName","type":"NAME","required":true,"normalizer":"ICAO_NAME"},
                    {"name":"dateOfBirth","type":"DATE","required":true,"normalizer":"ISO_DATE","formats":["yyyy-MM-dd"],"hint":"labeled Date of birth"},
                    {"name":"dateOfIssue","type":"DATE","required":true,"formats":["yyyy-MM-dd"]},
                    {"name":"licenseClass","type":"STRING","required":false,"hint":"labeled Class"}
                  ],
                  "rules":[{"level":"L3","code":"DOB_AFTER_ISSUE","expression":"dateOfBirth > dateOfIssue","severity":"ERROR"}]
                }
                """;
        mockMvc.perform(post("/v1/admin/references/documents/" + id + "/versions")
                        .cookie(support)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(published))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/v1/admin/references/documents/" + id + "/versions")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(published))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.versions[0].version").value("2020"))
                .andExpect(jsonPath("$.versions[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.versions[0].issuing_jurisdiction").value("AB"))
                .andExpect(jsonPath("$.versions[0].reading").value("Alberta driver license front."))
                .andExpect(jsonPath("$.versions[0].marks[0]").value("title Driver's licence"))
                .andExpect(jsonPath("$.versions[0].marks[1]").value("issued by Alberta"))
                .andExpect(jsonPath("$.versions[0].fields[?(@.name == 'licenseClass')].hint").value(hasItem("labeled Class")))
                .andExpect(jsonPath("$.versions[0].rules[0].expression").value("dateOfBirth > dateOfIssue"))
                .andExpect(jsonPath("$.versions[1].version").value("2018"))
                .andExpect(jsonPath("$.versions[1].status").value("ACTIVE"))
                .andExpect(jsonPath("$.versions[1].fields[?(@.name == 'documentNumber')]").isNotEmpty());

        mockMvc.perform(post("/v1/admin/references/documents/" + id + "/versions")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(published.replace("schéma 2020", "doublon")))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/v1/admin/references/documents/" + id + "/versions")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(published
                                .replace("\"version\":\"2020\"", "\"version\":\"2021\"")
                                .replace("dateOfBirth > dateOfIssue", "dateOfBirth == dateOfIssue")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/v1/admin/references/documents/" + UUID.randomUUID()).cookie(support))
                .andExpect(status().isNotFound());
    }

    @Test
    void aTemplateFicheIsSeparateFromAShippedTemplate() throws Exception {
        Cookie admin = login("admin-tpl@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.42");
        String shipped = mockMvc.perform(get("/v1/admin/references/templates").cookie(admin))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String shippedId = IdvSupport.JSON.readTree(shipped).get("templates").get(0).get("document_id").asText();
        String templateId = IdvSupport.JSON.readTree(shipped).get("templates").get(0).get("id").asText();
        String shippedVersion = shippedId.split(":")[1];

        mockMvc.perform(get("/v1/admin/references/templates/" + templateId).cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.document_id").value(shippedId))
                .andExpect(jsonPath("$.status").value("active"))
                .andExpect(jsonPath("$.zones").isNotEmpty());
        mockMvc.perform(get("/v1/admin/references/templates/" + templateId + "/photo").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_JPEG));
        mockMvc.perform(get("/v1/admin/references/templates/" + UUID.randomUUID()).cookie(admin))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/v1/admin/references/templates/" + UUID.randomUUID() + "/photo").cookie(admin))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/v1/admin/references/templates")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"document_id":"%s","version":"%s","reason":"déjà livré"}
                                """.formatted(shippedId, shippedVersion)))
                .andExpect(status().isConflict());

        MvcResult created = mockMvc.perform(post("/v1/admin/references/templates")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"document_id":"NOVA_SCOTIA_LICENSE:2016:FRONT","version":"2016","reason":"fiche"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.checksum_present").value(false))
                .andExpect(jsonPath("$.shipped").value(false))
                .andReturn();
        String id = IdvSupport.JSON.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(put("/v1/admin/references/templates/" + id)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"document_id":"NOVA_SCOTIA_LICENSE:2017:FRONT","version":"2017","reason":"édition"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("2017"));
        mockMvc.perform(delete("/v1/admin/references/templates/" + id)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"retrait\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void floorsStayInsideTheContract() throws Exception {
        Cookie admin = login("admin-floor@example.com", StaffRole.ADMINISTRATEUR, "203.0.113.43");
        String update = """
                {
                  "reason":"resserrer l'OCR",
                  "identity":{"ocr_review_at":0.72,"liveness_pass_at":0.80,"face_match_fail_at":0.75,"face_match_pass_at":0.90,"link_ttl_seconds":3600,"max_capture_attempts":3,"max_liveness_attempts":3},
                  "authentication":{"approval_floor":0.910,"review_floor":0.800,"liveness_pass":0.800,"liveness_disableable":false},
                  "aml":{"review_default":0.700,"confirm_default":0.950,"confirm_floor":0.900,"sanction_required":true}
                }
                """;
        mockMvc.perform(put("/v1/admin/references/floors")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(update))
                .andExpect(status().isOk());
        mockMvc.perform(get("/v1/admin/references/floors").cookie(admin))
                .andExpect(jsonPath("$.identity.ocr_review_at.default").value(org.hamcrest.Matchers.closeTo(0.72, 0.001)))
                .andExpect(jsonPath("$.authentication.approval_floor").value(org.hamcrest.Matchers.closeTo(0.91, 0.001)));

        mockMvc.perform(put("/v1/admin/references/floors")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(update.replace("0.72", "0.99")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/v1/admin/references/floors").cookie(admin))
                .andExpect(jsonPath("$.identity.ocr_review_at.default").value(org.hamcrest.Matchers.closeTo(0.72, 0.001)));
        mockMvc.perform(post("/v1/admin/references/floors").cookie(admin)).andExpect(status().isMethodNotAllowed());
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
