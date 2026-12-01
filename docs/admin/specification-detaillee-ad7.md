# Spécification détaillée — AD7 Suspension

**Produit :** Recogniz-Me, administration de la plateforme  
**Palier :** AD7  
**Version :** 1.0  
**Date :** 29 novembre 2026  
**Document qui prime :** [`cahier-des-charges-administration.md`](./cahier-des-charges-administration.md)  
**Ordre :** [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md)  
**Contrats déjà livrés :** AD1 à AD6

AD7 fait lire `organizations.status` par les chemins du client. Suspendre ne révoque pas les clés et n’efface pas les dossiers. L’administration continue de les lire.

---

## 1. Cas d’utilisation

| ID | Cas | Acteur | Résultat |
|---|---|---|---|
| CU-01 | Suspendre | Administrateur | Statut `suspended`, motif, journal. Les sessions console de l’organisation tombent. |
| CU-02 | Travailler côté client | Clé, session, parcours | Refus. Aucun `approved` posé par le pas hébergé. |
| CU-03 | Lire côté admin | Les trois rôles | Le dossier suspendu reste lisible. |
| CU-04 | Réactiver | Administrateur | Statut `active`. Les clés non révoquées refonctionnent. Les sessions ne sont pas recréées. |
| CU-05 | Tenter sans le rôle | Support ou conformité | `403`. Le statut ne change pas. |

---

## 2. Workflow

```
POST /v1/admin/organizations/{id}/suspend     { "reason" }
POST /v1/admin/organizations/{id}/reactivate  { "reason" }
    ├─ pas administrateur ─► 403, statut inchangé
    ├─ motif vide ─────────► 400, statut inchangé
    ├─ déjà dans l’état demandé ► 409
    └─ administrateur ─────► statut écrit, puis staff.suspended ou staff.reactivated

Tant que suspended :
    login console ─────────► 403 organization_suspended
    rm_session suivante ───► 401
    clé ky_test_ / ky_live_ ► 401
    POST vérification, authentification, criblage ► refus
    pas hébergé non terminal ► 403, decision non posée
    dispatcher webhook ────► ne part pas, la livraison n’est ni delivered ni failed pour ce seul motif
```

La réactivation ne remet aucune clé révoquée, ne recrée aucune session, ne relance aucun dossier interrompu.

---

## 3. Modèle

`organizations.status` existe depuis AD5. Aucune migration. Valeurs inchangées : `active`, `suspended`.

Journal, helper d’AD3 :

| Action | Ressource | Payload |
|---|---|---|
| `staff.suspended` | `organization`, l’id | `{}` |
| `staff.reactivated` | `organization`, l’id | `{}` |

Le motif est la colonne `reason`. Pas de nom de personne, pas de secret.

À la suspension, les sessions `rm_session` des membres de cette organisation sont effacées du magasin. Elles ne sont pas réécrites à la réactivation.

---

## 4. API

Administrateur. Motif de 1 à 500 caractères, espaces extrêmes retirés.

Réponse `204`. Inconnu : `404`.

Le filtre de clé ne pose pas de principal quand l’organisation est `suspended`. Le login refuse avant d’émettre le cookie. `SessionService` ne reconstruit pas un principal pour une organisation suspendue.

`OrganizationAccess.requireActive` est appelé à l’entrée des créations et dans `load` des deux parcours hébergés, avant toute décision. Une vérification ou une session déjà terminale n’est pas repassée à `approved`.

`WebhookDispatcher.deliverOne` retourne sans appel HTTP quand l’organisation est suspendue. `attempt` et `status` restent ceux d’avant ce passage.

---

## 5. Écran

La fiche organisation, pour l’administrateur : champ Motif, bouton Suspendre ou Réactiver selon le statut. Le support et la conformité voient le statut, pas le bouton.

---

## 6. Règles

| ID | Règle |
|---|---|
| **RG-AD7-01** | Seul l’administrateur écrit le statut. |
| **RG-AD7-02** | Le motif est obligatoire. Vide : `400`, statut inchangé. |
| **RG-AD7-03** | La suspension ne met `revoked` sur aucune clé. |
| **RG-AD7-04** | Les lectures `/v1/admin/**` ne consultent pas cette barrière. |
| **RG-AD7-05** | Le pas hébergé d’un dossier non terminé échoue sans écrire `approved`. |
| **RG-AD7-06** | La réactivation ne recrée pas les sessions et ne ressuscite pas une clé révoquée. |

---

## 7. Preuves

| # | Disposition | Attendu |
|---|---|---|
| 1 | Support suspend | `403`, statut `active`. |
| 2 | Administrateur suspend, puis clé live sur `POST /v1/verifications` | Refus. `GET` admin du dossier déjà créé : `200`. |
| 3 | Membre déjà connecté | Requête console suivante refusée. |
| 4 | Réactivation | La même clé non révoquée crée à nouveau. |
| 5 | Pas hébergé après suspension | `403`. Le dossier n’est pas `approved`. |

---

## 8. Hors de ce palier

| Sujet | Palier |
|---|---|
| Révocation d’une clé | AD8 |
| Relance staff d’un webhook | AD9 |
| Avoir | AD10 |
| Suppression de données | Hors cycle |
