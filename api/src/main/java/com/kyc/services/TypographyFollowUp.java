package com.kyc.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.dto.documentia.NormalizedField;
import com.kyc.dto.documentia.ParsedDocument.ExtractedField;
import com.kyc.dto.documentia.Typography;
import com.kyc.entities.VerificationDocumentAnalysis;
import com.kyc.entities.VerificationMedia;
import com.kyc.enums.MediaKind;
import com.kyc.enums.MediaStatus;
import com.kyc.ports.ObjectStoragePort;
import com.kyc.ports.ProviderUnavailableException;
import com.kyc.ports.VisionDocumentPort;
import com.kyc.repositories.VerificationMediaRepository;
import com.kyc.services.documentia.DocumentAnalysisParser;
import com.kyc.services.documentia.InvalidModelJsonException;
import com.kyc.services.documentia.VisionPrompt;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Lance la typographie après la lecture d'identité. La décision finale attend ce résultat. */
@Service
public class TypographyFollowUp {

    private static final Logger log = LoggerFactory.getLogger(TypographyFollowUp.class);

    private final DocumentAnalysisStore analyses;
    private final VisionDocumentPort vision;
    private final DocumentAnalysisParser parser;
    private final VerificationMediaRepository media;
    private final ObjectStoragePort objectStorage;
    private final ObjectMapper objectMapper;
    private final Executor executor;
    private final ConcurrentHashMap<String, Boolean> running = new ConcurrentHashMap<>();

    public TypographyFollowUp(
            DocumentAnalysisStore analyses,
            VisionDocumentPort vision,
            DocumentAnalysisParser parser,
            VerificationMediaRepository media,
            ObjectStoragePort objectStorage,
            ObjectMapper objectMapper,
            @Qualifier("typographyExecutor") Executor executor) {
        this.analyses = analyses;
        this.vision = vision;
        this.parser = parser;
        this.media = media;
        this.objectStorage = objectStorage;
        this.objectMapper = objectMapper;
        this.executor = executor;
    }

    public void schedule(UUID verificationId, String side, byte[] image, String mediaType) {
        if (verificationId == null || side == null || !analyses.typographyPending(verificationId, side)) {
            return;
        }
        Runnable job = () -> finish(verificationId, side, image, mediaType);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    executor.execute(job);
                }
            });
            return;
        }
        executor.execute(job);
    }

    public void await(UUID verificationId) {
        finish(verificationId, "FRONT", null, null);
        finish(verificationId, "BACK", null, null);
    }

    public boolean failed(UUID verificationId) {
        return analyses.typographyFailed(verificationId);
    }

    public void finish(UUID verificationId, String side, byte[] image, String mediaType) {
        if (verificationId == null || side == null || !analyses.typographyPending(verificationId, side)) {
            return;
        }
        String key = verificationId + ":" + side;
        if (running.putIfAbsent(key, Boolean.TRUE) != null) {
            waitUntilSettled(verificationId, side);
            return;
        }
        try {
            if (!analyses.typographyPending(verificationId, side)) {
                return;
            }
            VerificationDocumentAnalysis row = analyses.find(verificationId, side).orElse(null);
            if (row == null) {
                return;
            }
            byte[] photo = image != null && image.length > 0 ? image : loadImage(verificationId, side);
            String type = mediaType == null || mediaType.isBlank() ? "image/jpeg" : mediaType;
            List<ExtractedField> fields = extracted(row);
            String prompt = VisionPrompt.typography(fieldNames(fields), side);
            String raw = call(photo, type, prompt);
            if (raw == null) {
                analyses.replaceTypography(verificationId, side, null, "SKIPPED");
                log.info("document-ia typography skipped verificationId={} side={}", verificationId, side);
                return;
            }
            Typography typography = parser.readTypography(raw, fields);
            analyses.replaceTypography(verificationId, side, typography, "DONE");
            log.info(
                    "document-ia typography stored verificationId={} side={} deviation={}",
                    verificationId,
                    side,
                    typography != null && typography.deviation());
        } catch (ProviderUnavailableException | InvalidModelJsonException e) {
            analyses.replaceTypography(verificationId, side, null, "FAILED");
            log.info("document-ia typography failed verificationId={} side={}", verificationId, side);
        } catch (RuntimeException e) {
            analyses.replaceTypography(verificationId, side, null, "FAILED");
            log.info("document-ia typography failed verificationId={} side={}", verificationId, side);
        } finally {
            running.remove(key);
        }
    }

    private void waitUntilSettled(UUID verificationId, String side) {
        for (int i = 0; i < 150 && analyses.typographyPending(verificationId, side); i++) {
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private String call(byte[] image, String mediaType, String prompt) {
        ProviderUnavailableException last = null;
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                return vision.completeTypography(image, mediaType, prompt, "high");
            } catch (ProviderUnavailableException e) {
                last = e;
            }
        }
        throw last == null ? new ProviderUnavailableException("vision_unavailable") : last;
    }

    private byte[] loadImage(UUID verificationId, String side) {
        MediaKind kind = "BACK".equals(side) ? MediaKind.DOCUMENT_BACK : MediaKind.DOCUMENT;
        VerificationMedia item = media.findFirstByVerificationIdAndKindAndStatusOrderByAttemptDesc(
                        verificationId, kind, MediaStatus.ACCEPTED)
                .orElse(null);
        if (item == null) {
            throw new ProviderUnavailableException("vision_unavailable");
        }
        return objectStorage.read(item.getObjectKey());
    }

    private List<ExtractedField> extracted(VerificationDocumentAnalysis row) {
        try {
            List<NormalizedField> fields = objectMapper.readValue(
                    row.getFieldsJson() == null ? "[]" : row.getFieldsJson(), new TypeReference<>() {});
            List<ExtractedField> extracted = new ArrayList<>();
            if (fields == null) {
                return List.of();
            }
            for (NormalizedField field : fields) {
                if (field != null && field.field() != null) {
                    extracted.add(new ExtractedField(field.field(), field.value(), field.confidence(), field.source()));
                }
            }
            return extracted;
        } catch (Exception e) {
            return List.of();
        }
    }

    private static List<String> fieldNames(List<ExtractedField> fields) {
        List<String> names = new ArrayList<>();
        for (ExtractedField field : fields) {
            if (field.field() != null
                    && !"mrz".equals(field.field())
                    && !"barcode".equals(field.field())
                    && !names.contains(field.field())) {
                names.add(field.field());
            }
        }
        return names;
    }
}
