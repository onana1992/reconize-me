package com.kyc.controllers;

import com.kyc.dto.admin.StaffReadResponses.AuthenticationItem;
import com.kyc.dto.admin.StaffReadResponses.AuthenticationList;
import com.kyc.dto.admin.StaffReadResponses.Billing;
import com.kyc.dto.admin.StaffReadResponses.DocumentDetail;
import com.kyc.dto.admin.StaffReadResponses.DocumentList;
import com.kyc.dto.admin.StaffReadResponses.EnrollmentItem;
import com.kyc.dto.admin.StaffReadResponses.EnrollmentList;
import com.kyc.dto.admin.StaffReadResponses.Floors;
import com.kyc.dto.admin.StaffReadResponses.Home;
import com.kyc.dto.admin.StaffReadResponses.IntegrationList;
import com.kyc.dto.admin.StaffReadResponses.OrganizationDetail;
import com.kyc.dto.admin.StaffReadResponses.OrganizationList;
import com.kyc.dto.admin.StaffReadResponses.ScreeningItem;
import com.kyc.dto.admin.StaffReadResponses.ScreeningList;
import com.kyc.dto.admin.StaffReadResponses.TemplateDetail;
import com.kyc.dto.admin.StaffReadResponses.TemplateList;
import com.kyc.dto.admin.StaffReadResponses.VerificationItem;
import com.kyc.dto.admin.StaffReadResponses.VerificationList;
import com.kyc.dto.admin.StaffReadResponses.WebhookList;
import com.kyc.security.CurrentStaff;
import com.kyc.services.StaffReadService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin")
@Tag(name = "Admin")
public class AdminReadController {

    private final StaffReadService reads;

    public AdminReadController(StaffReadService reads) {
        this.reads = reads;
    }

    @GetMapping("/organizations")
    public OrganizationList organizations(
            @RequestParam(required = false) String status, @RequestParam(required = false) Integer limit) {
        CurrentStaff.require();
        return reads.organizations(status, limit);
    }

    @GetMapping("/organizations/{id}")
    public OrganizationDetail organization(@PathVariable UUID id) {
        CurrentStaff.require();
        return reads.organization(id);
    }

    @GetMapping("/verifications")
    public VerificationList verifications(
            @RequestParam(name = "organization_id", required = false) UUID organizationId,
            @RequestParam(name = "integration_id", required = false) UUID integrationId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant before,
            @RequestParam(required = false) Integer limit) {
        CurrentStaff.require();
        return reads.verifications(organizationId, integrationId, status, before, limit);
    }

    @GetMapping("/verifications/{id}")
    public VerificationItem verification(@PathVariable UUID id) {
        CurrentStaff.require();
        return reads.verification(id);
    }

    @GetMapping("/authentications")
    public AuthenticationList authentications(
            @RequestParam(name = "organization_id", required = false) UUID organizationId,
            @RequestParam(name = "integration_id", required = false) UUID integrationId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant before,
            @RequestParam(required = false) Integer limit) {
        CurrentStaff.require();
        return reads.authentications(organizationId, integrationId, status, before, limit);
    }

    @GetMapping("/authentications/{id}")
    public AuthenticationItem authentication(@PathVariable UUID id) {
        CurrentStaff.require();
        return reads.authentication(id);
    }

    @GetMapping("/enrollments")
    public EnrollmentList enrollments(
            @RequestParam(name = "organization_id", required = false) UUID organizationId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant before,
            @RequestParam(required = false) Integer limit) {
        CurrentStaff.require();
        return reads.enrollments(organizationId, status, before, limit);
    }

    @GetMapping("/enrollments/{id}")
    public EnrollmentItem enrollment(@PathVariable UUID id) {
        CurrentStaff.require();
        return reads.enrollment(id);
    }

    @GetMapping("/screenings")
    public ScreeningList screenings(
            @RequestParam(name = "organization_id", required = false) UUID organizationId,
            @RequestParam(name = "integration_id", required = false) UUID integrationId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant before,
            @RequestParam(required = false) Integer limit) {
        CurrentStaff.require();
        return reads.screenings(organizationId, integrationId, status, before, limit);
    }

    @GetMapping("/screenings/{id}")
    public ScreeningItem screening(@PathVariable UUID id) {
        CurrentStaff.require();
        return reads.screening(id);
    }

    @GetMapping("/integrations")
    public IntegrationList integrations(@RequestParam(required = false) Integer limit) {
        CurrentStaff.require();
        return reads.integrations(limit);
    }

    @GetMapping("/webhooks")
    public WebhookList webhooks(
            @RequestParam(name = "organization_id", required = false) UUID organizationId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant before,
            @RequestParam(required = false) Integer limit) {
        CurrentStaff.require();
        return reads.webhooks(organizationId, status, before, limit);
    }

    @GetMapping("/billing")
    public Billing billing() {
        CurrentStaff.require();
        return reads.billing();
    }

    @GetMapping("/references/documents")
    public DocumentList documents() {
        CurrentStaff.require();
        return reads.documents();
    }

    @GetMapping("/references/documents/{id}")
    public DocumentDetail document(@PathVariable UUID id) {
        CurrentStaff.require();
        return reads.document(id);
    }

    @GetMapping("/references/templates")
    public TemplateList templates() {
        CurrentStaff.require();
        return reads.templateList();
    }

    @GetMapping("/references/templates/{id}")
    public TemplateDetail template(@PathVariable UUID id) {
        CurrentStaff.require();
        return reads.template(id);
    }

    @GetMapping("/references/templates/{id}/photo")
    public ResponseEntity<byte[]> templatePhoto(@PathVariable UUID id) {
        CurrentStaff.require();
        return reads.templatePhoto(id);
    }

    @GetMapping("/references/floors")
    public Floors floors() {
        CurrentStaff.require();
        return reads.floors();
    }

    @GetMapping("/home")
    public Home home() {
        CurrentStaff.require();
        return reads.home();
    }
}
