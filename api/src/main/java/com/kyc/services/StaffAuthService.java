package com.kyc.services;

import com.kyc.entities.StaffUser;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.web.ApiException;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffAuthService {

    private static final Logger log = LoggerFactory.getLogger(StaffAuthService.class);
    private static final String INVALID_CREDENTIALS = "Invalid credentials";

    private final StaffUserRepository users;
    private final StaffSessionService sessions;
    private final StaffAuditService audit;
    private final PasswordEncoder passwordEncoder;

    public StaffAuthService(
            StaffUserRepository users,
            StaffSessionService sessions,
            StaffAuditService audit,
            PasswordEncoder passwordEncoder) {
        this.users = users;
        this.sessions = sessions;
        this.audit = audit;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public String login(String email, String password) {
        StaffUser user = users.findByEmail(normalize(email)).orElse(null);
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash()) || !user.isActive()) {
            log.info("staff.login_failed");
            throw ApiException.unauthorized("invalid_credentials", INVALID_CREDENTIALS);
        }
        String raw = sessions.create(user, Instant.now());
        audit.record(user.getId(), "staff.login", "session", null, null, null, Map.of());
        return raw;
    }

    public static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
