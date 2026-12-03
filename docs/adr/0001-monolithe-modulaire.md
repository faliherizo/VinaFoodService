# ADR 0001 — Monolithe modulaire Java / React

- **Statut :** Accepté · **Date :** 2026-11-09

## Contexte
La plateforme VinaFoodService sert ~20 utilisateurs par tenant au démarrage (DV-p.8), avec une forte exigence d'isolation, de traçabilité et
de maintenabilité sur 10 ans (DV-p.13). L'équipe est petite ; les standards Vina (Java/Spring, React/TypeScript) sont outillés.

## Options
1. **Monolithe modulaire** : un déployable, modules par contexte métier, frontières vérifiées par ArchUnit.
2. Microservices par domaine : isolation de déploiement, mais coût d'exploitation, de cohérence transactionnelle et de tests élevé
   pour la volumétrie visée.
3. Progiciel paramétré d'un tiers : écarté (aucun sous-contrat autorisé, RG-1.06.24 ; maîtrise du code requise pour la pérennité).

## Décision
Option 1. Serveur **Java 25 / Spring Boot 4.1 / Maven**, paquet racine `ca.vinaitsolution.vinafoodservice`. Client **React 19 / TypeScript
strict / Vite**. E2E **Playwright** et performance **JMeter** dans des projets séparés.
Modules du socle : `commun`, `locataire`, `identite`, `organisation`, `referentiel`, `configuration`, `audit`, `retention`,
`portabilite`, `notification`, `incident`, `integration`, `patient`, `parcours`, `laboratoire`. Modules d'antibiogouvernance prévus
([architecture de la solution §3](../SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/01_architecture_solution.md#3-modules-contextes-métier)) :
`pharmacie`, `microbiologie`, `consommation`, `decision`, `suivi`, `intervention`, `rapport`.

## Conséquences
- (+) Transactions locales, tests d'intégration simples, une seule version à déployer pour tous les tenants (cohérent avec CT-10.09).
- (+) Un module peut être extrait plus tard : il ne communique déjà que par ports publiés et événements.
- (−) Montée en charge verticale d'abord ; l'intégration (connecteurs HL7) pourra être déployée comme instance distincte du même artefact.
