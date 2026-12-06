package com.kyc.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.config.KycProperties;
import com.kyc.dto.idv.DeviceSheetRequest;
import com.kyc.entities.Verification;
import com.kyc.entities.VerificationDeviceCheck;
import com.kyc.entities.VerificationSignal;
import com.kyc.enums.SignalOutcome;
import com.kyc.enums.VerificationDecision;
import com.kyc.repositories.VerificationDeviceCheckRepository;
import com.kyc.repositories.VerificationSignalRepository;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeviceRiskService {

    public static final String RULES_VERSION = "device-1";
    static final int WINDOW_MIN = 3600;
    static final int WINDOW_MAX = 604_800;
    static final int DEVICE_MIN = 2;
    static final int DEVICE_MAX = 50;
    static final int IP_MIN = 2;
    static final int IP_MAX = 100;
    static final int ACCOUNT_MIN = 2;
    static final int ACCOUNT_MAX = 50;
    static final int WINDOW_DEFAULT = 86_400;
    static final int DEVICE_DEFAULT = 3;
    static final int IP_DEFAULT = 5;
    static final int ACCOUNT_DEFAULT = 3;

    private static final Set<String> BROWSERS = Set.of("chrome", "safari", "firefox", "edge", "other");
    private static final Set<String> SYSTEMS = Set.of("ios", "android", "windows", "macos", "linux", "other");
    private static final List<String> VIRTUAL = List.of(
            "obs", "manycam", "snap camera", "xsplit", "droidcam", "iriun", "epoccam", "ndi", "virtual camera");
    private static final List<String> SHEET_CODES = List.of(
            "device_fingerprint",
            "device_automation",
            "velocity_device",
            "velocity_ip",
            "velocity_account",
            "ip_vpn",
            "ip_proxy",
            "ip_tor",
            "ip_hosting",
            "ip_reputation");
    private static final List<String> REVIEW_PRIORITY = List.of(
            "geo_mismatch",
            "velocity_device",
            "velocity_ip",
            "velocity_account",
            "ip_vpn",
            "ip_proxy",
            "ip_hosting");

    private final VerificationDeviceCheckRepository checks;
    private final VerificationSignalRepository signals;
    private final IdvPolicyService policies;
    private final KycProperties properties;
    private final ObjectMapper objectMapper;

    public DeviceRiskService(
            VerificationDeviceCheckRepository checks,
            VerificationSignalRepository signals,
            IdvPolicyService policies,
            KycProperties properties,
            ObjectMapper objectMapper) {
        this.checks = checks;
        this.signals = signals;
        this.policies = policies;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public record Outcome(boolean declined, String reasonCode) {}

    @Transactional
    public Outcome record(Verification verification, DeviceSheetRequest sheet, String ip, Instant now) {
        VerificationDeviceCheck existing = checks.findById(verification.getId()).orElse(null);
        if (existing != null && "declined".equals(existing.getEffect())) {
            throw ApiException.conflict("invalid_status", "Device check declined");
        }
        Sheet canonical = canonicalize(sheet);
        IdvPolicyService.Applied applied = policies.applied(verification.getPolicyId());
        String ipHash = ip == null || ip.isBlank() ? null : CryptoTokens.sha256HexPeppered(properties.ipHashPepper(), ip);
        String accountHash = accountHash(verification);
        VerificationDeviceCheck row = existing;
        if (row == null) {
            row = new VerificationDeviceCheck(
                    verification.getId(),
                    verification.getOrganizationId(),
                    canonical.hash(),
                    ipHash,
                    accountHash,
                    canonical.installationHash(),
                    "pass",
                    null,
                    now);
            checks.saveAndFlush(row);
        } else {
            row.rewrite(canonical.hash(), ipHash, accountHash, canonical.installationHash(), "pass", null);
            checks.saveAndFlush(row);
        }
        List<SignalDraft> drafts = new ArrayList<>();
        drafts.add(new SignalDraft("device_fingerprint", SignalOutcome.PASS, null));
        boolean automation = canonical.automated();
        drafts.add(new SignalDraft(
                "device_automation", automation ? SignalOutcome.FAIL : SignalOutcome.PASS, null));
        boolean deviceFast = over(deviceCount(verification, canonical, now, applied.velocityWindowSeconds()), applied.velocityDeviceMax());
        drafts.add(new SignalDraft("velocity_device", deviceFast ? SignalOutcome.FAIL : SignalOutcome.PASS, null));
        if (ipHash == null) {
            drafts.add(new SignalDraft("velocity_ip", SignalOutcome.UNAVAILABLE, null));
        } else {
            boolean ipFast = over(
                    checks.countByOrganizationIdAndIpHashAndCreatedAtGreaterThanEqual(
                            verification.getOrganizationId(), ipHash, since(now, applied.velocityWindowSeconds())),
                    applied.velocityIpMax());
            drafts.add(new SignalDraft("velocity_ip", ipFast ? SignalOutcome.FAIL : SignalOutcome.PASS, null));
        }
        if (accountHash != null) {
            boolean accountFast = over(
                    checks.countByOrganizationIdAndAccountHashAndCreatedAtGreaterThanEqual(
                            verification.getOrganizationId(), accountHash, since(now, applied.velocityWindowSeconds())),
                    applied.velocityAccountMax());
            drafts.add(new SignalDraft(
                    "velocity_account", accountFast ? SignalOutcome.FAIL : SignalOutcome.PASS, null));
        }
        for (String code : List.of("ip_vpn", "ip_proxy", "ip_tor", "ip_hosting", "ip_reputation")) {
            drafts.add(new SignalDraft(code, SignalOutcome.UNAVAILABLE, null));
        }
        String effect = "pass";
        String reason = null;
        if (automation) {
            effect = "declined";
            reason = "device_automation";
        } else {
            reason = reviewReason(drafts);
            if (reason != null) {
                effect = "review";
            }
        }
        SignalOutcome virtual = virtualOutcome(verification.getId());
        if (virtual == SignalOutcome.FAIL) {
            effect = "declined";
            reason = "virtual_camera";
        }
        row.rewrite(canonical.hash(), ipHash, accountHash, canonical.installationHash(), effect, reason);
        checks.save(row);
        replaceSignals(verification.getId(), SHEET_CODES, drafts, now);
        return new Outcome("declined".equals(effect), "declined".equals(effect) ? reason : null);
    }

    @Transactional
    public Outcome camera(Verification verification, List<String> labels, Instant now) {
        VerificationDeviceCheck row = checks
                .findById(verification.getId())
                .orElseThrow(() -> ApiException.conflict("invalid_status", "Device check is required"));
        if ("declined".equals(row.getEffect())) {
            throw ApiException.conflict("invalid_status", "Device check declined");
        }
        List<String> names = labels == null ? List.of() : labels;
        boolean any = false;
        boolean suspect = false;
        for (String label : names) {
            if (label == null || label.isBlank()) {
                continue;
            }
            any = true;
            if (suspect(label)) {
                suspect = true;
            }
        }
        SignalOutcome outcome = !any ? SignalOutcome.UNAVAILABLE : suspect ? SignalOutcome.FAIL : SignalOutcome.PASS;
        replaceSignals(
                verification.getId(),
                List.of("virtual_camera"),
                List.of(new SignalDraft("virtual_camera", outcome, null)),
                now);
        if (outcome == SignalOutcome.FAIL) {
            row.rewrite(
                    row.getFingerprintHash(),
                    row.getIpHash(),
                    row.getAccountHash(),
                    row.getInstallationHash(),
                    "declined",
                    "virtual_camera");
            checks.save(row);
            return new Outcome(true, "virtual_camera");
        }
        return new Outcome(false, null);
    }

    public void requireReady(Verification verification) {
        VerificationDeviceCheck row = checks
                .findById(verification.getId())
                .orElseThrow(() -> ApiException.conflict("invalid_status", "Device check is required"));
        if ("declined".equals(row.getEffect())) {
            throw ApiException.conflict("invalid_status", "Device check declined");
        }
    }

    public void fold(Verification verification, Instant now) {
        VerificationDeviceCheck row = checks.findById(verification.getId()).orElse(null);
        if (row == null || !"review".equals(row.getEffect()) || row.getReasonCode() == null) {
            return;
        }
        if (verification.getDecision() == null) {
            return;
        }
        List<String> reasons = readReasons(verification.getDecisionReasons());
        String code = row.getReasonCode();
        if (verification.getDecision() == VerificationDecision.APPROVED) {
            reasons.remove(code);
            reasons.add(0, code);
            verification.reviseDecision(VerificationDecision.REVIEW, writeReasons(reasons), now);
            return;
        }
        if (!reasons.contains(code)) {
            reasons.add(code);
            verification.reviseDecision(verification.getDecision(), writeReasons(reasons), now);
        }
    }

    private SignalOutcome virtualOutcome(UUID verificationId) {
        return signals.findByVerificationIdOrderByCreatedAtAsc(verificationId).stream()
                .filter(signal -> "virtual_camera".equals(signal.getCode()))
                .map(VerificationSignal::getOutcome)
                .findFirst()
                .orElse(null);
    }

    private void replaceSignals(UUID verificationId, List<String> codes, List<SignalDraft> drafts, Instant now) {
        signals.deleteByVerificationIdAndCodeIn(verificationId, codes);
        signals.flush();
        for (SignalDraft draft : drafts) {
            signals.save(new VerificationSignal(
                    UUID.randomUUID(), verificationId, draft.code(), draft.outcome(), draft.score(), now));
        }
    }

    private String accountHash(Verification verification) {
        String external = verification.getExternalId() == null ? "" : verification.getExternalId().trim();
        if (!external.isEmpty()) {
            return CryptoTokens.sha256HexPeppered(properties.ipHashPepper(), external);
        }
        String email = verification.getApplicantEmail() == null ? "" : verification.getApplicantEmail().trim();
        if (email.isEmpty()) {
            return null;
        }
        return CryptoTokens.sha256HexPeppered(properties.ipHashPepper(), email.toLowerCase(Locale.ROOT));
    }

    private long deviceCount(Verification verification, Sheet canonical, Instant now, int windowSeconds) {
        Instant since = since(now, windowSeconds);
        if (canonical.installationHash() == null) {
            return checks.countByOrganizationIdAndFingerprintHashAndCreatedAtGreaterThanEqual(
                    verification.getOrganizationId(), canonical.hash(), since);
        }
        return checks.countByOrganizationIdAndInstallationHashAndCreatedAtGreaterThanEqual(
                verification.getOrganizationId(), canonical.installationHash(), since);
    }

    private static Instant since(Instant now, int windowSeconds) {
        int window = windowSeconds < WINDOW_MIN ? WINDOW_DEFAULT : windowSeconds;
        return now.minusSeconds(window);
    }

    private static boolean over(long count, int max) {
        return count > max;
    }

    private static String reviewReason(List<SignalDraft> drafts) {
        Set<String> failed = new LinkedHashSet<>();
        for (SignalDraft draft : drafts) {
            if (draft.outcome() == SignalOutcome.FAIL) {
                failed.add(draft.code());
            }
        }
        for (String code : REVIEW_PRIORITY) {
            if (failed.contains(code)) {
                return code;
            }
        }
        return null;
    }

    private static boolean suspect(String label) {
        String lower = label.toLowerCase(Locale.ROOT);
        for (String fragment : VIRTUAL) {
            if (lower.contains(fragment)) {
                return true;
            }
        }
        return false;
    }

    private List<String> readReasons(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<String> parsed = objectMapper.readValue(json, new TypeReference<>() {});
            return new ArrayList<>(parsed);
        } catch (JsonProcessingException e) {
            return new ArrayList<>();
        }
    }

    private String writeReasons(List<String> reasons) {
        try {
            return objectMapper.writeValueAsString(reasons);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    private Sheet canonicalize(DeviceSheetRequest sheet) {
        List<ErrorDetail> errors = new ArrayList<>();
        if (sheet == null) {
            throw ApiException.validation("Device sheet is required", List.of(new ErrorDetail("body", "required")));
        }
        String browser = token(sheet.browser(), "browser", 1, 64, BROWSERS, errors);
        String version = version(sheet.browserVersion(), errors);
        String os = token(sheet.os(), "os", 1, 32, SYSTEMS, errors);
        String language = language(sheet.language(), errors);
        String timezone = bounded(sheet.timezone(), "timezone", 1, 64, errors);
        int width = integer(sheet.screenWidth(), "screen_width", 0, 10_000, errors);
        int height = integer(sheet.screenHeight(), "screen_height", 0, 10_000, errors);
        Double ratio = ratio(sheet.pixelRatio(), errors);
        if (sheet.touch() == null) {
            errors.add(new ErrorDetail("touch", "invalid"));
        }
        int cores = integer(sheet.hardwareConcurrency(), "hardware_concurrency", 0, 256, errors);
        int memory = integer(sheet.deviceMemoryGb(), "device_memory_gb", 0, 64, errors);
        String renderer = sheet.webglRenderer() == null ? "" : trim(sheet.webglRenderer(), 128);
        int cameras = integer(sheet.cameraCount(), "camera_count", 0, 16, errors);
        String installationHash = installationHash(sheet.installationId(), errors);
        if (!errors.isEmpty()) {
            throw ApiException.validation("Device sheet is invalid", errors);
        }
        boolean touch = Boolean.TRUE.equals(sheet.touch());
        boolean webdriver = Boolean.TRUE.equals(sheet.webdriver());
        boolean headless = Boolean.TRUE.equals(sheet.headless());
        String canonical = "{"
                + "\"browser\":" + quote(browser)
                + ",\"browser_version\":" + quote(version)
                + ",\"os\":" + quote(os)
                + ",\"language\":" + quote(language)
                + ",\"timezone\":" + quote(timezone)
                + ",\"screen_width\":" + width
                + ",\"screen_height\":" + height
                + ",\"pixel_ratio\":" + String.format(Locale.ROOT, "%.2f", ratio)
                + ",\"touch\":" + touch
                + ",\"hardware_concurrency\":" + cores
                + ",\"device_memory_gb\":" + memory
                + ",\"webgl_renderer\":" + quote(renderer)
                + ",\"camera_count\":" + cameras
                + "}";
        boolean automated = webdriver
                || headless
                || width == 0
                || height == 0
                || (("ios".equals(os) || "android".equals(os)) && renderer.isEmpty());
        return new Sheet(CryptoTokens.sha256Hex(canonical), installationHash, automated);
    }

    private String installationHash(String raw, List<ErrorDetail> errors) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (!value.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
            errors.add(new ErrorDetail("installation_id", "invalid"));
            return null;
        }
        return CryptoTokens.sha256HexPeppered(properties.ipHashPepper(), value);
    }

    private static String token(String raw, String field, int min, int max, Set<String> allowed, List<ErrorDetail> errors) {
        String value = raw == null ? "" : trim(raw.toLowerCase(Locale.ROOT), max);
        if (value.length() < min || !allowed.contains(value)) {
            errors.add(new ErrorDetail(field, "invalid"));
        }
        return value;
    }

    private static String version(String raw, List<ErrorDetail> errors) {
        String value = raw == null ? "" : trim(raw, 32);
        if (!value.matches("[0-9]+(\\.[0-9]+)*")) {
            errors.add(new ErrorDetail("browser_version", "invalid"));
        }
        return value;
    }

    private static String language(String raw, List<ErrorDetail> errors) {
        String value = raw == null ? "" : trim(raw.toLowerCase(Locale.ROOT), 16);
        if (value.length() < 2 || !value.matches("[a-z0-9-]+")) {
            errors.add(new ErrorDetail("language", "invalid"));
        }
        return value;
    }

    private static String bounded(String raw, String field, int min, int max, List<ErrorDetail> errors) {
        String value = raw == null ? "" : trim(raw, max);
        if (value.length() < min) {
            errors.add(new ErrorDetail(field, "invalid"));
        }
        return value;
    }

    private static int integer(Integer raw, String field, int min, int max, List<ErrorDetail> errors) {
        if (raw == null || raw < min || raw > max) {
            errors.add(new ErrorDetail(field, "invalid"));
            return min;
        }
        return raw;
    }

    private static Double ratio(Double raw, List<ErrorDetail> errors) {
        if (raw == null || !Double.isFinite(raw) || raw < 0 || raw > 10) {
            errors.add(new ErrorDetail("pixel_ratio", "invalid"));
            return 0.0;
        }
        return Math.round(raw * 100.0) / 100.0;
    }

    private static String trim(String value, int max) {
        String trimmed = value.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }

    private static String quote(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.append('"').toString();
    }

    private record Sheet(String hash, String installationHash, boolean automated) {}

    private record SignalDraft(String code, SignalOutcome outcome, Double score) {}
}
