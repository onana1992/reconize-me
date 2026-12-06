package com.kyc.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "kyc")
public record KycProperties(
        @DefaultValue("http://localhost:3000") String publicConsoleBaseUrl,
        @DefaultValue("http://localhost:3001") String publicFlowBaseUrl,
        @DefaultValue("3600") int hostedUrlTtlSeconds,
        @DefaultValue("consent-v2") String consentTextVersion,
        @DefaultValue("auth-consent-1") String authenticationConsentTextVersion,
        @DefaultValue("24") int idempotencyTtlHours,
        @DefaultValue("./data/media") String objectStorageRoot,
        @DefaultValue("local-dev-pepper") String ipHashPepper,
        @DefaultValue("false") boolean sessionCookieSecure,
        @DefaultValue("5") int authRateLimit,
        @DefaultValue("15") int authRateWindowMinutes,
        @DefaultValue Mail mail,
        @DefaultValue Billing billing,
        @DefaultValue Stripe stripe,
        @DefaultValue Aws aws,
        @DefaultValue DocumentIa documentIa,
        @DefaultValue Authenticity authenticity,
        @DefaultValue OpenSanctions opensanctions,
        @DefaultValue AuditRetention audit,
        @DefaultValue Admin admin) {

    public record Mail(
            @DefaultValue("log") String mode,
            @DefaultValue("Recogniz-Me <noreply@localhost>") String fromAddress,
            @DefaultValue("") String emailRedirectTo) {

        public String redirectTo() {
            return emailRedirectTo == null ? "" : emailRedirectTo.trim();
        }
    }

    public record Billing(
            @DefaultValue("usd") String currency,
            @DefaultValue("80") long identityAmountMinor,
            @DefaultValue("130") long identityScreeningAmountMinor,
            @DefaultValue("50") long amlAmountMinor,
            @DefaultValue("10") long authenticationAmountMinor) {

        public static final java.util.List<Long> PACKS = java.util.List.of(5000L, 10000L, 25000L, 50000L);

        public java.util.List<Long> packs() {
            return PACKS;
        }

        public boolean isAllowedPack(long packMinor) {
            return PACKS.contains(packMinor);
        }
    }

    public record Stripe(
            @DefaultValue("log") String mode,
            @DefaultValue("") String secretKey,
            @DefaultValue("whsec_test") String webhookSecret) {

        public boolean usesLiveApi() {
            return "stripe".equalsIgnoreCase(mode);
        }
    }

    public record Aws(
            @DefaultValue("false") boolean enabled,
            @DefaultValue("us-east-1") String region,
            @DefaultValue S3 s3,
            @DefaultValue Textract textract,
            @DefaultValue Rekognition rekognition) {

        public record S3(
                @DefaultValue("false") boolean enabled,
                @DefaultValue("") String bucket,
                @DefaultValue("") String keyPrefix,
                @DefaultValue("") String accessKeyId,
                @DefaultValue("") String secretAccessKey,
                @DefaultValue("") String region) {}

        public record Textract(
                @DefaultValue("") String accessKeyId,
                @DefaultValue("") String secretAccessKey,
                @DefaultValue("") String region) {}

        public record Rekognition(
                @DefaultValue("") String accessKeyId,
                @DefaultValue("") String secretAccessKey,
                @DefaultValue("") String region) {}
    }

    public record DocumentIa(@DefaultValue("false") boolean labEnabled) {}

    public record Authenticity(@DefaultValue("false") boolean labEnabled) {}

    public record AuditRetention(@DefaultValue("12") int retentionMonths) {}

    public record Admin(
            @DefaultValue("") String bootstrapEmail,
            @DefaultValue("") String bootstrapPasswordHash,
            @DefaultValue("http://localhost:3003") String publicBaseUrl) {}

    public record OpenSanctions(@DefaultValue("false") boolean enabled, @DefaultValue("") String apiKey) {

        public boolean inService() {
            return enabled && apiKey != null && !apiKey.isBlank();
        }
    }

    public String consoleUrl(String path) {
        return join(publicConsoleBaseUrl, path);
    }

    public String adminUrl(String path) {
        return join(admin.publicBaseUrl(), path);
    }

    public String hostedUrl(String token) {
        return join(publicFlowBaseUrl, "/flow/" + token);
    }

    private static String join(String baseUrl, String path) {
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        return path.startsWith("/") ? base + path : base + "/" + path;
    }
}

