package com.kyc.services;

import com.kyc.config.KycProperties;
import com.kyc.dto.account.LoginResult;
import com.kyc.entities.AuditEvent;
import com.kyc.entities.TwoFactorChallenge;
import com.kyc.entities.User;
import com.kyc.ports.MailPort;
import com.kyc.repositories.AuditEventRepository;
import com.kyc.repositories.MembershipRepository;
import com.kyc.repositories.TwoFactorChallengeRepository;
import com.kyc.repositories.UserRepository;
import com.kyc.web.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TwoFactorService {

    static final Duration CODE_TTL = Duration.ofMinutes(10);
    static final Duration RESEND_WAIT = Duration.ofSeconds(60);
    private static final String INVALID_CREDENTIALS = "Invalid credentials";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final TwoFactorChallengeRepository challenges;
    private final AuditEventRepository auditEventRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailPort mailPort;
    private final KycProperties properties;

    public TwoFactorService(
            UserRepository userRepository,
            MembershipRepository membershipRepository,
            TwoFactorChallengeRepository challenges,
            AuditEventRepository auditEventRepository,
            PasswordEncoder passwordEncoder,
            MailPort mailPort,
            KycProperties properties) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.challenges = challenges;
        this.auditEventRepository = auditEventRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailPort = mailPort;
        this.properties = properties;
    }

    @Transactional
    public LoginResult.Challenge issueLoginChallenge(User user) {
        Instant now = Instant.now();
        Issued issued = openChallenge(user, TwoFactorChallenge.PURPOSE_LOGIN, now);
        return new LoginResult.Challenge(issued.rawToken(), issued.expiresAt());
    }

    @Transactional
    public UUID completeLogin(String rawToken, String code) {
        Instant now = Instant.now();
        TwoFactorChallenge challenge = challenges
                .findByTokenHash(hash(rawToken))
                .orElseThrow(ApiException::invalidOrExpiredToken);
        if (!TwoFactorChallenge.PURPOSE_LOGIN.equals(challenge.getPurpose()) || !challenge.usable(now)) {
            throw ApiException.invalidOrExpiredToken();
        }
        User user = userRepository.findById(challenge.getUserId()).orElseThrow(ApiException::invalidOrExpiredToken);
        if (!codeMatches(challenge, code)) {
            fail(challenge, user, now);
        }
        challenge.consume(now);
        return user.getId();
    }

    @Transactional
    public void resendLogin(String rawToken) {
        Instant now = Instant.now();
        TwoFactorChallenge challenge = challenges
                .findByTokenHash(hash(rawToken))
                .filter(row -> TwoFactorChallenge.PURPOSE_LOGIN.equals(row.getPurpose()) && row.open())
                .orElseThrow(ApiException::invalidOrExpiredToken);
        User user = userRepository.findById(challenge.getUserId()).orElseThrow(ApiException::invalidOrExpiredToken);
        resend(challenge, user, now);
    }

    @Transactional
    public void startEnable(UUID userId, String password) {
        User user = requireUser(userId);
        requirePassword(user, password);
        if (user.isTwoFactorEnabled()) {
            throw ApiException.conflict("two_factor_already_enabled", "Two-factor authentication is already enabled");
        }
        openChallenge(user, TwoFactorChallenge.PURPOSE_ENABLE, Instant.now());
    }

    @Transactional
    public void startDisable(UUID userId, String password) {
        User user = requireUser(userId);
        requirePassword(user, password);
        if (!user.isTwoFactorEnabled()) {
            throw ApiException.conflict("two_factor_not_enabled", "Two-factor authentication is not enabled");
        }
        openChallenge(user, TwoFactorChallenge.PURPOSE_DISABLE, Instant.now());
    }

    @Transactional
    public void resendEnable(UUID userId) {
        resendOpen(userId, TwoFactorChallenge.PURPOSE_ENABLE);
    }

    @Transactional
    public void resendDisable(UUID userId) {
        resendOpen(userId, TwoFactorChallenge.PURPOSE_DISABLE);
    }

    @Transactional
    public void confirmEnable(UUID userId, String code) {
        User user = requireUser(userId);
        if (user.isTwoFactorEnabled()) {
            throw ApiException.conflict("two_factor_already_enabled", "Two-factor authentication is already enabled");
        }
        Instant now = Instant.now();
        TwoFactorChallenge challenge = requireOpen(userId, TwoFactorChallenge.PURPOSE_ENABLE, now);
        if (!codeMatches(challenge, code)) {
            fail(challenge, user, now);
        }
        challenge.consume(now);
        user.enableTwoFactor(now);
        audit(user, "user.two_factor_enabled", now);
    }

    @Transactional
    public void confirmDisable(UUID userId, String code) {
        User user = requireUser(userId);
        if (!user.isTwoFactorEnabled()) {
            throw ApiException.conflict("two_factor_not_enabled", "Two-factor authentication is not enabled");
        }
        Instant now = Instant.now();
        TwoFactorChallenge challenge = requireOpen(userId, TwoFactorChallenge.PURPOSE_DISABLE, now);
        if (!codeMatches(challenge, code)) {
            fail(challenge, user, now);
        }
        challenge.consume(now);
        user.disableTwoFactor();
        audit(user, "user.two_factor_disabled", now);
    }

    @Transactional
    public void consumeOpen(UUID userId) {
        Instant now = Instant.now();
        for (TwoFactorChallenge challenge : challenges.findByUserIdAndConsumedAtIsNull(userId)) {
            challenge.consume(now);
        }
    }

    private void resendOpen(UUID userId, String purpose) {
        User user = requireUser(userId);
        TwoFactorChallenge challenge = challenges
                .findFirstByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(userId, purpose)
                .orElseThrow(ApiException::invalidOrExpiredToken);
        resend(challenge, user, Instant.now());
    }

    private TwoFactorChallenge requireOpen(UUID userId, String purpose, Instant now) {
        return challenges
                .findFirstByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(userId, purpose)
                .filter(row -> row.usable(now))
                .orElseThrow(ApiException::invalidOrExpiredToken);
    }

    private Issued openChallenge(User user, String purpose, Instant now) {
        consumePurpose(user.getId(), purpose, now);
        String rawToken = CryptoTokens.randomHostedToken();
        String code = randomCode();
        Instant expiresAt = now.plus(CODE_TTL);
        challenges.save(new TwoFactorChallenge(
                UUID.randomUUID(), user.getId(), purpose, hash(rawToken), hash(code), expiresAt, now));
        sendCode(user, purpose, code);
        return new Issued(rawToken, expiresAt);
    }

    private void resend(TwoFactorChallenge challenge, User user, Instant now) {
        if (challenge.getLastSentAt().plus(RESEND_WAIT).isAfter(now)) {
            throw ApiException.tooManyRequests();
        }
        String code = randomCode();
        challenge.rotate(hash(code), now.plus(CODE_TTL), now);
        sendCode(user, challenge.getPurpose(), code);
    }

    private void consumePurpose(UUID userId, String purpose, Instant now) {
        for (TwoFactorChallenge existing : challenges.findByUserIdAndPurposeAndConsumedAtIsNull(userId, purpose)) {
            existing.consume(now);
        }
    }

    private void sendCode(User user, String purpose, String code) {
        try {
            mailPort.send(
                    user.getEmail(),
                    user.getId().toString(),
                    "two_factor_code",
                    properties.consoleUrl("/login"),
                    Map.of(
                            "code", code,
                            "purpose_label", purposeLabel(purpose),
                            "ttl_minutes", String.valueOf(CODE_TTL.toMinutes())));
        } catch (RuntimeException e) {
            throw new ApiException(
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "mail_unavailable",
                    "The verification code could not be sent");
        }
    }

    private void fail(TwoFactorChallenge challenge, User user, Instant now) {
        challenge.recordFailure();
        audit(user, "user.two_factor_failed", now);
        if (challenge.locked()) {
            challenge.consume(now);
            throw ApiException.unauthorized("two_factor_locked", "Too many invalid codes");
        }
        throw ApiException.unauthorized("invalid_two_factor_code", "Invalid verification code");
    }

    private boolean codeMatches(TwoFactorChallenge challenge, String code) {
        byte[] expected = challenge.getCodeHash().getBytes(StandardCharsets.US_ASCII);
        byte[] actual = hash(code).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, actual);
    }

    private void requirePassword(User user, String password) {
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ApiException.unauthorized("invalid_credentials", INVALID_CREDENTIALS);
        }
    }

    private User requireUser(UUID userId) {
        return userRepository.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
    }

    private void audit(User user, String action, Instant now) {
        membershipRepository.findByUserId(user.getId()).ifPresent(membership -> auditEventRepository.save(new AuditEvent(
                membership.getOrganizationId(),
                "user",
                user.getId(),
                action,
                "user",
                user.getId(),
                "{}",
                now)));
    }

    private String hash(String raw) {
        return CryptoTokens.sha256HexPeppered(properties.ipHashPepper(), raw);
    }

    private static String randomCode() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    private static String purposeLabel(String purpose) {
        return switch (purpose) {
            case TwoFactorChallenge.PURPOSE_ENABLE -> "activer l’authentification à deux facteurs";
            case TwoFactorChallenge.PURPOSE_DISABLE -> "désactiver l’authentification à deux facteurs";
            default -> "vous connecter à la console";
        };
    }

    private record Issued(String rawToken, Instant expiresAt) {}
}
