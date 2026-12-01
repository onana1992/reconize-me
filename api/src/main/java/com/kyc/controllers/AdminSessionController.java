package com.kyc.controllers;

import com.kyc.dto.account.LoginRequest;
import com.kyc.dto.admin.StaffAuditListResponse;
import com.kyc.dto.admin.StaffMeResponse;
import com.kyc.security.CurrentStaff;
import com.kyc.security.StaffPrincipal;
import com.kyc.services.AuthRateLimiter;
import com.kyc.services.StaffAuditService;
import com.kyc.services.StaffAuthService;
import com.kyc.services.StaffSessionService;
import com.kyc.web.ApiException;
import com.kyc.web.ClientIps;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin")
@Tag(name = "Admin")
public class AdminSessionController {

    private final StaffAuthService staffAuth;
    private final StaffSessionService sessions;
    private final StaffAuditService audit;
    private final AuthRateLimiter authRateLimiter;

    public AdminSessionController(
            StaffAuthService staffAuth,
            StaffSessionService sessions,
            StaffAuditService audit,
            AuthRateLimiter authRateLimiter) {
        this.staffAuth = staffAuth;
        this.sessions = sessions;
        this.audit = audit;
        this.authRateLimiter = authRateLimiter;
    }

    @PostMapping("/login")
    @Operation(summary = "Ouvrir une session staff")
    public ResponseEntity<Void> login(
            @Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        String ip = ClientIps.from(request);
        authRateLimiter.checkAllowed("admin_login", ip);
        try {
            String raw = staffAuth.login(body.email(), body.password());
            StaffSessionService.write(response, sessions.cookie(raw));
            return ResponseEntity.noContent().build();
        } catch (ApiException ex) {
            authRateLimiter.recordFailure("admin_login", ip);
            throw ex;
        }
    }

    @PostMapping("/logout")
    @Operation(summary = "Fermer la session staff")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        StaffPrincipal principal = CurrentStaff.require();
        audit.record(principal.id(), "staff.logout", "session", null, null, null, Map.of());
        sessions.invalidate(cookie(request));
        StaffSessionService.write(response, sessions.expiredCookie());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/audit")
    @Operation(summary = "Lire le journal staff")
    public StaffAuditListResponse audit(
            @RequestParam(required = false) String cursor, @RequestParam(required = false) Integer limit) {
        CurrentStaff.require();
        return audit.list(cursor, limit);
    }

    @GetMapping("/me")
    @Operation(summary = "Lire le compte staff connecté")
    public StaffMeResponse me() {
        StaffPrincipal principal = CurrentStaff.require();
        return new StaffMeResponse(principal.email(), principal.role());
    }

    private static String cookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (var cookie : request.getCookies()) {
            if (StaffSessionService.COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
