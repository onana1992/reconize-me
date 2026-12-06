package com.kyc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kyc.enums.IntegrationMode;
import com.kyc.enums.ProductCode;
import com.kyc.entities.ApiKey;
import com.kyc.entities.CreditAccount;
import com.kyc.entities.Integration;
import com.kyc.entities.Organization;
import com.kyc.repositories.ApiKeyRepository;
import com.kyc.repositories.CreditAccountRepository;
import com.kyc.repositories.IntegrationRepository;
import com.kyc.repositories.OrganizationRepository;
import com.kyc.services.ApiKeyAuthenticator;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;
import javax.imageio.ImageIO;
import jakarta.servlet.http.Cookie;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

final class IdvSupport {

    static final ObjectMapper JSON = new ObjectMapper();

    private IdvSupport() {}

    static String seedBearer(
            OrganizationRepository organizations,
            IntegrationRepository integrations,
            ApiKeyRepository keys,
            PasswordEncoder encoder,
            String rawKey,
            String orgName,
            String slug) {
        Instant now = Instant.parse("2026-09-10T12:00:00Z");
        UUID organizationId = UUID.randomUUID();
        UUID integrationId = UUID.randomUUID();
        organizations.save(new Organization(organizationId, orgName, slug, now));
        integrations.save(new Integration(
                integrationId,
                organizationId,
                ProductCode.IDENTITY,
                IntegrationMode.TEST,
                "Test",
                now));
        keys.save(new ApiKey(
                UUID.randomUUID(),
                organizationId,
                integrationId,
                rawKey.substring(0, ApiKeyAuthenticator.PREFIX_LENGTH),
                encoder.encode(rawKey),
                now));
        return rawKey;
    }

    static UUID seedLive(
            OrganizationRepository organizations,
            IntegrationRepository integrations,
            ApiKeyRepository keys,
            CreditAccountRepository credits,
            PasswordEncoder encoder,
            String rawKey,
            String orgName,
            String slug) {
        Instant now = Instant.parse("2026-09-10T12:00:00Z");
        UUID organizationId = UUID.randomUUID();
        UUID integrationId = UUID.randomUUID();
        organizations.save(new Organization(organizationId, orgName, slug, now));
        integrations.save(new Integration(
                integrationId, organizationId, ProductCode.IDENTITY, IntegrationMode.LIVE, "Production", now));
        keys.save(new ApiKey(
                UUID.randomUUID(),
                organizationId,
                integrationId,
                rawKey.substring(0, ApiKeyAuthenticator.PREFIX_LENGTH),
                encoder.encode(rawKey),
                now));
        credits.save(new CreditAccount(organizationId, "usd", 5000, now));
        return organizationId;
    }

    static JsonNode create(MockMvc mockMvc, String rawKey, String body) throws Exception {
        MvcResult result = mockMvc.perform(post("/v1/verifications")
                        .header("Authorization", "Bearer " + rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body == null ? "{}" : body))
                .andExpect(status().isCreated())
                .andReturn();
        return JSON.readTree(result.getResponse().getContentAsString());
    }

    static JsonNode createConsole(MockMvc mockMvc, Cookie cookie, String body) throws Exception {
        ObjectNode payload = (ObjectNode) JSON.readTree(body == null || body.isBlank() ? "{}" : body);
        if (!payload.hasNonNull("integration_id")) {
            payload.put("integration_id", ensureConsoleIntegration(mockMvc, cookie));
        }
        MvcResult result = mockMvc.perform(post("/v1/console/verifications")
                        .cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andReturn();
        return JSON.readTree(result.getResponse().getContentAsString());
    }

    static String ensureConsoleIntegration(MockMvc mockMvc, Cookie cookie) throws Exception {
        MvcResult list = mockMvc.perform(get("/v1/console/integrations").cookie(cookie))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode rows = JSON.readTree(list.getResponse().getContentAsString());
        if (rows.isArray() && rows.size() > 0) {
            return rows.get(0).get("id").asText();
        }
        MvcResult created = mockMvc.perform(post("/v1/console/integrations")
                        .cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"test\",\"name\":\"Test\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return JSON.readTree(created.getResponse().getContentAsString()).get("id").asText();
    }

    static String token(JsonNode created) {
        String url = created.path("hosted_url").asText();
        int slash = url.lastIndexOf('/');
        return url.substring(slash + 1);
    }

    static JsonNode flow(MockMvc mockMvc, String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/v1/flow/" + token)).andExpect(status().isOk()).andReturn();
        return JSON.readTree(result.getResponse().getContentAsString());
    }

    static final String ORDINARY_DEVICE = """
            {"browser":"chrome","browser_version":"120","os":"windows","language":"fr-ca","timezone":"America/Toronto","screen_width":1280,"screen_height":800,"pixel_ratio":1,"touch":false,"hardware_concurrency":8,"device_memory_gb":8,"webgl_renderer":"ANGLE","camera_count":0,"webdriver":false,"headless":false}
            """;

    static void acceptConsent(MockMvc mockMvc, String token) throws Exception {
        mockMvc.perform(post("/v1/flow/" + token + "/consent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"accepted\"}"))
                .andExpect(status().isCreated());
        declareDevice(mockMvc, token);
    }

    static void declareDevice(MockMvc mockMvc, String token) throws Exception {
        declareDevice(mockMvc, token, ORDINARY_DEVICE);
    }

    static void declareDevice(MockMvc mockMvc, String token, String body) throws Exception {
        mockMvc.perform(post("/v1/flow/" + token + "/device")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());
    }

    static void putUpload(MockMvc mockMvc, String uploadUrl, String objectKey, byte[] body) throws Exception {
        URI uri = URI.create(uploadUrl);
        String exp = null;
        String sig = null;
        String method = "PUT";
        String query = uri.getQuery();
        if (query != null) {
            for (String pair : query.split("&")) {
                int eq = pair.indexOf('=');
                if (eq < 1) {
                    continue;
                }
                String name = pair.substring(0, eq);
                String value = pair.substring(eq + 1);
                if ("exp".equals(name)) {
                    exp = value;
                } else if ("sig".equals(name)) {
                    sig = value;
                } else if ("method".equals(name)) {
                    method = value;
                }
            }
        }
        mockMvc.perform(put("/v1/objects")
                        .param("key", objectKey)
                        .param("exp", exp)
                        .param("sig", sig)
                        .param("method", method)
                        .contentType(MediaType.IMAGE_JPEG)
                        .content(body))
                .andExpect(status().isNoContent());
    }

    static JsonNode captureDocument(MockMvc mockMvc, String token, byte[] jpeg) throws Exception {
        MvcResult upload = mockMvc.perform(post("/v1/flow/" + token + "/document/uploads"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = JSON.readTree(upload.getResponse().getContentAsString());
        putUpload(mockMvc, body.path("upload_url").asText(), body.path("object_key").asText(), jpeg);
        MvcResult complete = mockMvc.perform(post("/v1/flow/" + token + "/document/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"attempt\":" + body.path("attempt").asInt() + "}"))
                .andExpect(status().isOk())
                .andReturn();
        return JSON.readTree(complete.getResponse().getContentAsString());
    }

    /** Les premiers essais redemandent la photo. Le dernier conserve la décision. */
    static JsonNode captureUntilDecision(MockMvc mockMvc, String token) throws Exception {
        JsonNode done = captureDocument(mockMvc, token, sharpPng());
        for (int attempt = 1; attempt < 5 && "recapture_requested".equals(done.path("status").asText()); attempt++) {
            done = captureDocument(mockMvc, token, sharpPng());
        }
        return done;
    }

    static JsonNode captureDocumentBack(MockMvc mockMvc, String token, byte[] jpeg) throws Exception {
        return captureDocument(mockMvc, token, jpeg);
    }

    static String fixture(String name) throws Exception {
        return new String(
                new org.springframework.core.io.ClassPathResource("document-ia/" + name + ".json")
                        .getInputStream()
                        .readAllBytes(),
                java.nio.charset.StandardCharsets.UTF_8);
    }

    static JsonNode openLiveness(MockMvc mockMvc, String token) throws Exception {
        return openLiveness(mockMvc, token, false);
    }

    static JsonNode openLiveness(MockMvc mockMvc, String token, boolean fresh) throws Exception {
        MvcResult opened = mockMvc.perform(post("/v1/flow/" + token + "/liveness/session")
                        .param("fresh", Boolean.toString(fresh)))
                .andExpect(status().isOk())
                .andReturn();
        return JSON.readTree(opened.getResponse().getContentAsString());
    }

    static JsonNode completeLiveness(MockMvc mockMvc, String token) throws Exception {
        String sessionId = openLiveness(mockMvc, token).path("session_id").asText();
        MvcResult complete = mockMvc.perform(post("/v1/flow/" + token + "/liveness/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"session_id\":\"" + sessionId + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JSON.readTree(complete.getResponse().getContentAsString());
    }

    static JsonNode captureSelfie(MockMvc mockMvc, String token, byte[] jpeg) throws Exception {
        MvcResult upload = mockMvc.perform(post("/v1/flow/" + token + "/selfie/uploads"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = JSON.readTree(upload.getResponse().getContentAsString());
        putUpload(mockMvc, body.path("upload_url").asText(), body.path("object_key").asText(), jpeg);
        MvcResult complete = mockMvc.perform(post("/v1/flow/" + token + "/selfie/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"attempt\":" + body.path("attempt").asInt() + "}"))
                .andExpect(status().isOk())
                .andReturn();
        return JSON.readTree(complete.getResponse().getContentAsString());
    }

    static byte[] jpeg(int size) throws Exception {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, size, size);
        graphics.setColor(Color.DARK_GRAY);
        graphics.fillRect(40, 40, size - 80, size - 80);
        graphics.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", out);
        return out.toByteArray();
    }

    static byte[] goodJpeg() throws Exception {
        return jpeg(800);
    }

    static byte[] sharpPng() throws Exception {
        int width = 800;
        int height = 800;
        int step = Math.max(1, (int) Math.round(Math.min(width, height) / 320.0));
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int sampleWidth = Math.max(1, width / step);
        int sampleHeight = Math.max(1, height / step);
        for (int gy = 0; gy < sampleHeight; gy++) {
            for (int gx = 0; gx < sampleWidth; gx++) {
                image.setRGB(
                        Math.min(width - 1, gx * step),
                        Math.min(height - 1, gy * step),
                        ((gx + gy) % 2 == 0) ? 0x000000 : 0xFFFFFF);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    static byte[] tinyJpeg() throws Exception {
        return jpeg(64);
    }
}
