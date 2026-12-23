# Cadre de contrôles de sécurité — VinaFoodService

Exigences : ENF-23 (cadre de contrôles), ENF-30 (assurance indépendante : base du plan SOC 2). Politique :
[politique-de-securite.md](politique-de-securite.md). Risques couverts : [registre-des-risques.md](registre-des-risques.md).

Chaque contrôle porte :
- son **référentiel** : critères communs SOC 2 de l'AICPA (*Trust Services Criteria* 2017, révisés en 2022 : `CC`, `A`, `C`,
  `PI`) et mesure de l'annexe A d'ISO/IEC 27001:2022 (`A.x.y`) ;
- sa **preuve** : un artefact qui existe déjà dans ce dépôt (essai exécutable, configuration, document) ou qui sera produit en
  exploitation ;
- son **état** : **En place** (mis en œuvre et prouvé par un artefact du dépôt), **Partiel** (mis en œuvre en partie, ou sans
  preuve de fonctionnement dans la durée), **À mettre en place** (procédure de l'éditeur à instaurer avant l'audit).

Un contrôle « En place » dans le code n'est pas encore un contrôle **efficace dans la durée** au sens de SOC 2 Type 2 : cette
preuve vient de l'exploitation (journaux, revues, billets), que la période d'observation du [plan SOC 2](plan-soc2.md) produira.

## 1. Gouvernance

| # | Contrôle | Preuve | SOC 2 | ISO 27001 | État |
|---|---|---|---|---|---|
| GOV-01 | Politique de sécurité approuvée, revue chaque année | [politique-de-securite.md](politique-de-securite.md), historique du dépôt | CC1.1, CC5.3 | A.5.1 | Partiel : approbation de la direction à consigner |
| GOV-02 | Rôles de sécurité désignés, dont le responsable de la sécurité | Politique § 3 ; lettre de désignation | CC1.3 | A.5.2 | À mettre en place : désignation écrite |
| GOV-03 | Gestion des risques (ISO/IEC 27005), registre revu chaque trimestre | [registre-des-risques.md](registre-des-risques.md) ; comptes rendus du comité | CC3.1-CC3.4 | A.5.7, 6.1 | Partiel : registre initial écrit, revues à tenir |
| GOV-04 | Engagements de confidentialité, vérification des antécédents, formation annuelle | Dossiers du personnel | CC1.4, CC2.2 | A.6.1-A.6.3, A.6.6 | À mettre en place |
| GOV-05 | Gestion des tiers : inventaire, licences, évaluation, clauses contractuelles | [composantes-tierces.md](../architecture/composantes-tierces.md) ; nomenclatures CycloneDX de la CI ; rapports SOC 2 de l'hébergeur | CC9.2 | A.5.19-A.5.22 | Partiel : évaluation annuelle des tiers à instaurer |
| GOV-06 | Décisions d'architecture tracées et revues | [ADR](../adr/README.md), revue par le sous-agent « gardien de l'architecture » et par un pair | CC3.4, CC8.1 | A.8.27 | En place |

## 2. Identités et accès

| # | Contrôle | Preuve | SOC 2 | ISO 27001 | État |
|---|---|---|---|---|---|
| IAM-01 | Refus par défaut : toute route non déclarée est refusée | `SecuriteTest.doitRefuserToutRouteNonDeclaree` ; `ReglesAcces<Module>` ; matrice des opérations par rôle | CC6.1 | A.8.3 | En place |
| IAM-02 | Permissions codées, rôles définis par le tenant, résolus à chaque requête ; portée d'organisation | [ADR 0007](../adr/0007-permissions-codees-roles-configurables.md), [ADR 0101](../adr/0101-portee-d-organisation-donneur-prestataire-fournisseur.md), [ADR 0107](../adr/0107-portee-d-organisation-restriction-des-permissions-effectives.md) ; essais BDD par population | CC6.1, CC6.3 | A.5.15, A.5.18 | En place |
| IAM-03 | Fédération OIDC par tenant ; jeton sans tenant, sans sujet ou falsifié refusé | [ADR 0036](../adr/0036-fournisseur-identite-par-tenant.md) ; `SecuriteTest` | CC6.1 | A.5.16, A.8.5 | En place |
| IAM-04 | Cycle de vie des comptes par SCIM 2.0 ; jeton dédié par tenant conservé en empreinte | [ADR 0111](../adr/0111-provisionnement-scim-par-tenant-groupes-et-second-facteur-de-l-administration.md) ; `ScimControllerTest`, `FiltreJetonScimTest` | CC6.2 | A.5.16 | En place |
| IAM-05 | Second facteur exigé pour l'administration du tenant | ADR 0111 ; protection de l'administration | CC6.1 | A.8.5 | En place |
| IAM-06 | Séparation des tâches : validation par une autre personne (cycle de menus, disposition, destruction d'un tenant, transferts, demandes de crédit) | ADR 0120, 0031, 0017, 0134, 0148 ; essais des gestionnaires | CC5.1 | A.5.3 | En place |
| IAM-07 | Accès du personnel de l'éditeur à AWS : comptes nominatifs, second facteur, rôles temporaires, aucun accès aux données d'un tenant par défaut | Configuration IAM de l'organisation AWS ; journal CloudTrail | CC6.1, CC6.2 | A.5.15, A.8.2 | À mettre en place : organisation AWS et CloudTrail hors du dépôt |
| IAM-08 | Revue trimestrielle des accès (personnel de l'éditeur ; listes remises aux administrateurs des tenants) | Comptes rendus signés | CC6.2, CC6.3 | A.5.18 | À mettre en place |

## 3. Infrastructure et isolation

| # | Contrôle | Preuve | SOC 2 | ISO 27001 | État |
|---|---|---|---|---|---|
| INF-01 | Isolation des tenants : RLS **forcée** sur chaque table, tenant en tête de chaque clé primaire, rôle applicatif sans contournement | [ADR 0004](../adr/0004-multi-locataire-base-partagee-rls.md) ; `InspectionCatalogueTest` ; [dictionnaire de données](../dictionnaire-donnees/README.md) (0 table sans RLS forcée) | CC6.1 | A.8.3 | En place |
| INF-02 | Tenant inscrit et actif vérifié à chaque requête ; autre tenant → introuvable | [ADR 0011](../adr/0011-portee-plateforme-et-registre-des-tenants.md) ; essais `doitIsoler…` | CC6.1 | A.8.3 | En place |
| INF-03 | Réseau à trois étages, aucune adresse publique pour l'API et la base ; groupes de sécurité en refus par défaut ; WAF et limites de débit | `reseau.tf`, `securite.tf`, `repartiteurs.tf` ; `terraform test` (invariants) | CC6.6 | A.8.20-A.8.22 | En place (code) |
| INF-04 | Configuration de l'infrastructure par le code seulement, vérifiée en CI (format, validation, invariants, Trivy IaC) | `infra/terraform/tests/` ; job `infra` ; gabarit `_gabarit-iac.yml` | CC7.1, CC8.1 | A.8.9 | En place |
| INF-05 | Journaux de l'application, du réseau et des accès, chiffrés et conservés 365 jours | `calcul.tf`, `reseau.tf`, `stockage.tf` (cycle de vie du seau des journaux d'accès, VF-82) ; invariants `journaux_d_acces_conserves_365_jours…` ; [lieux des données](../exploitation/lieux-des-donnees.md) | CC7.2 | A.8.15 | En place (code) |
| INF-06 | Journal de configuration chaîné par empreintes SHA-256, vérifiable et exportable | [ADR 0013](../adr/0013-journal-de-configuration-par-interception.md) ; `JournalConfigurationArchitectureTest`, `EmpreinteEtFormatsJournalTest` | CC7.2, PI1.5 | A.8.15 | En place |
| INF-07 | Journal des saisies opérationnelles en ajout seul ; journal de consultation non modifiable par le rôle applicatif | [ADR 0156](../adr/0156-journal-des-saisies-par-interception-en-ajout-seul.md) ; `InspectionCatalogueTest.doitInterdireLaModificationDuJournalDeConsultationAuRoleApplicatif` | CC7.2 | A.8.15 | En place |
| INF-08 | Supervision et alertes d'exploitation (disponibilité, latence, erreurs, saturation, retard de réplique) | [catalogue des alertes](../exploitation/catalogue-alertes.md) ; `surveillance.tf` | CC7.2, A1.1 | A.8.16 | En place (code) |
| INF-09 | Détection des événements de sécurité (échecs d'authentification, seuils) et journal d'incidents | Module `incident` | CC7.2, CC7.3 | A.8.16 | Partiel : détection d'intrusion de l'hébergeur (GuardDuty) et centralisation (SIEM) à activer |
| INF-10 | Tablette : file locale chiffrée (AES-GCM 256, clé non extractible), effacée à la déconnexion | [ADR 0153](../adr/0153-synchronisation-de-la-tablette-ports-d-ecriture-publies-journal-des-cles-stockage-chiffre.md) ; essais de contrat du stockage chiffré | CC6.7 | A.8.1 | En place |

## 4. Continuité

| # | Contrôle | Preuve | SOC 2 | ISO 27001 | État |
|---|---|---|---|---|---|
| CON-01 | Base Multi-AZ, restauration à un instant donné (35 jours) | `base.tf` ; invariant `base_chiffree_multi_zones_et_privee` | A1.2 | A.8.13, A.8.14 | En place (code) |
| CON-02 | Sauvegardes quotidiennes (35 j) et mensuelles (1 an), coffre verrouillé, copie dans la région de relève ; avis d'échec | `sauvegardes.tf` | A1.2 | A.8.13 | En place (code) |
| CON-03 | Relève inter-régions obligatoire en production ; racine de bascule autonome | [ADR 0110](../adr/0110-releve-inter-regions-en-veille-reduite-et-bascule-decidee.md) ; `releve/tests/` | A1.2, A1.3 | A.5.30 | En place (code) |
| CON-04 | Plan de relève exercé chaque année, compte rendu remis au client | [plan de relève](../exploitation/plan-de-releve.md), [exercice](../exploitation/exercice-de-releve.md) | A1.3 | A.5.30 | Partiel : premier exercice à tenir |
| CON-05 | Essai de restauration des sauvegardes au moins chaque trimestre | Comptes rendus | A1.3 | A.8.13 | À mettre en place |

## 5. Protection de l'information

| # | Contrôle | Preuve | SOC 2 | ISO 27001 | État |
|---|---|---|---|---|---|
| PRO-01 | Chiffrement au repos (KMS, rotation annuelle) de la base, des documents, des journaux, des sauvegardes et des secrets | `securite.tf`, `base.tf`, `stockage.tf`, `sauvegardes.tf` ; invariants Terraform | CC6.1, C1.1 | A.8.24 | En place (code) |
| PRO-02 | Chiffrement en transit : TLS 1.2 ou 1.3 au répartiteur, TLS imposé à la base, seaux refusant le non-TLS | `repartiteurs.tf` ; invariant `tls_moderne_seulement` ; balayage TLS (`tls.yml`) | CC6.7 | A.8.24 | En place (code) |
| PRO-03 | Lieu des données connu et borné au Canada ; changement de lieu soumis au client | [lieux des données](../exploitation/lieux-des-donnees.md) ; validations `region`, `region_releve` | C1.1 | A.5.34 | En place |
| PRO-04 | Cloisonnement production / hors production ; aucune donnée réelle hors production sans consentement écrit | Politique § 6 ; environnements distincts | CC6.1, C1.1 | A.8.31, A.8.33 | Partiel : comptes AWS distincts à confirmer |
| PRO-05 | Conservation par catégorie fixée par le tenant ; purge à liste blanche, archivage, disposition approuvée | [ADR 0015](../adr/0015-purge-par-fonction-de-base-a-liste-blanche.md), [ADR 0031](../adr/0031-archivage-dans-un-schema-dedie.md), [ADR 0105](../adr/0105-categories-de-conservation-du-socle-alimentaire.md) ; `PurgeAdaptateurTest` | C1.2 | A.8.10 | En place |
| PRO-06 | Portabilité (export complet) et destruction attestée d'un tenant | [ADR 0016](../adr/0016-export-de-portabilite-par-catalogue.md), [ADR 0017](../adr/0017-destruction-d-un-tenant-par-fonction-de-plateforme.md) ; `CommandesPortabiliteTest`, `CommandesDestructionTest` | C1.2 | A.8.10 | En place |
| PRO-07 | Minimisation : aucun renseignement de santé ; journaux sans renseignement personnel, jeton ni secret | Normes de développement ; `JournalisationTest` | C1.1 | A.5.34, A.8.11 | En place |

## 6. Changements et applications

| # | Contrôle | Preuve | SOC 2 | ISO 27001 | État |
|---|---|---|---|---|---|
| CHG-01 | Revue par un pair de tout changement ; branche par story, fusion après portes vertes | Historique du dépôt ; protection des branches | CC8.1 | A.8.32 | Partiel : protection de branche à activer et à journaliser |
| CHG-02 | Portes bloquantes : essais, couverture ≥ 96 % par classe, mutation, ArchUnit, ESLint (frontières) | `ci.yml` ; [architecture logicielle § 9](../architecture/02-architecture-logicielle.md) | CC8.1 | A.8.25, A.8.29 | En place |
| CHG-03 | Portes de sécurité : secrets (gitleaks), analyse statique (Semgrep, OWASP Top 10), dépendances, IaC, images et nomenclature | `devsecops.yml` et ses gabarits | CC7.1, CC8.1 | A.8.8, A.8.28 | En place |
| CHG-04 | Essais d'intrusion automatisés de chaque route, chaque semaine et à chaque version majeure | `pentest/` ; `intrusion.yml` | CC4.1, CC7.1 | A.8.29 | Partiel : essai d'intrusion par un tiers indépendant à commander |
| CHG-05 | Contrat d'API versionné et comparé au code | `ContratApiDocumentationTest` ; [OpenAPI](../api/openapi.json) | CC8.1 | A.8.26 | En place |
| CHG-06 | Intégrité des données : verrou optimiste, historiques en ajout seul, contraintes et déclencheurs en base, détection d'anomalies | [ADR 0040](../adr/0040-edition-concurrente-verrou-optimiste.md) ; [dictionnaire de données](../dictionnaire-donnees/README.md) ; anomalies (VF-31) | PI1.2-PI1.5 | A.8.3 | En place |
| CHG-07 | Changement en production : essai en recette, approbation, notes de version, retour arrière ; images signées et vérifiées au déploiement | [notes de version](../notes-de-version.md) ; [ADR 0200](../adr/0200-images-publiees-signees-sans-cle-et-verifiees-par-empreinte.md) : `_gabarit-publication.yml` (cosign sans clé, attestations), images par empreinte (Terraform), `scripts/verifier_images.py` | CC8.1 | A.8.32 | Partiel : registre des changements de production à instaurer |

## 7. Vulnérabilités et incidents

| # | Contrôle | Preuve | SOC 2 | ISO 27001 | État |
|---|---|---|---|---|---|
| VUL-01 | Analyse des vulnérabilités à chaque construction, bloquante pour élevé ou critique corrigeable | Gabarits `_gabarit-dependances.yml`, `_gabarit-images.yml` | CC7.1 | A.8.8 | En place |
| VUL-02 | Balayage hebdomadaire des images en service et vigie quotidienne des avis | `balayage.yml` (dépendances chaque jour, images reconstruites et publiées chaque lundi) ; `.github/dependabot.yml` (VF-82) | CC7.1 | A.5.7, A.8.8 | En place (code) |
| VUL-03 | Correctifs selon la sévérité (critique 7 j, élevée 30 j, moyenne 90 j) | Billets de correctif | CC7.1 | A.8.8 | À mettre en place |
| INC-01 | Gestion des incidents : sévérités S1-S4, escalade, communication au client, analyse rétrospective | [procédure des sévérités](../exploitation/procedure-severites.md), [billetterie](../exploitation/billetterie.md) | CC7.3-CC7.5 | A.5.24-A.5.27 | Partiel : outil de billetterie à retenir |
| INC-02 | Conservation des preuves (chaîne de possession) et isolement des données d'un tenant pour une enquête | Journaux chaînés ; export de preuve du journal de configuration ; RLS | CC7.4 | A.5.28 | Partiel : procédure d'enquête à écrire |

## 8. Assurance

| # | Contrôle | Preuve | SOC 2 | ISO 27001 | État |
|---|---|---|---|---|---|
| ASS-01 | Rapports d'assurance de l'hébergeur obtenus et revus chaque année | Rapports SOC 2 d'AWS (AWS Artifact) | CC9.2 | A.5.22 | À mettre en place |
| ASS-02 | Audit indépendant SOC 2 (Type 1, puis Type 2 annuel) ; plan d'action sous 30 jours | [plan SOC 2](plan-soc2.md) | CC4.1, CC4.2 | A.5.35 | À mettre en place |
| ASS-03 | Droit d'audit du client, encadré par contrat | Contrat | CC2.3 | A.5.35 | À mettre en place |

## Synthèse

| État | Contrôles |
|---|---|
| En place (dont « en place (code) » : mis en œuvre par Terraform ou la CI, à prouver en exploitation) | 31 |
| Partiel | 11 |
| À mettre en place | 9 |
| **Total** | **51** |
