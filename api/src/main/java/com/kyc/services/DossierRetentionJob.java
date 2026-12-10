package com.kyc.services;

import com.kyc.ports.ObjectStoragePort;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Efface les dossiers dont les cinq ans de conservation sont écoulés, et les captures qui les accompagnent. */
@Component
public class DossierRetentionJob {

    private static final Logger log = LoggerFactory.getLogger(DossierRetentionJob.class);
    private static final int BATCH = 100;

    private final EntityManager entities;
    private final ObjectStoragePort storage;

    public DossierRetentionJob(EntityManager entities, ObjectStoragePort storage) {
        this.entities = entities;
        this.storage = storage;
    }

    @Scheduled(cron = "0 30 3 * * *", zone = "UTC")
    @Transactional
    public void purge() {
        purge(Instant.now());
    }

    public int purge(Instant now) {
        Instant cutoff = now.atZone(ZoneOffset.UTC).minusYears(DossierRetention.YEARS).toInstant();
        int deleted = 0;
        while (true) {
            List<UUID> ids = entities
                    .createQuery(
                            """
                            select v.id from Verification v
                            where v.retainedUntil < :now
                               or (v.retainedUntil is null and coalesce(v.decidedAt, v.createdAt) < :cutoff)
                            """,
                            UUID.class)
                    .setParameter("now", now)
                    .setParameter("cutoff", cutoff)
                    .setMaxResults(BATCH)
                    .getResultList();
            if (ids.isEmpty()) {
                break;
            }
            for (UUID id : ids) {
                purgeOne(id);
                deleted++;
            }
            entities.flush();
            entities.clear();
        }
        if (deleted > 0) {
            log.info("dossier retention deleted={} cutoff={}", deleted, cutoff);
        }
        return deleted;
    }

    private void purgeOne(UUID id) {
        List<String> keys = entities
                .createQuery(
                        "select m.objectKey from VerificationMedia m where m.verificationId = :id", String.class)
                .setParameter("id", id)
                .getResultList();
        for (String key : keys) {
            if (key != null && !key.isBlank()) {
                storage.delete(key);
            }
        }
        delete("WebhookDelivery", id);
        delete("VerificationSignal", id);
        delete("Consent", id);
        delete("VerificationLivenessCheck", id);
        delete("VerificationDocumentAnalysis", id);
        delete("VerificationDeviceCheck", id);
        delete("VerificationMedia", id);
        delete("IdempotencyKey", id);
        entities.createQuery("update Screening s set s.verificationId = null where s.verificationId = :id")
                .setParameter("id", id)
                .executeUpdate();
        entities.createQuery("delete from Verification v where v.id = :id")
                .setParameter("id", id)
                .executeUpdate();
    }

    private void delete(String entity, UUID id) {
        entities.createQuery("delete from " + entity + " e where e.verificationId = :id")
                .setParameter("id", id)
                .executeUpdate();
    }
}
