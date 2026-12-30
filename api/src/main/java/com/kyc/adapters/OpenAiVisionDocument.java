package com.kyc.adapters;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.ports.ProviderUnavailableException;
import com.kyc.ports.VisionDocumentPort;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Appel vision OpenAI. Le secret reste dans la config ; ni l'image ni le texte lu ne sont journalisés. */
public class OpenAiVisionDocument implements VisionDocumentPort {

    static final String DEFAULT_ENDPOINT = "https://api.openai.com/v1/chat/completions";
    static final String DEFAULT_MODEL = "gpt-6-luna";
    private static final Logger log = LoggerFactory.getLogger(OpenAiVisionDocument.class);
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);
    private static final String SYSTEM_PROMPT = """
            Reply with one JSON object only. Copy this shape. \
            detection is required and is one of NO_DOCUMENT, DOCUMENT_PRESENT, PARTIALLY_VISIBLE, \
            CROPPED, MULTIPLE_DOCUMENTS, TOO_SMALL, UNREADABLE. \
            classification.code is either a code copied from the catalog or UNKNOWN. Use UNKNOWN when the image is not that exact document. Do not pick the closest catalog code. \
            classification.version is only the version value, such as 2024, or null when the code is UNKNOWN. \
            classification.side is required and is FRONT or BACK for a catalog document, or UNKNOWN when the code is UNKNOWN. \
            classification.confidence is required and is a number from 0 to 1. \
            fields is an array. Each item has field, value as a string, confidence as a number from 0 to 1, \
            and source VISUAL_TEXT, MRZ, or VISUAL_AND_MRZ. The field name must be copied from the fields list of the chosen code and side. Do not rename a printed label. Do not compute check digits. \
            Write every date as yyyy-MM-dd. A two-digit year in the past is 19xx, and a year such as 30 is 20xx. \
            When the chosen side lists a field named mrz, copy it as printed lines separated by newlines and keep every <. On a name line a round letter is O, not 0. If the last line is one character short, add one final <. \
            Do not add typography. Another call judges print style after this reading. \
            Example: {"detection":"DOCUMENT_PRESENT","classification":{"code":"QUEBEC_DRIVER_LICENSE","version":"2024","side":"FRONT","confidence":0.9},"fields":[{"field":"lastName","value":"TREMBLAY","confidence":0.9,"source":"VISUAL_TEXT"}]}}""";
    private static final String TYPOGRAPHY_PROMPT = """
            Reply with one JSON object only. Copy this shape. \
            Judge print style only. Do not return field values, classification, or a decision. \
            typography.labels compares the printed field labels of this side with each other. measured is the number of labels you could judge. Ignore bold. A second language in its own repeated style is normal. \
            Each item of typography.labels.deviations has label, severity, and deviation. \
            typography.values has one item for each listed field, except mrz and barcode. Compare the words and characters of its printed value only with each other, never with a label or another field. For example, both words of a two-word surname must share one style. \
            status is coherent, incoherent, unmeasured, or not_applicable. Use not_applicable for a single character, and unmeasured when the print is too small or blurred to judge. When in doubt, do not report a deviation. \
            An incoherent value also has severity slight or strong, word as the position of the differing word starting at 1, and deviation. \
            deviation is one of different_font, different_size, different_weight, different_slant, misaligned, irregular_spacing. Never copy a printed value into typography. \
            Example: {"typography":{"labels":{"status":"coherent","measured":8,"deviations":[]},"values":[{"field":"lastName","status":"coherent"}]}}""";

    private final RestClient client;
    private final ObjectMapper mapper;
    private final String model;
    private final String endpoint;
    private final String apiKey;

    public OpenAiVisionDocument(String apiKey, String model, ObjectMapper mapper) {
        this(apiKey, model, DEFAULT_ENDPOINT, DEFAULT_TIMEOUT, mapper);
    }

    OpenAiVisionDocument(String apiKey, String model, String endpoint, Duration timeout, ObjectMapper mapper) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("kyc.document-ia.openai-api-key is required when provider=openai");
        }
        if (endpoint == null || endpoint.isBlank() || timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("OpenAI endpoint and timeout are required");
        }
        this.apiKey = apiKey;
        this.model = model == null || model.isBlank() ? DEFAULT_MODEL : model;
        this.endpoint = endpoint;
        this.mapper = mapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(timeout);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public String complete(byte[] image, String mediaType, String prompt) {
        return complete(image, mediaType, prompt, "high");
    }

    @Override
    public String complete(byte[] image, String mediaType, String prompt, String detail) {
        return call(image, mediaType, prompt, detail, SYSTEM_PROMPT, 4096);
    }

    @Override
    public String completeTypography(byte[] image, String mediaType, String prompt, String detail) {
        return call(image, mediaType, prompt, detail, TYPOGRAPHY_PROMPT, 1024);
    }

    private String call(
            byte[] image, String mediaType, String prompt, String detail, String system, int maxTokens) {
        if (image == null || image.length == 0 || prompt == null || prompt.isBlank()) {
            throw new ProviderUnavailableException("vision_unavailable");
        }
        byte[] frame = VisionFrame.fit(image);
        if (frame != image) {
            log.info("document-ia vision resized bytes={} prepared={}", image.length, frame.length);
        }
        String type = frame == image ? imageType(mediaType) : "image/jpeg";
        String dataUrl = "data:" + type + ";base64," + Base64.getEncoder().encodeToString(frame);
        try {
            String payload = mapper.writeValueAsString(request(system, prompt, dataUrl, detail, maxTokens));
            String response = client.post()
                    .uri(endpoint)
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .exchange((request, clientResponse) -> {
                        byte[] body = clientResponse.getBody().readAllBytes();
                        if (clientResponse.getStatusCode().isError()) {
                            throw new ProviderUnavailableException(
                                    "openai_http_" + clientResponse.getStatusCode().value());
                        }
                        return new String(body, StandardCharsets.UTF_8);
                    });
            return contentOf(response);
        } catch (ProviderUnavailableException e) {
            throw e;
        } catch (RestClientException | JsonProcessingException e) {
            throw new ProviderUnavailableException("vision_unavailable", e);
        }
    }

    private Map<String, Object> request(String system, String prompt, String dataUrl, String detail, int maxTokens) {
        String chosen = "low".equals(detail) ? "low" : "high";
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", 0);
        body.put("max_completion_tokens", maxTokens);
        body.put("response_format", Map.of("type", "json_object"));
        if (luna(model)) {
            // Luna raisonne par défaut ; none garde temperature=0 et la latence basse.
            body.put("reasoning_effort", "none");
        }
        body.put(
                "messages",
                List.of(
                        Map.of("role", "system", "content", system),
                        Map.of("role", "user", "content", List.of(
                                Map.of("type", "text", "text", prompt),
                                Map.of("type", "image_url", "image_url", Map.of("url", dataUrl, "detail", chosen))))));
        return body;
    }

    private static boolean luna(String model) {
        return model != null && model.startsWith("gpt-6-luna");
    }

    private String contentOf(String response) {
        if (response == null || response.isBlank()) {
            throw new ProviderUnavailableException("vision_unavailable");
        }
        try {
            JsonNode content = mapper.readTree(response).path("choices").path(0).path("message").path("content");
            if (!content.isTextual() || content.asText().isBlank()) {
                throw new ProviderUnavailableException("vision_unavailable");
            }
            return content.asText();
        } catch (ProviderUnavailableException e) {
            throw e;
        } catch (JsonProcessingException e) {
            throw new ProviderUnavailableException("vision_unavailable", e);
        }
    }

    private static String imageType(String mediaType) {
        if (mediaType == null || mediaType.isBlank()) {
            return "image/jpeg";
        }
        String base = mediaType.split(";", 2)[0].trim().toLowerCase();
        return base.startsWith("image/") ? base : "image/jpeg";
    }
}
