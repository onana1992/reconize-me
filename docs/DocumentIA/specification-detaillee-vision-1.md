# Spécification détaillée — Moteur vision-1

**Plateforme :** Recogniz-Me  
**Moteur :** `vision-1` (`IdvDecisionEngine.VISION_RULES_VERSION`)  
**Version du document :** 1.0  
**Date :** 29 novembre 2026  
**Statut :** spécification d’état livré. Décrit `decideVision` et les faits que le pipeline lui remet. En cas d’écart avec le code, le code prime jusqu’à mise à jour de ce document.

**Documents liés :**

- [`cahier-des-charges-document-ia.md`](./cahier-des-charges-document-ia.md) — contrat cible (§15 scores, §16 ordre historique)
- [`specification-detaillee-document-ia.md`](./specification-detaillee-document-ia.md) — module Document IA (registre, parseur, banc). Son schéma WF-5 date du 9 octobre 2026 et ne décrit plus l’ordre livré.
- [`../specs/specification-detaillee-idv.md`](../specs/specification-detaillee-idv.md) — parcours, politique, `bio-1`, `template-1`
- [`../authenticity/cahier-des-charges-authenticite-visuelle.md`](../authenticity/cahier-des-charges-authenticite-visuelle.md) — gabarit visuel, hors de ce moteur

---

## 1. Objet

`vision-1` tranche **la pièce**, à partir d’une photo. Il produit une issue métier, une décision persistable, une liste de raisons et l’identité normalisée.

Le modèle de vision lit. Java décide. Le modèle ne fournit ni valeur normalisée, ni chiffre de contrôle MRZ, ni score global, ni décision. Ces champs, s’ils apparaissent dans sa réponse, sont ignorés.

| Le moteur produit | Le moteur ne produit pas |
|---|---|
| `PASS`, `REVIEW`, `REJECT`, `RECAPTURE` | Présence du visage, similarité, liveness (`bio-1`) |
| `APPROVED`, `REVIEW`, `DECLINED`, ou aucune décision (`RECAPTURE`) | Verdict de gabarit `template-1` |
| Raisons et signaux `FAIL` | Criblage AML |
| Identité extraite des champs `VALID` | Décision bac à sable (`m4-1`) |

`rules_version` de cette chaîne est `vision-1`. Une politique d’organisation change des bornes. Elle ne renomme pas le moteur. `bio-1` n’est écrit qu’au moment où le visage est appliqué sur un document déjà `APPROVED`.

---

## 2. Place dans la chaîne

```mermaid
flowchart TD
    PHOTO["Photo recto ou verso"] --> GATE["ImageQualityGate"]
    GATE -->|flou| STOP["stoppedAt = quality"]
    GATE -->|lisible, ou défaut autre que le flou sur until = decide| VISION["Vision : 2 essais, parse strict"]
    VISION -->|JSON hors contrat| REV1["REVIEW invalid_model_json"]
    VISION -->|fournisseur injoignable deux fois| REV2["REVIEW provider_unavailable"]
    VISION --> NORM["Normalisation L1–L3"]
    NORM --> MRZ["MrzEngine L4"]
    MRZ --> FACTS["DocumentValidator : VisionFacts"]
    FACTS --> SCORE["ConfidenceScorer : bande"]
    SCORE --> DEC["decideVision"]
    DEC --> ISSUE["PASS / REVIEW / REJECT / RECAPTURE"]
```

Classes :

| Classe | Rôle pour `vision-1` |
|---|---|
| `ImageQualityGate` | Mesure serveur. Seul le flou arrête le parcours avant le modèle. |
| `VisionAttempts` | Au plus deux appels. Un JSON hors contrat n’est pas retenté. |
| `DocumentAnalysisParser` | Schéma strict. Code hors catalogue → `UNKNOWN`. Confiance de classe sous 0,80 → indicateur `DOCUMENT_UNKNOWN`. |
| `FieldNormalizer` | Valeurs, statuts L1–L3, `document_expired` si la date d’expiration est antérieure à aujourd’hui UTC. |
| `MrzEngine` | TD1, TD2, TD3. Chiffres ICAO recalculés. |
| `DocumentValidator` | Construit `VisionFacts`. |
| `ConfidenceScorer` | Six scores et la bande. La bande seule ne décide pas. |
| `IdvDecisionEngine.decideVision` | Première condition vraie fixe l’issue. Les suivantes s’ajoutent aux raisons. |
| `DocumentAnalysisStore.replay` | Rejoue une analyse persistée avec la politique figée et le corridor. |

Le banc (`until=decide`) appelle `decideVision` avec le profil plateforme et `outsideCorridor = false`. Le parcours live rejoue l’analyse persistée avec le profil et les codes acceptés de la session.

---

## 3. Faits remis au moteur

`VisionFacts` est un enregistrement booléen. `decideVision` ne relit ni l’image, ni le JSON du modèle.

| Fait | Vrai lorsque |
|---|---|
| `readable` | La qualité remise au jugement est lisible. Sur un rejeu, forcé à vrai : la garde a déjà eu lieu à la capture. |
| `captureReason` | Motif de la garde : `TOO_SMALL`, `LOW_LIGHT`, `OVEREXPOSED`, `IMAGE_TOO_BLURRY`. Absent si l’image est lisible. |
| `expired` | Une issue `document_expired` est présente. Posée en L3 quand `expirationDate` est `VALID` et antérieure à la date UTC du jour de l’analyse. Si la MRZ valide remplace cette date, l’issue suit la date MRZ. |
| `unknown` | Classification absente, code `UNKNOWN`, indicateur `DOCUMENT_UNKNOWN`, ou confiance de classe strictement inférieure à 0,80. |
| `wrongSide` | Issue `document_side_mismatch`. Posée quand le parcours a demandé une face et que le côté lu diffère, et que le code n’est pas `UNKNOWN`. |
| `missingRequired` | Au moins un champ normalisé a le statut `MISSING`. Seul un champ requis vide reçoit ce statut. |
| `mrzFailed` | Statut MRZ `FAILED`, `MISMATCH` ou `UNAVAILABLE`. |
| `lowOcr` | Un champ requis a une confiance strictement inférieure à `ocr_review_at`. |
| `suspicious` | Une issue de niveau `L6` et de sévérité `WARNING` est présente. |
| `typographyDeviation` | Un intitulé ou une valeur typographique a le statut `incoherent`. Un bloc absent, `unmeasured` ou `not_applicable` ne pose pas ce fait. |
| `band` | Bande du score global. |
| `hasError` | Au moins une issue `ERROR`. |
| `hasWarning` | Au moins une issue `WARNING`. |
| `extractedIdentity` | Champs `VALID` plus le type, le pays, la juridiction, le code et la version de schéma. |

### 3.1 Garde image

Mesures sur l’image décodée. Le petit côté d’analyse est ramené vers 320 px. La netteté retenue est la tuile 4×4 la plus nette (un verso pâle reste lisible si une bande l’est).

| Condition | Seuil | Raison, par priorité |
|---|---|---|
| Petit côté | &lt; 480 px | `TOO_SMALL` |
| Luminance moyenne | &lt; 22 | `LOW_LIGHT` |
| Luminance moyenne | &gt; 250 | `OVEREXPOSED` |
| Netteté | &lt; 4 | `IMAGE_TOO_BLURRY` |

Image vide ou illisible par le décodeur : erreur de validation, pas une décision.

Sur `until=decide` (parcours live et banc jusqu’à la décision) :

- flou → enveloppe `stoppedAt=quality`, aucun appel modèle ;
- trop petit, trop sombre ou surexposé → la garde est contournée, le modèle est appelé, et les faits voient une qualité lisible.

Hors `until=decide`, tout défaut de garde s’arrête à `stoppedAt=quality`.

Le parcours traite `stoppedAt=quality` comme une nouvelle capture, au même titre qu’une issue `RECAPTURE`.

### 3.2 Classe inconnue

Le parseur ne garde un code que s’il existe dans le catalogue actif. Sinon le code devient `UNKNOWN`, pays `ZZ`, type `UNKNOWN`.

Confiance de classe &lt; 0,80 : indicateur `DOCUMENT_UNKNOWN`. Si le modèle omet la confiance de classe alors qu’une édition a été résolue, la moyenne des confiances de champs la remplace ; sous 0,80, le même indicateur est ajouté.

`unknown` entraîne `REJECT` / `DOCUMENT_UNKNOWN`. Une pièce hors catalogue s’arrête à la première lecture : le parcours ne redemande pas la photo pour ce motif.

### 3.3 Mauvais côté

Le prompt annonce la face demandée (`FRONT` ou `BACK`). Après lecture, si le côté classé diffère et que le code est connu, une issue `L2 document_side_mismatch` (`ERROR`) est ajoutée. L’issue du moteur est `REVIEW`, même si la date lue est expirée : le mauvais côté est évalué avant l’expiration. Les deux raisons sont conservées. `DOCUMENT_SIDE_MISMATCH` est la première.

### 3.4 Expiration

`document_expired` est une issue `L3` de sévérité `ERROR`. Elle est calculée le jour de l’analyse, en UTC, et stockée dans `validation_json`. Le rejeu relit cette issue. Il ne recalcule pas la date.

L’issue du moteur suit `expired_outcome` de la politique :

| `expired_outcome` | Issue | Décision |
|---|---|---|
| `DECLINED` (défaut plateforme) | `REJECT` | `DECLINED` |
| `REVIEW` | `REVIEW` | `REVIEW` |

La raison est `document_expired`. Publier `APPROVED` pour une pièce expirée est refusé à la publication.

### 3.5 Champ requis absent

Un champ requis sans valeur reçoit le statut `MISSING` et l’issue `L2 missing_expected_field` (`WARNING`). Un champ facultatif vide est omis. Un champ présent mais de format invalide est `INVALID` ou `AMBIGUOUS` : il ne pose pas `missingRequired`. Il peut poser `hasError` ou `hasWarning`, ce qui empêche `PASS` et laisse `LOW_CONFIDENCE` si aucune raison plus haute ne s’applique.

### 3.6 MRZ

| Format du schéma | Statut | `mrzFailed` | Effet sur l’issue |
|---|---|---|---|
| `NONE` (permis du Québec) | `NOT_APPLICABLE`, score absent | non | Aucun. Le poids MRZ est redistribué dans le score. |
| `TD1`, `TD2`, `TD3`, bloc introuvable | `UNAVAILABLE`, score 0, issue `mrz_unavailable` (`WARNING`) | oui | `REVIEW`, raison `MRZ_MISMATCH` |
| Bloc parsé, chiffres en échec, aucune correction unique | `FAILED`, score 0,4, issue `mrz_check_digit_failed` | oui | `REVIEW`, raison `MRZ_MISMATCH` |
| Chiffres valides | `VALID`, score 1 | non | La MRZ remplace le nom, le prénom, la naissance et l’expiration visuels quand ils divergent. |

Correction acceptée : une seule substitution parmi `0↔O`, `1↔I`, `2↔Z`, `5↔S`, `8↔B` qui rétablit tous les chiffres. Zéro ou plusieurs candidates : échec, la lecture n’est pas corrigée.

Siècle : naissance `20yy` si la date n’est pas postérieure à aujourd’hui, sinon `19yy`. Expiration toujours `20yy`.

Largeurs : TD1 3 × 30, TD2 2 × 36, TD3 2 × 44. Alphabet `A–Z`, `0–9`, `<`.

Le statut `MISMATCH` est encore lu par le validateur comme un échec. `MrzEngine` ne l’écrit plus : une MRZ valide écrase la valeur visuelle divergente et reste `VALID`.

### 3.7 OCR faible

`lowOcr` est vrai si la confiance d’un champ **requis** est strictement inférieure à `ocr_review_at`.

| | Valeur |
|---|---|
| Défaut et plancher | 0,70 |
| Plafond publiable | 0,95 |

Le banc utilise 0,70. Le parcours live utilise le seuil figé sur la session. Le booléen est recalculé au rejeu à partir des confiances stockées et de ce seuil. `decideVision` ne compare pas les confiances lui-même.

### 3.8 Indicateur suspect

Indicateurs modèle acceptés, chacun devenu issue `L6` / `WARNING` :

- `suspicious_text`
- `suspicious_layout`
- `poor_image_quality`
- `possible_alteration`
- `unexpected_document_structure`

Tout autre code d’indicateur modèle est ignoré pour L6. `unexpected_document_structure` est aussi posé par le parseur quand la version ou le côté ne correspond à aucune édition active du code.

`suspicious` → `REVIEW` / `SUSPICIOUS_INDICATOR`. Ce n’est pas un refus.

### 3.8.1 Écart typographique

La lecture d’identité ne demande plus la typographie. Un second appel juge le style des intitulés et des valeurs. Java calcule les scores. Un statut `incoherent` sur un intitulé ou une valeur, léger ou fort, pose `typographyDeviation`.

Sur le parcours live, `/document/complete` attend seulement l’identité. La typographie tourne ensuite, pendant le verso ou le visage. La clôture du dossier attend ce second résultat. Le banc attend les deux appels.

`typographyDeviation` → `REVIEW` / `TYPOGRAPHY_DEVIATION`. Ce n’est pas un refus. Un bloc absent, `unmeasured` ou `not_applicable` ne pose pas ce fait. Le rejeu live relit `typography_json`. Un échec du second appel est une revue `provider_unavailable`.

### 3.9 Bande

```
avec MRZ :
  overall = 0,15·type + 0,20·qualité + 0,15·ocr + 0,25·champs + 0,15·mrz + 0,10·validation

sans MRZ (score null, format NONE) :
  overall = 0,15·type + 0,20·qualité + 0,15·ocr + 0,35·champs + 0,15·validation
```

| Composante | Calcul |
|---|---|
| Type | Confiance de classe, ou 0 si code absent, `UNKNOWN`, ou confiance absente |
| Qualité | 0 si illisible, sinon `1 − 0,25 ×` nombre de drapeaux sévères, plancher 0 |
| OCR | Moyenne des confiances des champs requis présents et non `MISSING` |
| Champs | Part des champs requis au statut `VALID` |
| Validation | 1, moins 0,35 par `ERROR`, moins 0,15 par `WARNING`, plancher 0 |

Chaque composante et le total sont arrondis à 4 décimales et ramenés dans `[0, 1]`.

| Bande | `overallScore` |
|---|---|
| `HIGH_CONFIDENCE` | ≥ 0,90 |
| `MEDIUM_CONFIDENCE` | ≥ 0,75 et &lt; 0,90 |
| `LOW_CONFIDENCE` | ≥ 0,55 et &lt; 0,75 |
| `REVIEW` | &lt; 0,55 |

`PASS` exige la bande `HIGH_CONFIDENCE`, aucun `ERROR` et aucun `WARNING`. Une bande haute avec une erreur ou un avertissement ne passe pas.

---

## 4. Ordre de décision

La première condition vraie fixe l’issue. Chaque condition suivante ajoute sa raison. L’issue déjà fixée ne change plus.

| Ordre | Condition | Issue si elle est la première | Raison ajoutée |
|---|---|---|---|
| 1 | `readable = false` | `RECAPTURE` | `captureReason`, ou `IMAGE_TOO_BLURRY` s’il est vide |
| 2 | `wrongSide` | `REVIEW` | `DOCUMENT_SIDE_MISMATCH` |
| 3 | `expired` | `REJECT` si `expired_outcome = DECLINED`, sinon `REVIEW` | `document_expired` |
| 4 | `unknown` | `REJECT` | `DOCUMENT_UNKNOWN` |
| 5 | `outsideCorridor` | `REJECT` | `unsupported_document` |
| 6 | `missingRequired` | `REVIEW` | `MISSING_REQUIRED_FIELD` |
| 7 | `mrzFailed` | `REVIEW` | `MRZ_MISMATCH` |
| 8 | `lowOcr` | `REVIEW` | `LOW_OCR_CONFIDENCE` |
| 9 | `suspicious` | `REVIEW` | `SUSPICIOUS_INDICATOR` |
| 10 | `typographyDeviation` | `REVIEW` | `TYPOGRAPHY_DEVIATION` |
| 11 | Issue encore vide, bande `HIGH_CONFIDENCE`, aucun `ERROR`, aucun `WARNING` | `PASS` | — |
| 12 | Reste | `REVIEW` | `LOW_CONFIDENCE` |

`outsideCorridor` est vrai seulement au rejeu live, quand le code classé est un schéma encore actif, qu’il n’est pas `UNKNOWN`, et qu’il est absent de la liste figée sur la session. Liste absente (banc, profil plateforme) : le corridor ne s’applique pas.

| Issue | `VerificationDecision` |
|---|---|
| `PASS` | `APPROVED` |
| `REVIEW` | `REVIEW` |
| `REJECT` | `DECLINED` |
| `RECAPTURE` | `null` |

Chaque raison devient un signal de code égal à la raison, issue `FAIL`, score absent.

Une issue `RECAPTURE` qui atteint la clôture de session (rejeu d’une ligne dont la décision est nulle) est enregistrée `REVIEW`, avec les mêmes raisons. À la capture, le parcours redemande la photo tant qu’il reste un essai, et ne clôt pas.

---

## 5. Ce que la politique peut changer

Deux champs seulement entrent dans `vision-1`. Le reste de la politique (`liveness`, similarité, essais, durée du lien) est lu par d’autres maillons.

| Champ | Défaut | Borne | Où il agit |
|---|---|---|---|
| `expired_outcome` | `DECLINED` | `DECLINED` ou `REVIEW` | Issue d’expiration |
| `ocr_review_at` | 0,70 | 0,70 à 0,95 | Fait `lowOcr` |
| Codes acceptés | Catalogue actif entier | Sous-ensemble du catalogue `ACTIVE` | `outsideCorridor` au rejeu |

La session fige la version de politique à sa création. Le rejeu relit cette version.

Le banc n’applique ni corridor ni seuil publié : profil plateforme, expiration en refus, OCR à 0,70.

---

## 6. Parcours live

### 6.1 Une face

1. Garde fichier, puis garde image.
2. Flou, ou plus tard issue `RECAPTURE` : la face est refusée et redemandée s’il reste un essai (`maxCaptureAttempts`, défaut 3).
3. Sinon le pipeline va jusqu’à `decide`. L’analyse acceptée est persistée.
4. Le verdict de session est le **rejeu** de cette ligne, avec la politique figée.
5. Décision autre que `APPROVED` : la face est redemandée s’il reste un essai. La ligne d’analyse est alors effacée. La raison montrée est la première de la liste, ou `LOW_CONFIDENCE`.
6. Dernier essai : la décision réelle est conservée et la vérification se termine sans visage. `rules_version = vision-1`.
7. `DOCUMENT_UNKNOWN` ou pièce non reconnue : pas de nouvel essai. La vérification se termine sur ce refus.
8. Recto `APPROVED` et un côté `BACK` actif pour le même code : le verso est demandé. L’identité conservée à la fin est celle du recto. Le verso doit être `APPROVED`. Sinon sa décision et ses raisons closent la session, avec l’identité du recto.
9. Verso d’un autre code que le recto : `REVIEW` / `DOCUMENT_MISMATCH`. Tant qu’il reste un essai verso, la photo est redemandée et la ligne verso est effacée.
10. Verso requis sans ligne persistée : `REVIEW` / `provider_unavailable`.

### 6.2 Verso du permis du Québec

Si le recto est `QUEBEC_DRIVER_LICENSE` et qu’un PDF417 est présent, une lecture fournie (code-barres, sans appel vision) est jugée par le même moteur. Elle n’est gardée que si l’issue est `PASS`. Sinon le verso passe par le modèle, avec le catalogue restreint à ce code.

### 6.3 Après le document

Le visage ne s’ouvre que si le document rejoué est `APPROVED`. `template-1` peut encore retirer cette approbation (`suspect`, `unsupported`, `a_verifier`) avant l’ouverture du défi. Un document qui n’est plus `APPROVED` est commis avec `rules_version = vision-1`. Le visage n’est pas appelé.

`RECAPTURE` d’alignement (`alignment_failed`) vient du gabarit, pas de `decideVision`.

### 6.4 Bac à sable

Une intégration `ky_test_` ne passe pas par ce moteur. Scénarios figés, `rules_version = m4-1`, zéro appel vision.

### 6.5 Fournisseur

| Échec | Tentatives | Décision si `until=decide` |
|---|---|---|
| Fournisseur injoignable | 2 | `REVIEW` / `provider_unavailable` |
| JSON hors contrat | 1 | `REVIEW` / `invalid_model_json` |
| Rejeu illisible | — | `REVIEW` / `provider_unavailable` |

Ces revues ne sont pas des approbations. Au moment de la capture, `provider_unavailable` redemande la face s’il reste un essai.

Le journal d’analyse porte des durées, le code de pièce, la bande, l’issue et `providerCalled`. Il ne porte ni le texte lu, ni l’image, ni le numéro de pièce.

---

## 7. Identité extraite

Clés présentes seulement si le champ correspondant est `VALID`, sauf le type, le pays, le code et la version de schéma, qui viennent de l’édition.

| Clé | Source |
|---|---|
| `first_name` | `firstName` |
| `last_name` | `lastName` |
| `birth_date` | `dateOfBirth`, ISO `yyyy-MM-dd` |
| `document_number` | `documentNumber` |
| `expiration_date` | `expirationDate` |
| `document_type` | Type de l’édition, en minuscules |
| `document_country` | Pays de l’édition |
| `issuing_jurisdiction` | Juridiction, si l’édition en a une |
| `document_code` | Code classé |
| `schema_version` | Version d’édition figée |

`decideVision` garde cette carte si elle n’est pas vide. Sinon il projette les signaux documentaires (`first_name`, `last_name`, `birth_date`, `document_type`, `document_country`, `issuing_jurisdiction`, `document_number`, `expiration_date`).

Catalogue actif seedé : `PASSPORT_TD3` (TD3, spécimen `UT`), `CANADA_PERMANENT_RESIDENT` (recto et verso, TD1, 2015), `QUEBEC_DRIVER_LICENSE` (recto et verso, `NONE`, 2024).

---

## 8. Règles

| ID | Règle |
|---|---|
| RG-V1-01 | `rules_version` de cette chaîne est `vision-1`. |
| RG-V1-02 | La première condition du §4 fixe l’issue. Les conditions suivantes ajoutent leurs raisons dans cet ordre. |
| RG-V1-03 | `PASS` mappe `APPROVED`, `REVIEW` mappe `REVIEW`, `REJECT` mappe `DECLINED`, `RECAPTURE` ne mappe aucune décision. |
| RG-V1-04 | Une image floue n’appelle pas le modèle. Le parcours la traite comme une nouvelle capture. |
| RG-V1-05 | Un document expiré ne peut pas être approuvé. Le défaut est le refus. La politique peut le faire passer en revue. |
| RG-V1-06 | Une classe `UNKNOWN` ou une confiance de classe &lt; 0,80 est un refus `DOCUMENT_UNKNOWN`, sans nouvel essai photo. |
| RG-V1-07 | Un code actif hors de la liste figée sur la session est un refus `unsupported_document`. |
| RG-V1-08 | Le mauvais côté est une revue, évaluée avant l’expiration. |
| RG-V1-09 | Une MRZ `NONE` ne crée ni échec ni revue. Une MRZ attendue introuvable ou aux chiffres invalides est une revue `MRZ_MISMATCH`. |
| RG-V1-10 | La confiance d’un champ requis sous `ocr_review_at` est une revue `LOW_OCR_CONFIDENCE`. Le plancher du seuil est 0,70. |
| RG-V1-11 | Un indicateur L6 est une revue `SUSPICIOUS_INDICATOR`. |
| RG-V1-11b | Un écart typographique `incoherent` est une revue `TYPOGRAPHY_DEVIATION`. |
| RG-V1-12 | `PASS` exige `HIGH_CONFIDENCE`, zéro `ERROR` et zéro `WARNING`. |
| RG-V1-13 | Tout autre cas est une revue `LOW_CONFIDENCE`. |
| RG-V1-14 | Le visage et le gabarit ne s’exécutent que sur un document `APPROVED`. Ils ne réécrivent pas les raisons documentaires d’un refus ou d’une revue. |
| RG-V1-15 | Une panne fournisseur ou un JSON hors contrat est une revue. Ce n’est pas une approbation. |
| RG-V1-16 | Le bac à sable n’entre pas dans `vision-1`. |
| RG-V1-17 | Le texte lu et l’image ne sont pas journalisés. |

---

## 9. Exemple

Pièce lisible, bon côté, non expirée, classe connue et dans le corridor, champs requis présents, MRZ `VALID` ou `NOT_APPLICABLE`, confiances au-dessus du seuil, aucun indicateur L6, aucun écart typographique, bande `HIGH_CONFIDENCE`, aucune issue.

```json
{
  "issue": "PASS",
  "verificationDecision": "APPROVED",
  "rulesVersion": "vision-1",
  "reasons": []
}
```

Même pièce, expirée, politique par défaut, et un champ requis sous le seuil :

```json
{
  "issue": "REJECT",
  "verificationDecision": "DECLINED",
  "rulesVersion": "vision-1",
  "reasons": ["document_expired", "LOW_OCR_CONFIDENCE"]
}
```

L’expiration a fixé l’issue. La faible confiance est conservée comme seconde raison. La bande n’est pas consultée pour choisir l’issue.
