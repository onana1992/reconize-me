package com.kyc.controllers;

import com.kyc.dto.admin.AcceptStaffInviteRequest;
import com.kyc.dto.admin.InviteStaffRequest;
import com.kyc.dto.admin.StaffInvitePreviewResponse;
import com.kyc.dto.admin.StaffRoleRequest;
import com.kyc.dto.admin.StaffTeamResponse;
import com.kyc.security.CurrentStaff;
import com.kyc.security.StaffPrincipal;
import com.kyc.services.StaffSessionService;
import com.kyc.services.StaffTeamService;
import com.kyc.web.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin")
@Tag(name = "Admin")
public class AdminTeamController {

    private final StaffTeamService team;
    private final StaffSessionService sessions;

    public AdminTeamController(StaffTeamService team, StaffSessionService sessions) {
        this.team = team;
        this.sessions = sessions;
    }

    @GetMapping("/staff")
    @Operation(summary = "Lire l'équipe staff")
    public StaffTeamResponse list() {
        CurrentStaff.require();
        return team.list();
    }

    @PostMapping("/staff")
    @Operation(summary = "Inviter un compte staff")
    public ResponseEntity<Void> invite(@Valid @RequestBody InviteStaffRequest body) {
        team.invite(requireAdministrator(), body.email(), body.role());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/staff/{id}/role")
    @Operation(summary = "Changer le rôle d'un compte staff")
    public ResponseEntity<Void> role(@PathVariable UUID id, @Valid @RequestBody StaffRoleRequest body) {
        team.changeRole(requireAdministrator(), id, body.role());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/staff/{id}/remove")
    @Operation(summary = "Retirer un compte staff")
    public ResponseEntity<Void> remove(@PathVariable UUID id) {
        team.remove(requireAdministrator(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/invites")
    @Operation(summary = "Lire une invitation staff")
    public StaffInvitePreviewResponse preview(@RequestParam(required = false) String token) {
        return team.preview(token);
    }

    @PostMapping("/invites/accept")
    @Operation(summary = "Accepter une invitation staff")
    public ResponseEntity<Void> accept(@Valid @RequestBody AcceptStaffInviteRequest body, HttpServletResponse response) {
        String raw = team.accept(body.token(), body.password());
        StaffSessionService.write(response, sessions.cookie(raw));
        return ResponseEntity.noContent().build();
    }

    private static StaffPrincipal requireAdministrator() {
        StaffPrincipal principal = CurrentStaff.require();
        if (!"administrateur".equals(principal.role())) {
            throw ApiException.forbidden("forbidden", "Administrator role required");
        }
        return principal;
    }
}
