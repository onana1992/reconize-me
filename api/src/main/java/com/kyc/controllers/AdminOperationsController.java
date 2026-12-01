package com.kyc.controllers;

import com.kyc.dto.admin.ExtractReasonRequest;
import com.kyc.dto.admin.StaffAdjustmentRequest;
import com.kyc.dto.admin.StaffBalanceResponse;
import com.kyc.security.CurrentStaff;
import com.kyc.services.StaffOperationsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin")
@Tag(name = "Admin")
public class AdminOperationsController {

    private final StaffOperationsService operations;

    public AdminOperationsController(StaffOperationsService operations) {
        this.operations = operations;
    }

    @PostMapping("/organizations/{id}/suspend")
    public ResponseEntity<Void> suspend(@PathVariable UUID id, @RequestBody(required = false) ExtractReasonRequest body) {
        operations.suspend(CurrentStaff.require(), id, body);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/organizations/{id}/reactivate")
    public ResponseEntity<Void> reactivate(
            @PathVariable UUID id, @RequestBody(required = false) ExtractReasonRequest body) {
        operations.reactivate(CurrentStaff.require(), id, body);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api-keys/{id}/revoke")
    public ResponseEntity<Void> revoke(@PathVariable UUID id, @RequestBody(required = false) ExtractReasonRequest body) {
        operations.revokeKey(CurrentStaff.require(), id, body);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/webhooks/{id}/retry")
    public ResponseEntity<Void> retry(@PathVariable UUID id, @RequestBody(required = false) ExtractReasonRequest body) {
        operations.retryWebhook(CurrentStaff.require(), id, body);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/organizations/{id}/adjustments")
    public StaffBalanceResponse adjust(
            @PathVariable UUID id, @RequestBody(required = false) StaffAdjustmentRequest body) {
        return new StaffBalanceResponse(operations.adjust(CurrentStaff.require(), id, body));
    }
}
