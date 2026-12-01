package com.kyc.controllers;

import com.kyc.dto.admin.ExtractReasonRequest;
import com.kyc.dto.admin.StaffExtractResponses.AuthenticationExtract;
import com.kyc.dto.admin.StaffExtractResponses.ClientAudit;
import com.kyc.dto.admin.StaffExtractResponses.EnrollmentExtract;
import com.kyc.dto.admin.StaffExtractResponses.ScreeningExtract;
import com.kyc.dto.admin.StaffExtractResponses.VerificationExtract;
import com.kyc.security.CurrentStaff;
import com.kyc.services.StaffExtractService;
import com.kyc.services.StaffExtractService.OpenedMedia;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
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
public class AdminExtractController {

    private final StaffExtractService extracts;

    public AdminExtractController(StaffExtractService extracts) {
        this.extracts = extracts;
    }

    @PostMapping("/verifications/{id}/extract")
    public VerificationExtract verification(
            @PathVariable UUID id, @RequestBody(required = false) ExtractReasonRequest body) {
        return extracts.openVerification(CurrentStaff.require(), id, body);
    }

    @PostMapping("/authentications/{id}/extract")
    public AuthenticationExtract authentication(
            @PathVariable UUID id, @RequestBody(required = false) ExtractReasonRequest body) {
        return extracts.openAuthentication(CurrentStaff.require(), id, body);
    }

    @PostMapping("/enrollments/{id}/extract")
    public EnrollmentExtract enrollment(
            @PathVariable UUID id, @RequestBody(required = false) ExtractReasonRequest body) {
        return extracts.openEnrollment(CurrentStaff.require(), id, body);
    }

    @PostMapping("/screenings/{id}/extract")
    public ScreeningExtract screening(
            @PathVariable UUID id, @RequestBody(required = false) ExtractReasonRequest body) {
        return extracts.openScreening(CurrentStaff.require(), id, body);
    }

    @GetMapping("/organizations/{id}/audit")
    public ClientAudit clientAudit(
            @PathVariable UUID id,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit) {
        return extracts.clientAudit(CurrentStaff.require(), id, cursor, limit);
    }

    @GetMapping("/media/{token}")
    public ResponseEntity<byte[]> media(@PathVariable String token) {
        OpenedMedia opened = extracts.media(CurrentStaff.require(), token);
        return ResponseEntity.ok()
                .contentType(mediaType(opened.contentType()))
                .cacheControl(CacheControl.noStore())
                .body(opened.body());
    }

    private static MediaType mediaType(String raw) {
        if (raw == null || raw.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        try {
            return MediaType.parseMediaType(raw);
        } catch (RuntimeException ex) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
