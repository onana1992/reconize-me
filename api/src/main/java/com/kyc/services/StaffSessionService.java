package com.kyc.services;

import com.kyc.config.KycProperties;
import com.kyc.entities.StaffSession;
import com.kyc.entities.StaffUser;
import com.kyc.repositories.StaffSessionRepository;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.security.StaffPrincipal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffSessionService {

    public static final String COOKIE_NAME = "rm_admin_session";
    public static final Duration TTL = Duration.ofHours(8);
    public static final Duration IDLE = Duration.ofMinutes(30);

    private final StaffSessionRepository sessions;
    private final StaffUserRepository users;
    private final KycProperties properties;

    public StaffSessionService(
            StaffSessionRepository sessions, StaffUserRepository users, KycProperties properties) {
        this.sessions = sessions;
        this.users = users;
        this.properties = properties;
    }

    @Transactional
    public String create(StaffUser user, Instant now) {
        String raw = CryptoTokens.randomHostedToken();
        sessions.save(new StaffSession(hash(raw), user.getId(), now, now.plus(TTL)));
        return raw;
    }

    @Transactional
    public Optional<StaffPrincipal> authenticate(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        Optional<StaffSession> found = sessions.findById(hash(raw));
        if (found.isEmpty()) {
            return Optional.empty();
        }
        StaffSession session = found.get();
        Instant now = Instant.now();
        if (!session.getExpiresAt().isAfter(now) || !session.getLastSeenAt().plus(IDLE).isAfter(now)) {
            drop(session);
            return Optional.empty();
        }
        Optional<StaffUser> user = users.findById(session.getStaffUserId());
        if (user.isEmpty() || !user.get().isActive()) {
            drop(session);
            return Optional.empty();
        }
        session.seenAt(now);
        sessions.flush();
        StaffUser staff = user.get();
        return Optional.of(new StaffPrincipal(staff.getId(), staff.getEmail(), staff.getRole().value()));
    }

    private void drop(StaffSession session) {
        sessions.delete(session);
        sessions.flush();
    }

    @Transactional
    public void invalidate(String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        sessions.deleteById(hash(raw));
    }

    public ResponseCookie cookie(String raw) {
        return ResponseCookie.from(COOKIE_NAME, raw)
                .httpOnly(true)
                .path("/")
                .maxAge(TTL)
                .sameSite("Lax")
                .secure(properties.sessionCookieSecure())
                .build();
    }

    public ResponseCookie expiredCookie() {
        return ResponseCookie.from(COOKIE_NAME, "")
                .httpOnly(true)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .secure(properties.sessionCookieSecure())
                .build();
    }

    public static void write(jakarta.servlet.http.HttpServletResponse response, ResponseCookie cookie) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String hash(String raw) {
        return CryptoTokens.sha256HexPeppered(properties.ipHashPepper(), raw);
    }
}
