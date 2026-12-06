# Plan SOC 2 — Type 1, puis Type 2

Exigence : ENF-30 (assurance indépendante et régulière ; audits annuels ; plan d'action sous 30 jours). Contrôles :
[cadre de contrôles](cadre-de-controles.md). Responsable : le responsable de la sécurité de l'information (RSI).

## 1. Pourquoi deux étapes

VinaFoodService est un produit neuf : aucun contrôle n'a encore fonctionné en production assez longtemps pour qu'un auditeur en
atteste l'**efficacité dans la durée**. La démarche suit donc l'ordre que la norme permet :

| Étape | Ce que l'auditeur atteste | Quand |
|---|---|---|
| **SOC 2 Type 1** | La **conception** des contrôles et leur mise en place **à une date donnée** | Dès que les contrôles « À mettre en place » le sont (§ 4) |
| **SOC 2 Type 2** | L'**efficacité** des contrôles **sur une période d'observation** (6 mois la première fois, puis 12 mois) | Au terme de la première période, puis chaque année |

D'ici là, l'assurance repose sur les **rapports SOC 2 Type 2 de l'hébergeur** (AWS) pour l'infrastructure physique et les services
gérés, et sur les preuves produites par le dépôt (§ 5).

## 2. Périmètre

- **Système audité** : le service VinaFoodService en production — application (API, client web, tablette), base de données,
  stockage, sauvegardes, relève, supervision, chaîne de construction et de déploiement, et les processus de l'éditeur qui les
  soutiennent (accès, changements, incidents, soutien, ressources humaines).
- **Organisations sous-traitantes, méthode « exclusive » (carve-out)** : Amazon Web Services (hébergement). Ses contrôles sont
  couverts par son propre rapport SOC 2 ; les contrôles complémentaires attendus de l'éditeur (CSOC) sont repris dans le cadre.
- **Contrôles complémentaires attendus du client (CUEC)** : gestion de son fournisseur d'identité et de ses comptes, attribution
  des rôles de son tenant et revue de leurs accès, gestion de ses appareils, autorisation des lieux des données, approbation du
  plan de relève (voir [politique § 3](politique-de-securite.md#responsabilités-partagées-avec-le-client)).
- **Hors périmètre** : les systèmes du client et des fournisseurs de denrées raccordés par les connecteurs.

## 3. Critères de services de confiance retenus

| Catégorie | Retenue | Motif |
|---|---|---|
| Sécurité (critères communs CC1 à CC9) | **Oui** | Obligatoire |
| Disponibilité (A1) | **Oui** | Service de production quotidien des cuisines ; engagements de disponibilité, de RPO et de RTO |
| Confidentialité (C1) | **Oui** | Prix, contrats et budgets des clients ; isolation entre tenants et entre organisations |
| Intégrité du traitement (PI1) | **Oui** | Coûts, inventaires, commandes et pièces financières : historiques en ajout seul, contrôles de cohérence |
| Vie privée (P) | Non, la première année | Peu de renseignements personnels (identité des utilisateurs, demandeur d'un traiteur) ; couverts par la confidentialité et par la conformité à la Loi 25. Réévalué au premier renouvellement |

## 4. Calendrier

Les dates sont relatives au **jalon J**, la décision de la direction de lancer la démarche (au plus tard à la signature du premier
contrat de production).

| Période | Activité | Livrable |
|---|---|---|
| J à J + 1 mois | Choix d'un cabinet d'audit indépendant (CPA autorisé à émettre des rapports SOC) ; choix d'un outil de collecte des preuves | Lettre de mission |
| J à J + 2 mois | **Évaluation de préparation** (*readiness*) contre le cadre de contrôles ; analyse d'écarts | Rapport d'écarts |
| J + 1 à J + 4 mois | Mise en place des contrôles « À mettre en place » et « Partiel » du cadre (organisation AWS et CloudTrail, revue des accès, protection des branches, registre des changements de production, signature des images, balayage hebdomadaire, détection centralisée, essais de restauration, dossiers du personnel, désignation écrite des rôles) | Cadre à jour, tous les contrôles « En place » |
| J + 4 à J + 5 mois | **Audit SOC 2 Type 1** (date de référence) | Rapport Type 1 remis au client dès sa réception |
| J + 5 mois | Début de la **première période d'observation** (6 mois) | — |
| J + 11 à J + 12 mois | **Audit SOC 2 Type 2** (première période) | Rapport Type 2 remis au client |
| Puis chaque année | Période d'observation de 12 mois ; audit Type 2 annuel | Rapport annuel |
| 30 jours après chaque rapport | **Plan d'action** des exceptions relevées, avec délais, soumis au client | Plan d'action |

## 5. Preuves déjà produites par le dépôt

Ces artefacts existent aujourd'hui et alimenteront l'audit ; leur production **dans la durée** (historique de la CI, journaux
d'exploitation) est ce que la période d'observation démontrera.

| Domaine | Preuve | Où |
|---|---|---|
| Isolation des tenants | RLS forcée sur chaque table, tenant en tête de chaque clé primaire, rôle applicatif sans contournement | `InspectionCatalogueTest` ; [dictionnaire de données](../dictionnaire-donnees/README.md) |
| Contrôle d'accès | Refus par défaut de toute route non déclarée ; jetons invalides refusés ; permissions par route | `SecuriteTest` ; `ReglesAcces<Module>` ; scénarios BDD |
| Journalisation | Journal de configuration chaîné par empreintes, vérification et export de preuve ; journal des saisies en ajout seul ; journal de consultation non modifiable | ADR 0013, 0156 ; `JournalConfigurationArchitectureTest` |
| Gestion des changements | Historique des fusions ; portes bloquantes (essais, couverture, mutation, ArchUnit, ESLint) ; décisions tracées (ADR) | `ci.yml` ; [ADR](../adr/README.md) |
| Sécurité du développement | Secrets, analyse statique, dépendances, IaC, images, nomenclature CycloneDX ; intrusion hebdomadaire | `devsecops.yml`, `intrusion.yml`, `pentest/` |
| Infrastructure | Configuration par le code, invariants de sécurité et de disponibilité éprouvés | `infra/terraform/tests/` |
| Continuité | Sauvegardes, relève inter-régions, plan et exercice | `sauvegardes.tf`, `releve.tf` ; [plan de relève](../exploitation/plan-de-releve.md) |
| Supervision et incidents | Alarmes SLO, sévérités S1-S4, billetterie | [catalogue des alertes](../exploitation/catalogue-alertes.md), [sévérités](../exploitation/procedure-severites.md) |
| Données | Lieux, chiffrement, conservation, portabilité, destruction attestée | [lieux des données](../exploitation/lieux-des-donnees.md) ; ADR 0015 à 0017 |
| Performance | Engagements par opération (SLO) ; mesures du tir de charge à venir | [SLI, SLO, SLA](../performance/sli-slo-sla.md) ; story VF-34 |

## 6. Rôles

| Rôle | Dans la démarche |
|---|---|
| Direction | Lance la démarche (jalon J), signe la lettre de déclaration de la direction (*management assertion*) |
| Responsable de la sécurité | Pilote, tient le cadre et les preuves, interlocuteur de l'auditeur, rédige les plans d'action |
| Responsable de l'exploitation | Preuves d'exploitation : accès, sauvegardes, restaurations, relève, supervision, incidents |
| Architecte | Preuves du cycle de développement et des changements |
| Cabinet d'audit | Indépendant de l'éditeur ; atteste |

## 7. Après SOC 2

Une certification ISO/IEC 27001 (et l'extension 27017 / 27018 pour l'infonuagique) peut suivre ; le cadre de contrôles est déjà
rattaché aux mesures de l'annexe A pour la faciliter.
