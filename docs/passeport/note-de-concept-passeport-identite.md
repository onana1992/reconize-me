# Note de concept — Passeport d'identité réutilisable

**Nom de travail :** Passeport (à renommer)  
**Nature :** produit distinct, client de Recogniz-Me  
**Version :** 0.1 — brainstorming  
**Date :** 6 décembre 2026  
**Statut :** proposition, à challenger

---

## 1. Le problème

Chaque service régulé ou exposé à la fraude refait le KYC de zéro : banque, caisse, courtier, fintech, propriétaire, plateforme de travail, place de marché.

| Pour qui | Ce que ça coûte |
|---|---|
| L'utilisateur | Sortir sa pièce, se filmer, attendre, recommencer chez le service suivant. Ses données d'identité sont copiées chez chacun. |
| Le service | Payer une vérification complète par client, perdre ceux qui abandonnent pendant le parcours, stocker des données sensibles qu'il ne veut pas garder. |
| L'écosystème | Des copies de pièces partout : une surface de fuite qui grandit à chaque inscription. |

Recogniz-Me répond déjà à « cette personne est-elle réelle, et est-ce bien elle ? ». Il n'y répond qu'une fois, pour un seul client. Le résultat n'est ni portable ni compris par un autre système.

## 2. La proposition

> Vérifiez-vous une fois. Prouvez-le partout, en ne montrant que ce qui est demandé.

1. L'utilisateur fait son KYC une seule fois, via Recogniz-Me.
2. Passeport lui délivre une **attestation d'identité signée**, liée à son appareil et à son visage.
3. Quand un service lui demande une identité, il présente l'attestation depuis son portefeuille. Il choisit les attributs partagés : « plus de 18 ans », « réside au Québec », nom complet, etc.
4. Le service vérifie la signature et le statut de l'attestation en quelques millisecondes. S'il a besoin d'une assurance plus forte, il demande un selfie de confirmation, comparé au visage enrôlé.
5. L'attestation est révocable : pièce expirée, personne apparue sur une liste de sanctions, fraude constatée, demande de l'utilisateur.

Passeport est **interopérable par construction** : il émet et vérifie des formats et protocoles ouverts. Un service peut accepter une attestation Passeport avec n'importe quel vérificateur conforme, et l'utilisateur peut la ranger dans n'importe quel portefeuille conforme.

## 3. Acteurs

| Acteur | Rôle | Exemple |
|---|---|---|
| **Titulaire** | Personne vérifiée, détient l'attestation | Une cliente qui ouvre un compte |
| **Émetteur** (Passeport) | Atteste, signe, publie le statut de révocation | Passeport |
| **Vérificateur d'identité** (Recogniz-Me) | Fait le KYC réel, l'enrôlement, la ré-authentification et le criblage | Recogniz-Me |
| **Service accepteur** | Demande une preuve, vérifie, décide | Néobanque, location, plateforme |
| **Portefeuille** | Stocke les attestations et la clé du titulaire, présente avec consentement | Application Passeport, ou un portefeuille tiers conforme |

Recogniz-Me reste un fournisseur B2B invisible pour l'utilisateur final. Passeport est la marque que voit le titulaire et le contrat que signe le service accepteur.

## 4. Parcours clés

### 4.1 Émission (une fois)

```
Titulaire → Passeport : « Créer mon passeport »
Passeport → Recogniz-Me : POST /v1/verifications        (external_id = id titulaire)
Titulaire → parcours hébergé Recogniz-Me : pièce + preuve de vie + selfie
Recogniz-Me → Passeport : webhook verification.completed (signé HMAC)
Passeport → Recogniz-Me : GET /v1/verifications/{id}     (réconciliation, identité extraite)
Passeport → Recogniz-Me : POST /v1/screenings            (sanctions / PPE)
Passeport : décision d'émission (approuvé + criblage sans correspondance confirmée)
Portefeuille ↔ Passeport : émission OpenID4VCI, attestation liée à la clé de l'appareil
```

L'enrôlement biométrique se crée chez Recogniz-Me à partir de la vérification. L'enrôlement manuel y est refusé, ce qui convient : le visage de référence est toujours celui comparé à la pièce.

### 4.2 Présentation (à chaque service)

```
Service → Titulaire : demande de présentation OpenID4VP (QR code ou lien profond)
                      « âge ≥ 18, province, nom » + nonce
Portefeuille : affiche qui demande quoi, le titulaire consent
Portefeuille → Service : attestation à divulgation sélective + preuve de possession de la clé
Service : vérifie la signature de l'émetteur, la liaison à la clé, le statut (non révoquée)
```

### 4.3 Confirmation renforcée (optionnelle)

Pour les opérations à risque (ouverture de compte bancaire, retrait important), la possession de l'appareil ne suffit pas. Le service demande une confirmation : Passeport ouvre une session `POST /v1/authentications` chez Recogniz-Me. Le titulaire fait un selfie avec preuve de vie, comparé au visage enrôlé. Le résultat est joint à la présentation sous forme d'attestation courte, valable quelques minutes.

### 4.4 Cycle de vie

| Événement | Effet sur l'attestation |
|---|---|
| Pièce d'identité expirée | Révocation à la date d'expiration ; invitation à se re-vérifier |
| Re-criblage périodique avec correspondance confirmée | Suspension, puis revue humaine |
| Enrôlement révoqué chez Recogniz-Me | Révocation |
| Changement d'appareil | Nouvelle émission après confirmation biométrique, sans refaire le KYC complet |
| Demande du titulaire | Révocation immédiate, effacement côté Passeport |

## 5. Ce que Passeport consomme chez Recogniz-Me

| Service Recogniz-Me | Usage dans Passeport |
|---|---|
| Vérifications + parcours hébergé | KYC initial et re-vérification |
| Webhook `verification.completed` | Déclenche la décision d'émission |
| Enrôlements | Visage de référence du titulaire ; révocation propagée |
| Authentifications | Confirmation renforcée, changement d'appareil |
| Criblages AML | Criblage à l'émission, puis re-criblage périodique |
| Risque appareil | Alimente la décision d'émission (appareil émulé, vélocité) |

Passeport n'a **pas de modèle de vision ni de biométrie**. Il ne garde pas les images des pièces. Il conserve l'identité extraite strictement nécessaire à l'émission, puis seulement les identifiants des dossiers Recogniz-Me.

Points à confirmer côté Recogniz-Me :

- l'identité extraite (nom, date de naissance, adresse, type et expiration de la pièce) est-elle lisible dans `GET /v1/verifications/{id}` ?
- existe-t-il des événements webhook pour les authentifications et les révocations d'enrôlement, ou faut-il interroger l'API ?
- est-il possible de lancer un re-criblage planifié sans nouvelle vérification ?

## 6. Contenu de l'attestation

Une attestation d'identité (format SD-JWT VC) dont chaque attribut peut être divulgué séparément :

| Attribut | Divulgable seul | Remarque |
|---|---|---|
| `given_name`, `family_name` | Oui | |
| `birthdate` | Oui | |
| `age_over_18`, `age_over_21` | Oui | Calculés à l'émission ; évitent de divulguer la date |
| `address.region`, `address.country` | Oui | Adresse complète en attribut séparé |
| `document_type`, `document_country` | Oui | Jamais le numéro de pièce par défaut |
| `assurance_level` | Toujours visible | Niveau d'assurance de l'identité, aligné sur le Cadre de confiance pancanadien (PCTF) et le NIST 800-63 (IAL2) |
| `verified_at`, `expires_at` | Toujours visible | Expiration au plus tard à celle de la pièce |
| `aml_screened_at` | Toujours visible | Date du dernier criblage, sans son contenu |
| `status` | Toujours visible | Pointeur vers la liste de statut (révocation) |

L'attestation est liée à une clé générée dans l'enclave sécurisée de l'appareil. Copiée sur un autre appareil, elle est inutilisable.

## 7. Architecture

```
┌──────────────────────┐         ┌──────────────────────────────┐
│ Portefeuille mobile  │◄───────►│ Passeport — Émetteur         │
│ (clé en enclave)     │ OID4VCI │  - décision d'émission       │
└─────────┬────────────┘         │  - signature (HSM / KMS)     │
          │ OID4VP               │  - liste de statut           │
          ▼                      │  - re-criblage planifié      │
┌──────────────────────┐         └──────────────┬───────────────┘
│ Service accepteur    │                        │ API + webhooks
│  - SDK vérificateur  │                        ▼
│  - ou pont OIDC      │         ┌──────────────────────────────┐
└──────────────────────┘         │ Recogniz-Me                  │
                                 │ KYC, enrôlement, auth, AML   │
                                 └──────────────────────────────┘
```

| Composant | Rôle |
|---|---|
| Émetteur | Service qui consomme Recogniz-Me, décide et signe. Clé de signature dans un KMS ou HSM, jamais exportable. |
| Liste de statut | Liste publique et compressée des attestations révoquées (IETF Token Status List). Le service accepteur la télécharge et la met en cache ; Passeport ne sait pas qui vérifie quoi. |
| Portefeuille | Application mobile : stockage des attestations, clé de liaison, écran de consentement, historique des partages. |
| SDK vérificateur | Bibliothèque pour le service accepteur : construire la demande, vérifier la réponse. |
| Pont OIDC | Pour les services qui ne parlent pas encore OpenID4VP : un bouton « Se connecter avec Passeport » en OpenID Connect classique. Passeport fait la présentation à leur place et renvoie un jeton d'identité avec les seuls attributs consentis. |

Le pont OIDC est un choix produit important : il permet de vendre à des services qui ne veulent pas intégrer un nouveau protocole. Il recentralise par contre les flux chez Passeport. Il sert de transition, pas de cible.

## 8. Standards retenus

| Besoin | Standard |
|---|---|
| Format d'attestation | IETF SD-JWT VC (divulgation sélective) ; ISO 18013-5 mdoc en option plus tard |
| Émission vers le portefeuille | OpenID for Verifiable Credential Issuance (OID4VCI) |
| Présentation au service | OpenID for Verifiable Presentations (OID4VP) |
| Révocation | IETF Token Status List |
| Identification de l'émetteur | Clés publiées en `did:web` ou métadonnées d'émetteur HTTPS |
| Connexion classique (pont) | OpenID Connect |
| Cadres de confiance visés | PCTF (Canada), alignement avec le portefeuille européen EUDI (ARF) pour l'export |

Ce sont les mêmes briques que le portefeuille d'identité européen et les initiatives canadiennes. Viser ces cadres plutôt qu'un format maison est ce qui rend le produit interopérable, et c'est aussi l'argument de vente.

## 9. Sécurité et vie privée

| Principe | Mise en œuvre |
|---|---|
| Minimisation | Le service ne reçoit que les attributs demandés et consentis. Les attributs dérivés (`age_over_18`) sont préférés aux données brutes. |
| Non-traçabilité | Passeport n'est pas appelé lors d'une présentation directe : il ne voit pas où le titulaire utilise son attestation. La liste de statut est téléchargée en bloc. |
| Liaison forte | Clé en enclave + biométrie locale pour débloquer ; confirmation par visage enrôlé chez Recogniz-Me pour les opérations à risque. |
| Pas de pot de miel | Aucune image de pièce chez Passeport. Identité extraite chiffrée, conservée uniquement pour la ré-émission, avec durée de rétention bornée. |
| Révocation rapide | Statut mis à jour en minutes ; durée de cache maximale imposée aux services accepteurs. |
| Consentement traçable | Historique des partages dans le portefeuille, côté titulaire. |
| Cadre légal | Loi 25 (Québec), LPRPDE (Canada), à cartographier avant la mise en production. |

## 10. Modèle économique

- **Titulaire :** gratuit.
- **Service accepteur :** paie à la présentation acceptée, nettement moins cher qu'un KYC complet. Supplément pour la confirmation renforcée (elle consomme une authentification Recogniz-Me).
- **Coût de revient :** une vérification Recogniz-Me à l'émission, amortie sur toutes les présentations du titulaire. Plus il y a de services accepteurs, plus la marge croît : c'est un effet de réseau.
- **Démarrage du réseau :** le premier service accepteur offre l'émission à ses clients (il paie le KYC comme aujourd'hui). Ses clients repartent avec un passeport utilisable ailleurs.

## 11. Questions ouvertes

1. **Valeur réglementaire.** Un service soumis à CANAFE peut-il s'appuyer sur une attestation émise par un tiers pour remplir ses obligations d'identification ? Sous quelles conditions (accord de confiance, niveau d'assurance, ancienneté de la vérification) ? Sans réponse claire, la cible initiale devient les services non soumis : location, plateformes, vérification d'âge. **C'est la question qui conditionne le marché ; à valider avec un juriste avant tout développement.**
2. **Responsabilité.** Qui répond si une attestation a été émise sur une fraude non détectée : Passeport, Recogniz-Me, ou le service accepteur ?
3. **Portefeuille propre ou tiers.** Construire l'application ou s'appuyer sur des portefeuilles existants ? Propre au départ pour maîtriser l'expérience ; compatibilité tiers ensuite.
4. **Durée de validité.** Expiration de la pièce, ou plus courte (par exemple un an) avec re-vérification légère par selfie ?
5. **Données d'adresse.** Une pièce ne prouve pas toujours l'adresse actuelle. Faut-il une attestation d'adresse séparée ?
6. **Cible de lancement.** Quel premier secteur a assez de douleur et assez peu de contraintes pour démarrer ?

## 12. Périmètre d'un premier produit

**Dedans**

- Émetteur branché sur Recogniz-Me (vérification, criblage, enrôlement).
- Attestation d'identité SD-JWT VC liée à l'appareil, liste de statut.
- Portefeuille mobile : réception, consentement, présentation par QR code et lien profond, historique.
- SDK vérificateur (TypeScript) et pont OIDC.
- Deux services accepteurs de démonstration : une location immobilière (nom + âge + province) et une néobanque (identité complète + confirmation par selfie).
- Console Passeport pour les services accepteurs : clés, journal des présentations, facturation.

**Dehors au départ**

- Format mdoc, portefeuilles tiers, attestations autres que l'identité (adresse, revenus, diplôme).
- Reconnaissance d'émetteurs tiers (Passeport n'accepte que ses propres attestations).
- Certification formelle PCTF.

## 13. Étapes proposées

| Étape | Livrable | Preuve attendue |
|---|---|---|
| 0. Validation | Avis juridique sur l'appui à un tiers (CANAFE) ; 5 à 10 entretiens avec des services accepteurs | Un secteur de lancement choisi et un partenaire pilote |
| 1. Émetteur | Émission sur vérification Recogniz-Me en bac à sable, liste de statut | Une attestation valide vérifiée par un outil tiers conforme |
| 2. Portefeuille | Application : réception, consentement, présentation | Parcours complet sur deux téléphones |
| 3. Service accepteur | SDK vérificateur, pont OIDC, deux démos | Inscription en moins de 10 secondes dans la deuxième application |
| 4. Cycle de vie | Révocation, re-criblage, changement d'appareil | Révocation visible chez le service en quelques minutes |
| 5. Pilote | Un partenaire réel en `live` | Taux d'acceptation, temps d'inscription, coût par client |
