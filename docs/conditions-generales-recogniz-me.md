# Conditions générales — Recogniz-Me

**Version :** 0.3 · **Date :** 31 décembre 2026  
**Statut :** brouillon en cours de relecture. Les services ne sont pas encore lancés. Ce texte ne fait pas foi.  
**Date d’entrée en vigueur :** `[DATE D’ENTRÉE EN VIGUEUR]`

## Article 1 — Parties et définitions

La plateforme Recogniz-Me est exploitée par `[DÉNOMINATION SOCIALE]`, `[FORME JURIDIQUE]`, immatriculée sous le numéro `[NUMÉRO D’IMMATRICULATION]`, dont le siège est situé `[ADRESSE DU SIÈGE]`, ci-après « Recogniz-Me ».

Le « Client » est l’organisation qui ouvre un compte et utilise la plateforme pour ses besoins professionnels. Un « Utilisateur autorisé » est une personne à laquelle le Client attribue un accès à la console ou aux outils d’administration. Une « Personne concernée » est la personne physique dont les données sont soumises à un service, à la demande du Client : personne vérifiée, personne authentifiée ou personne criblée. Une « Intégration » est la configuration qui relie un Produit aux systèmes du Client, en mode test ou production. Un « Produit » est un service vendu de la plateforme : vérification d’identité, authentification biométrique ou criblage AML. Un « Dossier » est le résultat daté d’une demande faite sur un Produit.

La « Personne vérifiée » est la personne dont le Client demande la vérification d’identité. La « Personne authentifiée » est la personne à laquelle le Client demande de confirmer qu’elle est bien la personne déjà enrôlée. La « Personne criblée » est la personne dont le Client soumet l’identité au criblage. Un « Enrôlement » est la référence faciale créée pour une organisation et une référence client, à partir d’une vérification d’identité live approuvée.

## Article 2 — Objet, acceptation et documents contractuels

Les présentes conditions générales régissent l’accès du Client au site Internet de Recogniz-Me et à l’ensemble des services proposés, ainsi que l’utilisation de ceux-ci. L’accès du Client au service est subordonné à l’acceptation des présentes conditions et au respect de celles-ci.

Elles s’appliquent au site public, à la console, à l’API, aux parcours hébergés et aux trois Produits vendus : la vérification d’identité, l’authentification biométrique et le criblage AML. La vérification d’identité est le Produit principal. Les deux autres Produits s’y rattachent lorsqu’ils en dépendent, sans se confondre avec elle. Le représentant qui accepte ces conditions déclare être habilité à engager le Client. La version applicable est celle présentée et acceptée lors de la souscription, sous réserve des modifications prévues à l’article 20.

En cas de contradiction, un accord particulier accepté par les deux parties prime pour le sujet qu’il régit. L’[accord de traitement des données](./accord-traitement-donnees-recogniz-me.md) (« DPA ») prime pour les questions de traitement des données personnelles pour le compte du Client. Les présentes conditions s’appliquent pour le reste.

Une Personne concernée qui ouvre un lien de parcours, ou dont le nom est soumis à un criblage, ne devient pas Client. Son consentement, lorsqu’il est recueilli, ne vaut pas acceptation de ce contrat commercial.

## Article 3 — Description de la plateforme et des services

Recogniz-Me est une plateforme SaaS destinée aux organisations. Elle met à disposition un compte, une console, une API, des clés d’intégration, un crédit d’usage et les Produits vendus.

Les Produits vendus sont, dans cet ordre :

- **la vérification d’identité**, Produit principal, qui lit une pièce, effectue les contrôles documentaires prévus, vérifie la présence réelle et compare le visage au portrait de la pièce, puis communique une décision motivée ;
- **l’authentification biométrique**, qui confirme qu’un visage présenté correspond à une référence déjà enrôlée pour une personne donnée, après une vérification d’identité live approuvée ;
- **le criblage AML**, qui compare une personne à des listes de sanctions, de personnes politiquement exposées, de proches ou apparentés, et de déchéances.

Chacun a sa propre intégration, sa propre clé et son propre tarif. Une clé d’un Produit ne donne pas accès à un autre. L’activation d’un Produit n’active pas les autres. Un Produit non activé pour le compte du Client ne fait pas partie de l’offre utilisée.

Seuls les types, pays, versions, faces de documents, listes et fonctions décrits dans l’offre ou la documentation applicable sont couverts. Un élément hors périmètre peut entraîner un refus, un arrêt du parcours ou l’absence de résultat exploitable.

## Article 4 — Compte, organisation et habilitations

Le Client tient à jour ses informations de compte et de facturation. Il désigne ses administrateurs, attribue à chaque Utilisateur autorisé les droits nécessaires à ses fonctions et retire sans délai les accès qui ne sont plus justifiés.

Les comptes sont nominatifs. Le Client veille au respect de ces conditions par ses Utilisateurs autorisés et informe Recogniz-Me de tout accès suspect ou de tout changement de représentant habilité.

## Article 5 — Intégration et sécurité des accès

Le Client conserve les clés d’API côté serveur, les sépare par Produit et par environnement, et ne les communique pas aux Personnes concernées. Il limite la diffusion des liens de parcours à leurs destinataires, vérifie les signatures des notifications reçues lorsqu’un Produit utilise les webhooks, et protège les dossiers et exports qu’il reçoit.

En cas de perte ou de compromission d’une clé, le Client la révoque dès que possible et en informe Recogniz-Me. Les intégrations doivent respecter la documentation applicable, notamment les limites d’appels et les conditions de réutilisation d’une clé d’idempotence. Une nouvelle demande distincte ne doit pas être confondue avec la répétition de la même demande.

## Article 6 — Bac à sable et production

Lorsque le Produit dispose d’un bac à sable, celui-ci est destiné à l’intégration et aux tests. Ses réponses sont simulées ou issues d’un corpus d’exercice, il ne débite pas de crédit et il ne doit recevoir ni documents, ni visages, ni autres données personnelles réelles. Un résultat de test ne constitue ni une preuve d’identité, ni une authentification, ni un criblage de conformité.

L’authentification biométrique n’a pas de bac à sable, pas de clé de test et pas de parcours simulé : toute session de ce Produit traite une personne réelle.

La production traite des demandes réelles sur les intégrations autorisées. Avant son ouverture à des personnes, le Client vérifie son parcours d’information, la réception des résultats, les conditions de revue, la configuration de conservation et la séparation des clés entre test et production.

## Article 7 — Vérification d’identité

La vérification d’identité est le Produit principal de la plateforme. Elle permet au Client de demander la preuve, à distance, qu’une personne présente une pièce prise en charge et que le visage capturé correspond au portrait de cette pièce. Le Client crée le dossier, remet le lien à la Personne vérifiée, puis lit la décision.

Selon la configuration et le document soumis, le service peut lire le recto et, lorsque la pièce l’exige, le verso. Une pièce hors catalogue, illisible ou hors corridor peut entraîner une reprise, un refus ou une revue.

Le parcours demande un consentement explicite au traitement biométrique avant la capture. Ce mécanisme ne remplace ni l’information que le Client doit fournir ni son analyse de la base juridique applicable.

La vérification d’identité n’authentifie pas une personne déjà enrôlée et ne crible pas un nom, sauf rattachement AML expressément configuré. Ce rattachement est décrit à l’article 9. L’enrôlement biométrique qui peut suivre une vérification approuvée est décrit à l’article 8. Ni l’authentification ni le criblage ne remplacent la décision d’identité.

## Article 8 — Authentification biométrique

L’authentification biométrique permet au Client de confirmer, à un instant donné, que le visage présenté est celui de l’enrôlement désigné par une référence client. Le service compare ce visage à cette référence uniquement. Il ne recherche pas à qui appartient un visage dans une galerie, ne relit pas de pièce d’identité et n’extrait pas d’état civil.

Le Client crée la session depuis son serveur, remet le lien à la Personne authentifiée, puis lit la décision. Seul le statut `approved` peut autoriser l’accès dans le système du Client. Les statuts `review`, `declined`, `failed`, `expired` et `cancelled` ne l’autorisent pas. Recogniz-Me ne crée pas la session applicative du Client et ne délivre pas de jeton de connexion.

L’enrôlement n’est possible qu’après une vérification d’identité live approuvée, lorsque l’option d’enrôlement est active et qu’une référence client est présente. Un selfie isolé, sans cette vérification, n’enrôle pas. L’enrôlement est distinct du dossier d’identité : la suppression ou l’échéance de ce dossier ne révoque pas l’enrôlement. Si la référence n’est plus nécessaire, le Client la révoque séparément. Après révocation, une nouvelle session sur cette référence est refusée.

Le parcours demande un consentement explicite avant toute capture. Un refus clôt la session sans image. La présence réelle est exigée. Une recapture reste dans la même session, dans la limite des essais prévus.

Une approbation décrit cet instant. Elle n’est pas un droit d’accès permanent. Un échec du prestataire produit `failed` : ce n’est ni une approbation ni un refus de la personne. Le Client traite `failed` comme une indisponibilité. La décision est rendue dans la réponse de clôture et peut être relue ensuite. Ce Produit n’envoie pas de webhook.

Le Client n’enrôle que des personnes dont l’identité a déjà été vérifiée dans les conditions de l’article 7. Il n’utilise une session `approved` que pour l’accès ou l’action annoncés à la personne. Avant d’ouvrir le parcours, il vérifie que l’intégration live existe, que le solde est suffisant et que les personnes concernées sont déjà enrôlées.

## Article 9 — Criblage AML

Le criblage AML permet au Client de soumettre une personne, ou l’identité lue sur une pièce lorsque le criblage est rattaché à une vérification d’identité, et de recevoir une issue datée. Les catégories couvertes sont les sanctions, les personnes politiquement exposées, les proches ou apparentés, et les déchéances. Les médias défavorables, les personnes morales, les bénéficiaires effectifs et la surveillance continue ne font pas partie de ce Produit.

Le score mesure une ressemblance de nom et d’attributs. Il n’est pas une probabilité que la personne soit celle de la liste. Un dossier `failed` signifie que le moteur n’a pas conclu ; il ne signifie pas que la personne est écartée. Le Client ne traite pas un échec comme un résultat `clear`.

Le Client peut créer un criblage seul, ou rattacher un criblage à une vérification d’identité selon sa politique : ignorer, envoyer en revue, ou bloquer. Le nom saisi à la création d’une vérification n’est pas, à lui seul, le sujet du criblage rattaché. Le sujet rattaché est l’identité lue sur la pièce. Lorsqu’un criblage est rattaché, les deux Produits restent distincts. Une qualification ultérieure met à jour le dossier de criblage et ne réécrit pas une décision d’identité déjà rendue.

Les issues d’un dossier conclu sont `clear`, `potential_match` ou `confirmed_match`. Le Client peut qualifier une correspondance comme faux positif ou vrai positif, avec un motif. Cette qualification porte sur le couple formé par ce sujet et cette entité listée. Elle ne retire pas l’entité des listes. Le criblage est un contrôle à un instant donné. Un changement ultérieur des listes ne rouvre pas le dossier. Un nouveau contrôle est un nouveau dossier.

Le Client fournit des données exactes, examine les correspondances qui le nécessitent et conserve la trace de sa revue lorsque ses obligations l’exigent.

## Article 10 — Usages autorisés et interdits

Le Client utilise la plateforme et chaque Produit pour une finalité licite et déterminée. Il ne les utilise pas pour surveiller une personne à son insu, constituer une base biométrique sans finalité autorisée, identifier une personne dans une foule, vérifier ou cribler des tiers sans droit, contourner les règles de protection des données ou prendre une mesure discriminatoire ou autrement illicite.

Il lui est également interdit de partager des accès sans autorisation, de contourner les contrôles d’accès ou limites techniques, de perturber le service, ou de revendre l’accès à la plateforme sans accord écrit. Cela n’empêche pas le Client d’intégrer un parcours à son propre service pour ses besoins professionnels convenus.

## Article 11 — Information et consentement des Personnes concernées

Le Client informe la Personne concernée de son identité, de la finalité du traitement, des données nécessaires, de la base juridique applicable et des moyens d’exercer ses droits. Il choisit une configuration et un parcours compatibles avec les exigences du pays et de l’usage concernés.

Lorsque le parcours recueille un consentement, le Client respecte le refus ou le retrait et prévoit une solution de rechange lorsque la loi ou le contexte l’exige. Le consentement recueilli dans le parcours ne remplace pas cette information. Pour un criblage réalisé sans parcours hébergé, le Client reste responsable de l’information et de la base juridique applicables à la Personne criblée.

## Article 12 — Résultats, revue et obligations réglementaires

Un résultat favorable, défavorable, à revoir ou en échec résulte des données fournies et des contrôles exécutés. Des erreurs, une absence de résultat ou un besoin de revue restent possibles. Le Client interprète le résultat dans son contexte, organise une revue humaine lorsqu’elle est nécessaire et traite les demandes de contestation qui relèvent de lui.

Le Client demeure responsable de ses décisions d’entrée en relation, d’accès, de maintien ou de refus de service, et de ses obligations de connaissance du client, de lutte contre le blanchiment et de tenue de dossiers. Recogniz-Me ne garantit ni l’acceptation d’une preuve par une autorité, ni l’exhaustivité des listes, ni la conformité réglementaire globale du Client.

## Article 13 — Tarifs, crédits, paiements et contestations

La production fonctionne sur crédit prépayé de l’organisation, sauf accord commercial différent. La recharge est effectuée via le moyen de paiement proposé. Le crédit est commun à l’organisation ; chaque Produit débite sa propre unité. Le tarif unitaire, la devise et les taxes applicables sont indiqués dans l’offre acceptée ou dans la console avant l’achat. Le crédit est destiné à l’usage des services.

Pour la vérification d’identité en production, le solde suffisant est contrôlé à la création du dossier. Le crédit est débité lorsque le service enregistre un résultat facturable, y compris un refus ou une revue lorsqu’ils clôturent le parcours facturable. La vérification seule est configurée à 0,80 USD. Lorsqu’un criblage est rattaché, le montant configuré est 1,30 USD.

Pour l’authentification live, le solde est contrôlé à la création de la session. Le tarif configuré est 0,10 USD. Le débit intervient à la décision lorsque la session est `approved`, `review`, ou `declined` pour la présence, le score ou le plafond d’essais. Aucun débit n’intervient en cas de refus de consentement, d’enrôlement inactif, d’échec, d’expiration ou d’annulation. Une recapture, une revue ou le rejeu de la même demande ne débite pas une seconde fois.

Pour le criblage live, le solde est contrôlé à la création. Le tarif configuré est 0,50 USD. Le débit intervient lorsqu’un dossier est conclu. Un dossier `failed` n’est pas débité. Le bac à sable n’est pas débité. Une qualification et le rejeu de la même demande ne débitent pas une seconde fois. Un criblage créé seul reste à 0,50 USD.

Un débit n’implique pas que la personne ait été approuvée, authentifiée, ou écartée de toute correspondance. Le journal de crédit permet de consulter les opérations enregistrées.

Pour contester une opération, le Client contacte [contact@recogniz-me.com](mailto:contact@recogniz-me.com) en précisant sa date et son identifiant, sans transmettre de document d’identité ni d’image de visage par e-mail. Les conditions de remboursement, d’expiration éventuelle du crédit et de traitement du solde à la clôture sont : `[RÈGLES COMMERCIALES À COMPLÉTER]`, sous réserve des règles impératives applicables.

## Article 14 — Disponibilité, support et maintenance

La plateforme et les services peuvent être affectés par des opérations de maintenance, des incidents, une défaillance de réseau ou l’indisponibilité d’un prestataire. Recogniz-Me annonce les interruptions planifiées lorsqu’elles sont prévisibles et s’efforce de rétablir le service dans un délai raisonnable. Aucun taux de disponibilité ni délai d’intervention garanti ne s’applique sans engagement écrit distinct.

Le support est joignable à [contact@recogniz-me.com](mailto:contact@recogniz-me.com). Le Client utilise les identifiants techniques nécessaires au diagnostic et ne communique des pièces, des images ou des données de criblage que par un canal sécurisé convenu.

## Article 15 — Données personnelles et sous-traitance

Pour les données des Personnes concernées traitées sur instruction du Client, le Client agit comme responsable du traitement et Recogniz-Me comme sous-traitant, sauf répartition différente et documentée pour une opération déterminée. Recogniz-Me agit comme responsable du traitement pour ses propres finalités, notamment la gestion des comptes, du support et de la facturation.

Le [DPA](./accord-traitement-donnees-recogniz-me.md) encadre les instructions, les mesures de sécurité, les sous-traitants ultérieurs, les transferts internationaux, l’assistance en matière de droits et les notifications d’incident. La [politique de confidentialité](./politique-confidentialite-recogniz-me.md) présente les traitements aux personnes concernées. Les questions relatives aux données personnelles peuvent être envoyées à [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com).

## Article 16 — Conservation, export et suppression

Les échéances applicables sont décrites dans la [politique de conservation des données](./politique-retention-donnees-recogniz-me.md) et dans le DPA. Le Client choisit une durée adaptée, vérifie les échéances et exporte les éléments qu’il doit garder avant leur purge. Il protège les copies qu’il exporte et fixe leur propre durée de conservation.

L’expiration d’un lien ne supprime pas le dossier. La suppression d’un dossier de vérification ne signifie pas l’effacement simultané de toutes les sauvegardes, ni la suppression d’un criblage rattaché, ni la révocation d’un enrôlement biométrique distinct. Les sessions d’authentification et les dossiers de criblage ont leur propre échéance. Le Client révoque les enrôlements devenus inutiles. À la fin du contrat, la restitution et la suppression sont organisées selon le DPA et les obligations légales applicables.

## Article 17 — Confidentialité

Chaque partie protège les informations non publiques reçues de l’autre, n’y accède que pour exécuter le contrat et ne les communique qu’aux personnes ou prestataires qui en ont besoin et sont soumis à une obligation de confidentialité appropriée.

Cette obligation ne couvre pas une information devenue publique sans manquement, déjà détenue licitement, reçue légalement d’un tiers ou développée indépendamment. Si une autorité exige une communication, la partie concernée la limite à ce qui est requis et informe l’autre partie lorsque la loi le permet. La confidentialité continue après la fin du contrat tant que l’information reste protégée.

## Article 18 — Propriété intellectuelle et droits d’utilisation

Recogniz-Me et ses concédants conservent leurs droits sur la plateforme, ses logiciels, sa documentation et ses signes distinctifs. Le Client reçoit, pour la durée du contrat, un droit non exclusif d’utiliser le site, la plateforme et la documentation pour les finalités professionnelles convenues. Chaque partie conserve les droits qu’elle détient sur les éléments qu’elle fournit.

Le Client autorise Recogniz-Me à utiliser les données et contenus fournis dans la seule mesure nécessaire à l’exécution des services et dans les limites du DPA pour les données personnelles. Le Client peut utiliser les résultats et exports pour les finalités convenues et ses obligations de preuve, sans préjudice des droits des personnes concernées.

## Article 19 — Responsabilité

Chaque partie répond des manquements qui lui sont imputables, dans les conditions fixées par le droit applicable. Le Client est notamment responsable de la licéité de ses instructions, des choix de configuration qui lui appartiennent et des décisions qu’il prend sur la base des résultats.

Le plafond éventuel, son mode de calcul et les exclusions ou exceptions convenues sont : `[PLAFOND, PÉRIODE DE RÉFÉRENCE ET EXCEPTIONS À VALIDER]`. Aucune clause n’exclut une responsabilité qui ne peut être écartée, ni ne limite les droits impératifs des personnes concernées.

## Article 20 — Durée, suspension, résiliation et modifications

Le contrat prend effet à l’acceptation et reste en vigueur jusqu’à sa résiliation, sauf durée particulière convenue. Chaque partie peut résilier selon un préavis de `[DÉLAI DE PRÉAVIS]`. En cas de manquement remédiable, la partie concernée reçoit une notification écrite et dispose de `[DÉLAI DE RÉGULARISATION]` pour y remédier. Une suspension immédiate et proportionnée peut intervenir en cas de risque de sécurité grave, d’usage illicite ou d’obligation légale. Recogniz-Me informe le Client dès que possible, sauf interdiction légale.

La résiliation met fin aux accès au site client, à la console, à l’API et aux Produits, sous réserve des modalités d’export, de restitution ou de suppression convenues. Elle n’efface ni les sommes déjà dues ni les obligations destinées à survivre au contrat. Le sort des crédits non utilisés suit l’article 13.

Toute modification substantielle est notifiée au moins `[DÉLAI DE NOTIFICATION]` avant son entrée en vigueur, sauf exigence légale ou urgence de sécurité. Le Client peut résilier avant cette date dans les conditions indiquées dans la notification. Les modifications de tarifs ne s’appliquent pas rétroactivement aux opérations déjà décomptées.

## Article 21 — Droit applicable, litiges et notifications

Le contrat est régi par le droit de `[JURIDICTION À COMPLÉTER]`, sous réserve des dispositions impératives applicables. Les parties cherchent d’abord à résoudre amiablement le différend. À défaut d’accord, le litige est porté devant `[TRIBUNAUX COMPÉTENTS OU MODE DE RÈGLEMENT À COMPLÉTER]`, dans les limites permises par la loi.

Les notifications contractuelles sont envoyées aux coordonnées de l’administrateur désigné par le Client et, pour Recogniz-Me, à `[ADRESSE DE NOTIFICATION CONTRACTUELLE]`. Pour les échanges courants : [contact@recogniz-me.com](mailto:contact@recogniz-me.com).

---

### Avant publication — notes internes à retirer

- Compléter l’identité de l’éditeur, les modalités de notification, la juridiction, les préavis, le régime de responsabilité et le sort des crédits.
- Faire valider le DPA et les politiques associées, puis vérifier que le processus d’acceptation présente et enregistre la bonne version des conditions.
- Aligner la page publique `/legal/terms`, qui décrit encore uniquement un service de vérification d’identité.
