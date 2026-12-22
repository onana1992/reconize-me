# Conditions générales — Recogniz-Me

**Version :** 0.1 · **Date :** 21 décembre 2026  
**Statut :** projet B2B à compléter et à valider avant publication  
**Date d’entrée en vigueur :** `[DATE D’ENTRÉE EN VIGUEUR]`

## Article 1 — Parties et définitions

Le service Recogniz-Me est exploité par `[DÉNOMINATION SOCIALE]`, `[FORME JURIDIQUE]`, immatriculée sous le numéro `[NUMÉRO D’IMMATRICULATION]`, dont le siège est situé `[ADRESSE DU SIÈGE]`, ci-après « Recogniz-Me ».

Le « Client » est l’organisation qui souscrit au service pour ses besoins professionnels. Un « Utilisateur autorisé » est une personne à laquelle le Client attribue un accès. La « Personne vérifiée » est la personne dont le Client demande la vérification d’identité. Une « Intégration » désigne la configuration qui relie le service aux systèmes du Client en mode test ou production.

## Article 2 — Objet, acceptation et documents contractuels

Les présentes conditions régissent l’accès au service, son utilisation et son paiement. Le représentant qui les accepte déclare être habilité à engager le Client. La version applicable est celle présentée et acceptée lors de la souscription, sous réserve des modifications prévues à l’article 17.

En cas de contradiction, un accord particulier accepté par les deux parties prime pour le sujet qu’il régit. L’accord de traitement des données (« DPA ») prime pour les questions de traitement des données personnelles pour le compte du Client. Les présentes conditions s’appliquent pour le reste. Une Personne vérifiée qui ouvre un lien de parcours ne devient pas Client ; son consentement au traitement biométrique ne vaut pas acceptation de ce contrat commercial.

## Article 3 — Description et périmètre du service

Recogniz-Me fournit un service de vérification d’identité à distance, accessible via une console, une API et un parcours hébergé. Selon la configuration et le document soumis, le service peut lire la pièce, effectuer des contrôles documentaires, vérifier la présence réelle et comparer le visage au portrait de la pièce. Il communique un résultat et, lorsque disponibles, les motifs associés.

Seuls les types, pays, versions et faces de documents pris en charge dans l’offre ou la documentation applicable sont couverts. Une pièce hors périmètre peut entraîner un refus ou l’arrêt du parcours. Les fonctionnalités annoncées, notamment l’authentification biométrique et le criblage AML, ne font pas partie de l’offre souscrite sauf activation expressément convenue.

## Article 4 — Compte, organisation et habilitations

Le Client tient à jour ses informations de compte et de facturation. Il désigne ses administrateurs, attribue à chaque Utilisateur autorisé les droits nécessaires à ses fonctions et retire sans délai les accès qui ne sont plus justifiés.

Les comptes sont nominatifs. Le Client veille au respect de ces conditions par ses Utilisateurs autorisés et informe Recogniz-Me de tout accès suspect ou de tout changement de représentant habilité.

## Article 5 — Intégration et sécurité des accès

Le Client conserve les clés d’API côté serveur, les sépare par environnement et ne les communique pas aux Personnes vérifiées. Il limite la diffusion des liens de parcours à leurs destinataires, vérifie les signatures des notifications reçues lorsqu’il utilise les webhooks et protège les dossiers et exports qu’il reçoit.

En cas de perte ou de compromission d’une clé, le Client la révoque dès que possible et en informe Recogniz-Me. Les intégrations doivent respecter la documentation applicable, notamment les limites d’appels et les conditions de réutilisation d’une clé d’idempotence. Une nouvelle demande distincte ne doit pas être confondue avec la répétition de la même demande.

## Article 6 — Bac à sable et production

Le bac à sable est destiné à l’intégration et aux tests ; ses réponses sont simulées, il ne débite pas de crédit et il ne doit recevoir ni documents, ni visages, ni autres données personnelles réelles. Un résultat de test ne constitue pas une preuve d’identité.

La production traite des demandes réelles sur les intégrations autorisées. Avant son ouverture à des personnes, le Client vérifie son parcours d’information, la réception des résultats, les conditions de revue, la configuration de conservation et la séparation des clés entre test et production.

## Article 7 — Usages autorisés et interdits

Le Client utilise le service pour une finalité de vérification licite et déterminée. Il ne l’utilise pas pour surveiller une personne à son insu, constituer une base biométrique sans finalité autorisée, vérifier des tiers sans droit, contourner les règles de protection des données ou prendre une mesure discriminatoire ou autrement illicite.

Il lui est également interdit de partager des accès sans autorisation, de contourner les contrôles d’accès ou limites techniques, de perturber le service, ou de revendre l’accès au service sans accord écrit. Cela n’empêche pas le Client d’intégrer le parcours à son propre service pour ses besoins professionnels convenus.

## Article 8 — Information et consentement de la Personne vérifiée

Le Client informe la Personne vérifiée de son identité, de la finalité du contrôle, des données nécessaires, de la base juridique applicable et des moyens d’exercer ses droits. Il choisit une configuration et un parcours compatibles avec les exigences du pays et de l’usage concernés.

Le parcours Recogniz-Me demande un consentement explicite au traitement biométrique avant la capture. Ce mécanisme ne remplace ni l’information que le Client doit fournir ni son analyse de la base juridique applicable. Le Client respecte le refus ou le retrait du consentement et prévoit une solution de rechange lorsque la loi ou le contexte l’exige.

## Article 9 — Résultats, revue et obligations réglementaires

Un résultat favorable, défavorable ou à revoir résulte des données fournies et des contrôles exécutés. Des erreurs, une absence de résultat ou un besoin de revue restent possibles. Le Client interprète le résultat dans son contexte, organise une revue humaine lorsqu’elle est nécessaire et traite les demandes de contestation qui relèvent de lui.

Le Client demeure responsable de ses décisions d’entrée en relation, de maintien ou de refus de service et de ses obligations de connaissance du client, de lutte contre le blanchiment et de tenue de dossiers. Recogniz-Me ne garantit ni l’acceptation d’une preuve par une autorité ni la conformité réglementaire globale du Client.

## Article 10 — Tarifs, crédits, paiements et contestations

Le service de production fonctionne sur crédit prépayé de l’organisation, sauf accord commercial différent. La recharge est effectuée via le moyen de paiement proposé. Le tarif unitaire, la devise et les taxes applicables sont indiqués dans l’offre acceptée ou dans la console avant l’achat. Le crédit est destiné à l’usage du service.

Pour la vérification d’identité en production, le solde suffisant est contrôlé à la création du dossier. Le crédit est débité lorsque le service enregistre un résultat facturable, y compris un refus ou une revue lorsqu’ils clôturent le parcours facturable. Un débit n’implique pas que la vérification ait été approuvée. Le journal de crédit permet de consulter les opérations enregistrées.

Pour contester une opération, le Client contacte [contact@recogniz-me.com](mailto:contact@recogniz-me.com) en précisant sa date et son identifiant, sans transmettre de document d’identité par e-mail. Les conditions de remboursement, d’expiration éventuelle du crédit et de traitement du solde à la clôture sont : `[RÈGLES COMMERCIALES À COMPLÉTER]`, sous réserve des règles impératives applicables.

## Article 11 — Disponibilité, support et maintenance

Le service peut être affecté par des opérations de maintenance, des incidents, une défaillance de réseau ou l’indisponibilité d’un prestataire. Recogniz-Me annonce les interruptions planifiées lorsqu’elles sont prévisibles et s’efforce de rétablir le service dans un délai raisonnable. Aucun taux de disponibilité ni délai d’intervention garanti ne s’applique sans engagement écrit distinct.

Le support est joignable à [contact@recogniz-me.com](mailto:contact@recogniz-me.com). Le Client utilise les identifiants techniques nécessaires au diagnostic et ne communique des pièces ou des images que par un canal sécurisé convenu.

## Article 12 — Données personnelles et sous-traitance

Pour les données des Personnes vérifiées traitées sur instruction du Client, le Client agit comme responsable du traitement et Recogniz-Me comme sous-traitant, sauf répartition différente et documentée pour une opération déterminée. Recogniz-Me agit comme responsable du traitement pour ses propres finalités, notamment la gestion des comptes, du support et de la facturation.

Le DPA encadre les instructions, les mesures de sécurité, les sous-traitants ultérieurs, les transferts internationaux, l’assistance en matière de droits et les notifications d’incident. La [politique de confidentialité](./politique-confidentialite-recogniz-me.md) présente les traitements aux personnes concernées. Les questions relatives aux données personnelles peuvent être envoyées à [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com).

## Article 13 — Conservation, export et suppression

Les échéances applicables sont décrites dans la [politique de conservation des données](./politique-retention-donnees-recogniz-me.md) et dans le DPA. Le Client choisit une durée adaptée, vérifie les échéances et exporte les éléments qu’il doit garder avant leur purge. Il protège les copies qu’il exporte et fixe leur propre durée de conservation.

L’expiration d’un lien ne supprime pas le dossier. La suppression d’un dossier actif ne signifie pas l’effacement simultané de toutes les sauvegardes ni, lorsqu’il existe, la révocation d’un enrôlement biométrique distinct. À la fin du contrat, la restitution et la suppression sont organisées selon le DPA et les obligations légales applicables.

## Article 14 — Confidentialité

Chaque partie protège les informations non publiques reçues de l’autre, n’y accède que pour exécuter le contrat et ne les communique qu’aux personnes ou prestataires qui en ont besoin et sont soumis à une obligation de confidentialité appropriée.

Cette obligation ne couvre pas une information devenue publique sans manquement, déjà détenue licitement, reçue légalement d’un tiers ou développée indépendamment. Si une autorité exige une communication, la partie concernée la limite à ce qui est requis et informe l’autre partie lorsque la loi le permet. La confidentialité continue après la fin du contrat tant que l’information reste protégée.

## Article 15 — Propriété intellectuelle et droits d’utilisation

Recogniz-Me et ses concédants conservent leurs droits sur la plateforme, ses logiciels, sa documentation et ses signes distinctifs. Le Client reçoit, pour la durée du contrat, un droit non exclusif d’utiliser le service et sa documentation pour les finalités professionnelles convenues. Chaque partie conserve les droits qu’elle détient sur les éléments qu’elle fournit.

Le Client autorise Recogniz-Me à utiliser les données et contenus fournis dans la seule mesure nécessaire à l’exécution du service et dans les limites du DPA pour les données personnelles. Le Client peut utiliser les résultats et exports pour les finalités convenues et ses obligations de preuve, sans préjudice des droits des personnes concernées.

## Article 16 — Responsabilité

Chaque partie répond des manquements qui lui sont imputables, dans les conditions fixées par le droit applicable. Le Client est notamment responsable de la licéité de ses instructions, des choix de configuration qui lui appartiennent et des décisions qu’il prend sur la base des résultats.

Le plafond éventuel, son mode de calcul et les exclusions ou exceptions convenues sont : `[PLAFOND, PÉRIODE DE RÉFÉRENCE ET EXCEPTIONS À VALIDER]`. Aucune clause n’exclut une responsabilité qui ne peut être écartée, ni ne limite les droits impératifs des personnes concernées.

## Article 17 — Durée, suspension, résiliation et modifications

Le contrat prend effet à l’acceptation et reste en vigueur jusqu’à sa résiliation, sauf durée particulière convenue. Chaque partie peut résilier selon un préavis de `[DÉLAI DE PRÉAVIS]`. En cas de manquement remédiable, la partie concernée reçoit une notification écrite et dispose de `[DÉLAI DE RÉGULARISATION]` pour y remédier. Une suspension immédiate et proportionnée peut intervenir en cas de risque de sécurité grave, d’usage illicite ou d’obligation légale. Recogniz-Me informe le Client dès que possible, sauf interdiction légale.

La résiliation met fin aux accès, sous réserve des modalités d’export, de restitution ou de suppression convenues. Elle n’efface ni les sommes déjà dues ni les obligations destinées à survivre au contrat. Le sort des crédits non utilisés suit l’article 10.

Toute modification substantielle est notifiée au moins `[DÉLAI DE NOTIFICATION]` avant son entrée en vigueur, sauf exigence légale ou urgence de sécurité. Le Client peut résilier avant cette date dans les conditions indiquées dans la notification. Les modifications de tarifs ne s’appliquent pas rétroactivement aux opérations déjà décomptées.

## Article 18 — Droit applicable, litiges et notifications

Le contrat est régi par le droit de `[JURIDICTION À COMPLÉTER]`, sous réserve des dispositions impératives applicables. Les parties cherchent d’abord à résoudre amiablement le différend. À défaut d’accord, le litige est porté devant `[TRIBUNAUX COMPÉTENTS OU MODE DE RÈGLEMENT À COMPLÉTER]`, dans les limites permises par la loi.

Les notifications contractuelles sont envoyées aux coordonnées de l’administrateur désigné par le Client et, pour Recogniz-Me, à `[ADRESSE DE NOTIFICATION CONTRACTUELLE]`. Pour les échanges courants : [contact@recogniz-me.com](mailto:contact@recogniz-me.com).

---

### Avant publication — notes internes à retirer

- Compléter l’identité de l’éditeur, les modalités de notification, la juridiction, les préavis, le régime de responsabilité et le sort des crédits.
- Harmoniser la documentation de facturation : des textes historiques indiquent **0,90 USD et un débit à la création** ; l’API et la console configurent **0,80 USD pour la vérification seule**, et le débit intervient lors d’un résultat facturable. Confirmer l’offre qui sera présentée au Client avant publication.
- Faire valider le DPA et les politiques associées, puis vérifier que le processus d’acceptation présente et enregistre la bonne version des conditions.
