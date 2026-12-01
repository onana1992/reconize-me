# Spécification détaillée — AD8 Révocation de clé

**Produit :** Recogniz-Me, administration de la plateforme  
**Palier :** AD8  
**Version :** 1.0  
**Date :** 29 novembre 2026  
**Document qui prime :** [`cahier-des-charges-administration.md`](./cahier-des-charges-administration.md)  
**Ordre :** [`roadmap-implementation-admin.md`](./roadmap-implementation-admin.md)  
**Contrats déjà livrés :** AD1 à AD7

AD8 coupe une clé par l’identifiant déjà affiché en AD5. La réponse et le journal ne contiennent pas le secret. La révocation survit à une réactivation.

---

## 1. Cas d’utilisation

| ID | Cas | Acteur | Résultat |
|---|---|---|---|
| CU-01 | Révoquer | Administrateur | `revoked` immédiat, motif, journal avec le préfixe seul. |
| CU-02 | Rappeler la clé | Client | Refus. |
| CU-03 | Réactiver l’organisation | Administrateur | La clé révoquée reste refusée. |
| CU-04 | Tenter sans le rôle | Support ou conformité | `403`. `revoked` inchangé. |

---

## 2. API

`POST /v1/admin/api-keys/{id}/revoke`

Corps : `{ "reason" }`. Motif 1 à 500 caractères.

`204`, corps vide. Pas de `key_hash`, pas de `key_cipher`, pas du secret, pas du secret de signature.

Inconnue : `404`. Déjà révoquée : `409`. Mauvais rôle : `403`.

Journal : `staff.key_revoked`, ressource `api_key`, payload `{ "prefix": "ky_live_xxxx" }`. Le préfixe est celui déjà montré dans la liste. La valeur complète de la clé n’y est pas.

L’effet passe par `ApiKey.revoke()`, le même drapeau que la console cliente. Le filtre de clé existant refuse ensuite.

---

## 3. Écran

La liste Intégrations reste la source. L’administrateur voit Révoquer sur une ligne qui a un préfixe et qui n’est pas déjà révoquée. Le motif est saisi sur la ligne. Les autres rôles lisent le préfixe et l’état.

---

## 4. Règles

| ID | Règle |
|---|---|
| **RG-AD8-01** | Seul l’administrateur révoque. |
| **RG-AD8-02** | Le corps HTTP et `staff_audit_events` ne contiennent pas le secret. |
| **RG-AD8-03** | L’appel suivant qui présente la clé est refusé. |
| **RG-AD8-04** | `POST /v1/admin/organizations/{id}/reactivate` ne remet pas `revoked` à faux. |

---

## 5. Preuves

| # | Disposition | Attendu |
|---|---|---|
| 1 | Révoquer, puis la même clé | Refus. Réponse de révocation vide du secret. Journal sans la valeur complète. |
| 2 | Réactiver l’organisation | La clé révoquée reste refusée. |
| 3 | Support | `403`, clé encore utilisable. |

---

## 6. Hors de ce palier

Émission d’une clé de remplacement : console cliente. Édition du secret webhook : hors cycle.
