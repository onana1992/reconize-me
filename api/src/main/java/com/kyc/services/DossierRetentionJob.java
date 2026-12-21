package com.kyc.services;

import com.kyc.ports.ObjectStoragePort;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Efface les dossiers dont la conservation est écoulée, et les photos qui les accompagnent. */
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
        Instant cutoff = now.atZone(ZoneOffset.UTC).minusMonths(DossierRetention.MONTHS_DEFAULT).toInstant();
        int deleted = purgeMatching(
                """
                select v.id from Verification v
                where v.retainedUntil < :now
                   or (v.retainedUntil is null and coalesce(v.decidedAt, v.createdAt) < :cutoff)
                """,
                now,
                cutoff,
                this::deleteVerification);
        deleted += purgeMatching(
                """
                select a.id from AuthenticationSession a
                where a.retainedUntil < :now
                   or (a.retainedUntil is null and coalesce(a.decidedAt, a.createdAt) < :cutoff)
                """,
                now,
                cutoff,
                this::deleteAuthentication);
        deleted += purgeMatching(
                """
                select s.id from Screening s
                where s.retainedUntil < :now
                   or (s.retainedUntil is null and s.createdAt < :cutoff)
                """,
                now,
                cutoff,
                this::deleteScreening);
        if (deleted > 0) {
            log.info("dossier retention deleted={} cutoff={}", deleted, cutoff);
        }
        return deleted;
    }

    public void deleteVerification(UUID id) {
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

    public void deleteAuthentication(UUID id) {
        List<String> keys = entities
                .createQuery(
                        "select m.objectKey from AuthenticationMedia m where m.authenticationId = :id", String.class)
                .setParameter("id", id)
                .getResultList();
        for (String key : keys) {
            if (key != null && !key.isBlank()) {
                storage.delete(key);
            }
        }
        deleteBy("AuthenticationLivenessCheck", "authenticationId", id);
        deleteBy("AuthenticationMedia", "authenticationId", id);
        deleteBy("AuthenticationIdempotencyKey", "authenticationId", id);
        deleteBy("WebhookDelivery", "verificationId", id);
        entities.createQuery("delete from AuthenticationSession a where a.id = :id")
                .setParameter("id", id)
                .executeUpdate();
    }

    public void deleteScreening(UUID id) {
        deleteBy("ScreeningHit", "screeningId", id);
        deleteBy("ScreeningIdempotencyKey", "screeningId", id);
        entities.createQuery("update Verification v set v.amlScreeningId = null where v.amlScreeningId = :id")
                .setParameter("id", id)
                .executeUpdate();
        entities.createQuery("delete from Screening s where s.id = :id")
                .setParameter("id", id)
                .executeUpdate();
    }

    private int purgeMatching(String jpql, Instant now, Instant cutoff, Consumer<UUID> delete) {
        int deleted = 0;
        while (true) {
            List<UUID> ids = entities
                    .createQuery(jpql, UUID.class)
                    .setParameter("now", now)
                    .setParameter("cutoff", cutoff)
                    .setMaxResults(BATCH)
                    .getResultList();
            if (ids.isEmpty()) {
                break;
            }
            for (UUID id : ids) {
                delete.accept(id);
                deleted++;
            }
            entities.flush();
            entities.clear();
        }
        return deleted;
    }

    private void delete(String entity, UUID id) {
        deleteBy(entity, "verificationId", id);
    }

    private void deleteBy(String entity, String field, UUID id) {
        entities.createQuery("delete from " + entity + " e where e." + field + " = :id")
                .setParameter("id", id)
                .executeUpdate();
    }
}
