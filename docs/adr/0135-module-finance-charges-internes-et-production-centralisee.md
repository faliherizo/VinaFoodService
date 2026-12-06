# ADR 0135 — Module `finance` : charges internes en ajout seul, production centralisée au coût de revient

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-23](../stories/VF-23.md) · **Exigence :** EF-54
- **S'appuie sur :** [ADR 0002](0002-ddd-clean-architecture-paquets.md) (paquets), [ADR 0004](0004-multi-locataire-base-partagee-rls.md) (RLS),
  [ADR 0009](0009-spring-data-jpa-pour-les-nouveaux-adaptateurs.md) (JPA), [ADR 0103](0103-quantites-unites-et-conversions.md) (quantités),
  [ADR 0116](0116-cout-de-revient-calcule-a-la-lecture-prix-du-fournisseur-du-site.md) (coût de revient, coût partiel),
  [ADR 0134](0134-transfert-intersite-en-deux-temps-verrous-et-separation-des-taches.md) (transfert)

## Contexte

L'architecture cible prévoit un module `finance` (information financière, charges, budgets). VF-23 en est la première story : il
faut le créer, décider de la valeur d'une production centralisée — des mets, que l'inventaire ne suit pas — et de la nature d'une
charge interne. L'imputation budgétaire (VF-22) n'est pas encore bâtie.

## Options

Lieu : (a) dans `inventaire` ; (b) **un module `finance`** qui lit l'inventaire, le coût et l'organisation par leurs ports publiés.

Production centralisée : (i) prix de cession saisi ; (ii) **coût de revient par portion à l'émetteur, au jour de l'expédition**
(`cout.CoutsPublies`) ; (iii) coût moyen des denrées consommées par la production.

Charge interne : (α) modifiable ; (β) **en ajout seul** (SELECT et INSERT pour le rôle applicatif), une par transfert reçu.

## Décision

**(b), (ii), (β).**
- Paquets imposés (ADR 0002) ; tables `finance.transfert`, `finance.ligne_transfert`, `finance.charge_interne`,
  `finance.compteur_transfert`, `finance.parametres`, toutes avec clé `(locataire_id, id)` et RLS forcée.
- `finance` n'importe d'`inventaire` que `application.port.TransfertsInventaire` et ses vues ; de `cout`, `CoutsPublies` ; de
  `organisation` et `referentiel`, leurs ports de lecture.
- Un mets se transfère en portions ; un coût de revient partiel ou absent refuse l'envoi (`finance.transfert.cout-indisponible`) :
  une charge interne n'est jamais sous-évaluée en silence. Aucun mouvement d'inventaire pour un mets.
- Numéro `T-AAAA-NNNN` par tenant et par année, tiré d'un compteur sous verrou de ligne.
- **Point ouvert — imputation budgétaire :** quand VF-22 bâtira les budgets, la charge interne sera publiée comme événement de
  domaine (`ChargeInterneInscrite`) et imputée par un abonné, hors de la transaction de réception, pour ne pas ajouter un verrou
  à l'ordre décrit par l'ADR 0134. Rien n'est publié aujourd'hui.

## Conséquences

- La charge interne est une pièce figée : une correction sera une écriture compensatoire, jamais une mise à jour.
- Le coût d'une production centralisée suit les prix du jour de l'expédition ; deux envois du même mets à deux jours différents
  peuvent différer, ce qui est voulu (ADR 0116).
- Les types de charge interne sont une donnée du tenant (catalogue désigné `finance.types-charge-interne`).
