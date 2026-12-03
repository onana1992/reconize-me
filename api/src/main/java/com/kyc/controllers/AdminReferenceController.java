package com.kyc.controllers;

import com.kyc.dto.admin.ExtractReasonRequest;
import com.kyc.dto.admin.StaffReadResponses.DocumentDetail;
import com.kyc.dto.admin.StaffReadResponses.DocumentItem;
import com.kyc.dto.admin.StaffReadResponses.TemplateItem;
import com.kyc.dto.admin.StaffReferenceRequests.DocumentVersionWrite;
import com.kyc.dto.admin.StaffReferenceRequests.DocumentWrite;
import com.kyc.dto.admin.StaffReferenceRequests.FloorWrite;
import com.kyc.dto.admin.StaffReferenceRequests.TemplateWrite;
import com.kyc.security.CurrentStaff;
import com.kyc.services.PlatformFloorService.Snapshot;
import com.kyc.services.StaffReadService;
import com.kyc.services.StaffReferenceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.kyc.web.ApiException;
import java.io.IOException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/v1/admin/references")
@Tag(name = "Admin")
public class AdminReferenceController {

    private final StaffReferenceService references;
    private final StaffReadService reads;

    public AdminReferenceController(StaffReferenceService references, StaffReadService reads) {
        this.references = references;
        this.reads = reads;
    }

    @PostMapping("/documents")
    public ResponseEntity<DocumentItem> createDocument(@RequestBody(required = false) DocumentWrite body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(references.createDocument(CurrentStaff.require(), body));
    }

    @PutMapping("/documents/{id}")
    public DocumentItem updateDocument(@PathVariable UUID id, @RequestBody(required = false) DocumentWrite body) {
        return references.updateDocument(CurrentStaff.require(), id, body);
    }

    @PostMapping("/documents/{id}/versions")
    public ResponseEntity<DocumentDetail> publishVersion(
            @PathVariable UUID id, @RequestBody(required = false) DocumentVersionWrite body) {
        references.publishVersion(CurrentStaff.require(), id, body);
        return ResponseEntity.status(HttpStatus.CREATED).body(reads.document(id));
    }

    @DeleteMapping("/documents/{id}")
    public ResponseEntity<Void> deleteDocument(
            @PathVariable UUID id, @RequestBody(required = false) ExtractReasonRequest body) {
        references.deleteDocument(CurrentStaff.require(), id, body == null ? null : body.reason());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/templates")
    public ResponseEntity<TemplateItem> createTemplate(@RequestBody(required = false) TemplateWrite body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(references.createTemplate(CurrentStaff.require(), body));
    }

    @PostMapping(value = "/templates/specimen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TemplateItem> publishSpecimen(
            @RequestParam("definition_id") UUID definitionId,
            @RequestParam("photo") MultipartFile photo,
            @RequestParam("coco") MultipartFile coco,
            @RequestParam("reason") String reason) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(references.publishSpecimen(
                        CurrentStaff.require(), definitionId, bytes(photo), bytes(coco), reason));
    }

    @PutMapping("/templates/{id}")
    public TemplateItem updateTemplate(@PathVariable UUID id, @RequestBody(required = false) TemplateWrite body) {
        return references.updateTemplate(CurrentStaff.require(), id, body);
    }

    @DeleteMapping("/templates/{id}")
    public ResponseEntity<Void> deleteTemplate(
            @PathVariable UUID id, @RequestBody(required = false) ExtractReasonRequest body) {
        references.deleteTemplate(CurrentStaff.require(), id, body == null ? null : body.reason());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/floors")
    public Snapshot updateFloors(@RequestBody(required = false) FloorWrite body) {
        return references.updateFloors(CurrentStaff.require(), body);
    }

    private static byte[] bytes(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return new byte[0];
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw ApiException.unprocessable("gabarit_invalid", "Fichier illisible.");
        }
    }
}
