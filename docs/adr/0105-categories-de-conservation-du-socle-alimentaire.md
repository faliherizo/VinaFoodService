# ADR 0105 — Catégories de conservation du socle alimentaire

- **Statut :** Accepté · **Date :** 2026-12-03 · **Story :** VF-00a · **Exigences :** ENF-05 (minimisation, rétention par catégorie), ENF-18
  (épuration documentée), ENF-29 (preuves d'incident) · **Complète :** ADR 0015, ADR 0031 (repris de VinaMedic)

## Contexte
Le module `retention` du socle VinaMedic déclarait sept catégories de conservation. Quatre visaient des tables des modules de
santé retirés (ADR 0100) : `SEJOURS_CLOS`, `INTERVENTIONS` (famille `CLINIQUE`), `TRACES_MESSAGES` et `QUARANTAINE_MESSAGES`
(intégration HL7). Les fonctions PL/pgSQL `retention.archiver`, `purger` et `disposer` les citaient toujours. La purge planifiée
de chaque tenant aurait échoué à l'exécution (relation absente), et l'écran de la rétention aurait proposé des durées pour des
données qui n'existent pas.

Le mécanisme lui-même reste nécessaire : une famille **protégée** est toujours archivée, jamais détruite directement, et sa
disposition exige l'approbation d'une autre personne (ADR 0031).

## Options
1. Garder les catégories et créer des tables vides pour les satisfaire.
2. **Ne déclarer que les catégories adossées à une table du socle**, et laisser chaque module alimentaire ajouter les siennes
   avec sa story.
3. Rendre les catégories configurables par le tenant (données plutôt que code).

## Décision
**Option 2.**
- Catégories du socle :
  - `EVENEMENTS_SECURITE` (famille protégée `SECURITE`, 1 à 10 ans) : archivés une fois clos, l'échéance court depuis la clôture ;
  - `NOTIFICATIONS` (`ADMINISTRATIVE`) ;
  - `CONSULTATIONS_SENSIBLES` et `JOURNAL_ACCES` (`AUDIT`, inchangées).
- Familles : `SECURITE` (protégée), `ADMINISTRATIVE`, `AUDIT`. Les familles `CLINIQUE` et `SURVEILLANCE` disparaissent.
- Le changeset `retention:010-socle-alimentaire` reprend les trois fonctions en entier et remplace la contrainte
  `document_famille_ck` (aucun document archivé n'existe : le produit n'a jamais été déployé).
- **Les modules à venir** ajoutent leurs catégories par un changeset qui reprend les fonctions en entier, comme le faisaient
  les stories de VinaMedic. Familles prévues :
  - une famille protégée de **traçabilité des denrées** (lots, registre de congélation, réceptions : VF-10 à VF-12) ;
  - une famille protégée **financière** (pièces comptables : VF-21 à VF-23).

L'option 3 est écartée : la liste blanche des fonctions est une défense contre l'injection et contre la destruction d'une table
non prévue. Une catégorie reste donc une stratégie du code ; seule sa **durée** est une donnée du tenant (ADR 0005).

## Conséquences
- (+) La purge et l'archivage ne citent plus aucune table absente ; l'écran ne propose que des catégories réelles.
- (+) Le parcours protégé (archivage, puis disposition approuvée) reste éprouvé de bout en bout sur une vraie catégorie.
- (−) Les messages d'intégration (quarantaine des listes de prix, VF-03 et VF-28) devront réintroduire leurs catégories.
- (−) Le client de la rétention et ses textes i18n doivent suivre la nouvelle liste (fait dans VF-00a).
