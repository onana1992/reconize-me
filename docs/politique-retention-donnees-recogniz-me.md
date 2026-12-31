# Politique de conservation des données — Recogniz-Me

**Version :** 0.1 · **Date :** 21 décembre 2026  
**Statut :** brouillon en cours de relecture. Les services ne sont pas encore lancés. Ce texte ne fait pas foi.  
**Éditeur :** `[DÉNOMINATION SOCIALE]` · **Contact :** [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com)

Cette politique complète la [politique de confidentialité de Recogniz-Me](./politique-confidentialite-recogniz-me.md). Elle décrit combien de temps les données sont conservées sur la plateforme, à partir de quelle date et comment demander leur suppression. L’[accord de traitement des données](./accord-traitement-donnees-recogniz-me.md) encadre les instructions du Client et le sort des données en fin de contrat.

## 1. Qui fixe les durées ?

Pour les vérifications et les autres traitements réalisés à la demande d’un Client, ce Client définit la finalité et la durée nécessaire. Recogniz-Me agit comme sous-traitant et applique la politique de l’intégration associée au dossier. Pour ses propres traitements, notamment la gestion des comptes, la facturation et le support, Recogniz-Me détermine les durées selon la finalité et les obligations applicables.

Le réglage par défaut est une configuration du produit, pas une durée imposée par la loi. Le Client choisit la durée la plus courte compatible avec ses obligations et n’envoie pas de données réelles dans le bac à sable.

## 2. Durées appliquées sur la plateforme

- **Dossier de vérification d’identité : 36 mois par défaut, réglables de 1 à 60 mois.** Une échéance est calculée à la création, puis recalculée à partir de la première décision enregistrée. Une révision ultérieure de la décision ne relance pas le délai. La règle couvre le dossier, notamment les champs extraits, les analyses, les signaux, le consentement, les contrôles d’appareil et les captures de document ou de visage encore présentes dans le dossier.
- **Session d’authentification biométrique : 36 mois par défaut, réglables de 1 à 60 mois, à partir de la création de la session** pour les nouvelles sessions. Cela couvre la décision, les contrôles et les captures de la session encore présentes. La référence faciale enrôlée suit une règle distincte (§ 3).
- **Dossier de criblage AML : 36 mois par défaut, réglables de 1 à 60 mois, à partir de la création.** Cela couvre les données soumises, le résultat et les correspondances enregistrées. Un criblage lié à une vérification dispose de sa propre échéance : supprimer la vérification ne suffit pas à supprimer le criblage.
- **Événements du journal d’audit : 12 mois par défaut, à partir de leur enregistrement.** Ils sont purgés séparément. La suppression d’un dossier peut laisser une trace d’audit de l’action, sans conserver pour autant le dossier lui-même. Cette durée ne s’applique pas automatiquement aux journaux techniques de l’hébergeur.
- **Liens hébergés : 1 heure par défaut.** Pour une vérification d’identité, la durée de validité est configurable de 15 minutes à 72 heures. L’expiration du lien bloque l’accès au parcours ; elle ne supprime pas le dossier ni les données déjà recueillies.

Un changement de politique ne recalcule pas automatiquement les échéances déjà enregistrées. Pour établir la date applicable à un dossier, reportez-vous à son échéance de conservation (`retained_until`, lorsqu’elle est affichée ou renvoyée). Les dossiers de vérification migrés depuis l’ancienne règle peuvent conserver une échéance calculée sur cinq ans.

## 3. Enrôlement biométrique

Quand l’authentification biométrique est activée et qu’une référence faciale est enrôlée, celle-ci est distincte du dossier d’identité et des sessions d’authentification. **La purge du dossier d’origine ne révoque pas l’enrôlement.** Si la référence n’est plus nécessaire, le Client doit révoquer l’enrôlement séparément.

La révocation ou le remplacement déclenche la suppression de l’ancienne référence dans la collection faciale. La fiche historique et les traces d’audit restent distinctes du vecteur facial. Aucune durée maximale de purge automatique de la fiche d’enrôlement n’est fixée dans cette version de la politique.

## 4. Données de compte, de support et de facturation

- **Comptes et accès :** conservés pour administrer le compte tant que la relation est active. À la clôture, le traitement des données résiduelles et le calendrier de suppression doivent être confirmés selon la catégorie et le contrat. La désactivation d’un accès ne vaut pas suppression de ses données.
- **Demandes de support et de confidentialité :** conservées pour traiter la demande, assurer son suivi et, si nécessaire, établir la preuve de son traitement ou gérer une réclamation. La durée d’archivage doit être validée avant publication.
- **Facturation et transactions :** les pièces requises sont conservées selon les obligations comptables et fiscales applicables à l’entité qui facture. Elles suivent une règle distincte des dossiers d’identité.
- **Journaux techniques :** conservés pour l’exploitation et la sécurité. La durée dépend des réglages de chaque système ; elle doit être confirmée séparément de celle du journal d’audit.

## 5. Suppression, sauvegardes et sous-traitants

Une tâche quotidienne traite les dossiers arrivés à échéance et supprime leurs enregistrements applicatifs ainsi que les objets multimédias associés dans le stockage actif. L’échéance rend le dossier admissible à la purge ; la suppression n’intervient pas nécessairement à l’heure exacte de l’échéance. Un utilisateur du Client disposant des droits requis peut aussi supprimer un dossier avant cette échéance depuis la console.

La suppression en production ne signifie pas que les données disparaissent simultanément de toutes les sauvegardes, anciennes versions de stockage ou copies détenues par les sous-traitants. Leurs délais propres doivent être confirmés selon les configurations de production et les accords applicables. Aucune durée unique n’est annoncée pour ces copies. En cas d’obligation légale de conservation, la portée, la durée et les restrictions d’accès doivent être documentées ; le Client ne doit pas présumer que la purge automatique sera suspendue.

## 6. Export, fin de contrat et demandes

Le Client peut exporter les dossiers d’identité sélectionnés encore conservés, ainsi que les captures disponibles, avant leur échéance. Il lui appartient de vérifier le contenu de l’export et de conserver sa copie pendant la durée requise. Par exemple, si une règle applicable au Client exige cinq ans de conservation, le réglage par défaut de 36 mois ne suffit pas : le Client doit configurer une durée appropriée lorsque possible ou exporter les éléments requis avant la purge.

En fin de contrat, les modalités de restitution ou de suppression sont définies dans l’accord de traitement des données. La fermeture d’un compte ne doit pas être interprétée comme une purge immédiate de tous les dossiers. Pour un export, une suppression anticipée ou une exception de conservation, contactez [privacy@recogniz-me.com](mailto:privacy@recogniz-me.com) avant l’échéance. Si une entreprise vous a demandé de vérifier votre identité, adressez-vous en priorité à cette entreprise ; Recogniz-Me l’assiste dans le traitement de votre demande.

## À valider avant publication — notes internes

- Compléter l’identité de l’éditeur et valider les durées de clôture des comptes, de support, de facturation et de journaux techniques.
- Confirmer les durées réelles de rotation des sauvegardes, les éventuelles anciennes versions d’objets et les conditions de suppression chez les sous-traitants.
- Fixer la durée et la purge des fiches d’enrôlement, puis aligner la politique de confidentialité sur le traitement séparé des références faciales et des dossiers d’identité.
- Confirmer la procédure de restitution en fin de contrat, les contrôles de suivi des purges et le traitement des exceptions légales. Retirer ces notes avant publication.
