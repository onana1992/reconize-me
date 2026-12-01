package com.kyc.services;

import com.kyc.config.KycProperties;
import com.kyc.dto.admin.StaffInvitePreviewResponse;
import com.kyc.dto.admin.StaffTeamResponse;
import com.kyc.entities.StaffInvite;
import com.kyc.entities.StaffSession;
import com.kyc.entities.StaffUser;
import com.kyc.mail.MailMessage;
import com.kyc.ports.MailPort;
import com.kyc.repositories.StaffInviteRepository;
import com.kyc.repositories.StaffSessionRepository;
import com.kyc.repositories.StaffUserRepository;
import com.kyc.security.StaffPrincipal;
import com.kyc.security.StaffRole;
import com.kyc.security.StaffStatus;
import com.kyc.web.ApiException;
import com.kyc.web.ErrorDetail;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffTeamService {

    static final Duration INVITE_TTL = Duration.ofDays(7);

    private final StaffUserRepository users;
    private final StaffInviteRepository invites;
    private final StaffSessionRepository sessions;
    private final StaffAuditService audit;
    private final StaffSessionService staffSessions;
    private final PasswordEncoder passwordEncoder;
    private final MailPort mail;
    private final KycProperties properties;

    public StaffTeamService(
            StaffUserRepository users,
            StaffInviteRepository invites,
            StaffSessionRepository sessions,
            StaffAuditService audit,
            StaffSessionService staffSessions,
            PasswordEncoder passwordEncoder,
            MailPort mail,
            KycProperties properties) {
        this.users = users;
        this.invites = invites;
        this.sessions = sessions;
        this.audit = audit;
        this.staffSessions = staffSessions;
        this.passwordEncoder = passwordEncoder;
        this.mail = mail;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public StaffTeamResponse list() {
        Map<UUID, Instant> lastSeen = new java.util.HashMap<>();
        for (StaffSession session : sessions.findAll()) {
            lastSeen.merge(session.getStaffUserId(), session.getLastSeenAt(), (left, right) -> left.isAfter(right) ? left : right);
        }
        List<StaffTeamResponse.Member> members = users.findAll().stream()
                .sorted(Comparator.comparing(StaffUser::getCreatedAt))
                .map(user -> new StaffTeamResponse.Member(
                        user.getId(),
                        user.getEmail(),
                        user.getRole().value(),
                        user.getStatus().value(),
                        lastSeen.get(user.getId()),
                        user.getCreatedAt()))
                .toList();
        Instant now = Instant.now();
        List<StaffTeamResponse.Invite> open = invites.findByAcceptedAtIsNullOrderByCreatedAtAsc().stream()
                .filter(invite -> invite.pending(now))
                .map(invite -> new StaffTeamResponse.Invite(
                        invite.getId(), invite.getEmail(), invite.getRole(), invite.getExpiresAt()))
                .toList();
        return new StaffTeamResponse(members, open);
    }

    @Transactional
    public void invite(StaffPrincipal actor, String email, String roleRaw) {
        StaffRole role = parseRole(roleRaw);
        String normalized = StaffAuthService.normalize(email);
        if (users.findByEmail(normalized).isPresent()) {
            throw ApiException.conflict("already_member", "A staff account already exists for this email");
        }
        Instant now = Instant.now();
        String raw = CryptoTokens.randomHostedToken();
        String hash = hash(raw);
        StaffInvite invite = invites.findByPendingKey(normalized).orElse(null);
        if (invite == null) {
            invite = invites.save(new StaffInvite(
                    UUID.randomUUID(), normalized, role.value(), hash, now.plus(INVITE_TTL), now, actor.id()));
        } else {
            invite.rotate(hash, now.plus(INVITE_TTL), role.value());
        }
        invites.flush();
        audit.record(
                actor.id(),
                "staff.invited",
                "staff_invite",
                invite.getId().toString(),
                null,
                null,
                Map.of("email", normalized, "role", role.value()));
        mail.send(
                normalized,
                "staff-invite:" + invite.getId(),
                MailMessage.STAFF_INVITE.template(),
                properties.adminUrl("/invite?token=" + raw));
    }

    @Transactional(readOnly = true)
    public StaffInvitePreviewResponse preview(String token) {
        StaffInvite invite = openInvite(token, Instant.now());
        return new StaffInvitePreviewResponse(invite.getEmail(), invite.getRole(), invite.getExpiresAt());
    }

    @Transactional
    public String accept(String token, String password) {
        Instant now = Instant.now();
        StaffInvite invite = openInvite(token, now);
        if (users.findByEmail(invite.getEmail()).isPresent()) {
            throw ApiException.conflict("already_member", "A staff account already exists for this email");
        }
        StaffUser user = users.save(new StaffUser(
                UUID.randomUUID(),
                invite.getEmail(),
                passwordEncoder.encode(password),
                StaffRole.parse(invite.getRole()),
                StaffStatus.ACTIVE,
                now));
        String role = invite.getRole();
        invite.accept(now, hash(CryptoTokens.randomHostedToken()));
        users.flush();
        audit.record(
                user.getId(),
                "staff.invite_accepted",
                "staff_invite",
                invite.getId().toString(),
                null,
                null,
                Map.of("role", role));
        return staffSessions.create(user, now);
    }

    @Transactional
    public void remove(StaffPrincipal actor, UUID targetId) {
        StaffUser target = requireActive(targetId);
        if (lastAdministrator(target)) {
            throw ApiException.conflict(
                    "last_administrator", "The last administrator cannot be removed or demoted");
        }
        audit.record(
                actor.id(),
                "staff.removed",
                "staff_user",
                target.getId().toString(),
                null,
                null,
                Map.of("email", target.getEmail()));
        target.disable();
        sessions.deleteByStaffUserId(target.getId());
        sessions.flush();
    }

    @Transactional
    public void changeRole(StaffPrincipal actor, UUID targetId, String roleRaw) {
        StaffRole role = parseRole(roleRaw);
        StaffUser target = requireActive(targetId);
        if (target.getRole() == role) {
            return;
        }
        if (lastAdministrator(target)) {
            throw ApiException.conflict(
                    "last_administrator", "The last administrator cannot be removed or demoted");
        }
        audit.record(
                actor.id(),
                "staff.role_changed",
                "staff_user",
                target.getId().toString(),
                null,
                null,
                Map.of("email", target.getEmail(), "role", role.value()));
        target.setRole(role);
        sessions.deleteByStaffUserId(target.getId());
        sessions.flush();
    }

    private StaffUser requireActive(UUID targetId) {
        StaffUser target = users.findById(targetId).orElseThrow(() -> ApiException.notFound("Staff account not found"));
        if (!target.isActive()) {
            throw ApiException.conflict("not_active", "Staff account is not active");
        }
        return target;
    }

    private boolean lastAdministrator(StaffUser target) {
        return target.getRole() == StaffRole.ADMINISTRATEUR
                && users.countByRoleAndStatus(StaffRole.ADMINISTRATEUR, StaffStatus.ACTIVE) <= 1;
    }

    private StaffInvite openInvite(String token, Instant now) {
        if (token == null || token.isBlank()) {
            throw ApiException.invalidOrExpiredToken();
        }
        return invites.findByTokenHash(hash(token))
                .filter(invite -> invite.pending(now))
                .orElseThrow(ApiException::invalidOrExpiredToken);
    }

    private String hash(String raw) {
        return CryptoTokens.sha256HexPeppered(properties.ipHashPepper(), raw);
    }

    private static StaffRole parseRole(String raw) {
        try {
            return StaffRole.parse(raw);
        } catch (IllegalArgumentException ex) {
            throw ApiException.validation("Invalid role", List.of(new ErrorDetail("role", "invalid")));
        }
    }
}
