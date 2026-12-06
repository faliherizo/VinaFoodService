# ADR 0159 — Budgets par site et par prestataire : révisions en ajout seul, approbation par une autre personne, seuils du tenant

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-22](../stories/VF-22.md) · **Exigences :** EF-51, EF-52, EF-53
- **S'appuie sur :** [ADR 0003](0003-cqrs-sans-event-sourcing.md) (CQRS), [ADR 0005](0005-configuration-dynamique-par-catalogues.md)
  (aucune référence figée), [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (version lue),
  [ADR 0050](0050-lecture-composee-bornee.md) (lecture composée bornée),
  [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation),
  [ADR 0103](0103-quantites-unites-et-conversions.md) (montants décimaux),
  [ADR 0135](0135-module-finance-charges-internes-et-production-centralisee.md) (module `finance`)

## Contexte

EF-51 demande de suivre les budgets par site et par prestataire, les engagements, les comptes à payer et les débours ; EF-52, de
donner au prestataire son budget et un prévisionnel hebdomadaire ; EF-53, de consolider l'information selon une fréquence
choisie. Il faut décider de la forme d'un budget (annuel, mensuel, par période), de la façon de le modifier sans perdre ce qui a
été convenu, de qui l'approuve, et de la manière de dire qu'un site dérape.

## Options

Forme : (a) un montant annuel ; (b) **douze montants mensuels**, toute autre période répartie au prorata des jours ; (c) un
montant par période de la fréquence choisie.

Modification : (1) mise à jour en place ; (2) **révisions en ajout seul, la dernière approuvée mesurant la consommation** ;
(3) un nouveau budget à chaque changement.

Approbation : (α) aucune ; (β) **par une autre personne que l'auteur de la révision** (permission `finance.budget.approuver`) ;
(γ) circuit d'approbation configurable à plusieurs niveaux.

Statut d'un site : (i) seuils fixés dans le code ; (ii) **seuils d'avertissement et critique du tenant, versionnés**, appliqués à
l'écart du réalisé au budget du jour.

## Décision

**(b), (2), (β), (ii).**

- **Budget** (`finance.budget`, `finance.revision_budget`) : un site, un exercice civil (2000 à 2100), le prestataire affecté au
  site (nom figé à la saisie ; 400 `finance.budget.prestataire-non-affecte` sinon), une devise. Unique par site et exercice
  (409 `finance.budget.deja-saisi`).
- **Révisions :** chaque saisie ajoute une révision numérotée — douze montants de 0 à 100 000 000 $, au cent, et son auteur —
  jamais modifiée ensuite. La révision courante est en `BROUILLON` jusqu'à son approbation (`APPROUVE`). Approuver une révision
  déjà approuvée rend 409 `finance.budget.transition-invalide` ; son auteur ne peut pas l'approuver (409
  `finance.budget.approbation-par-l-auteur`). Chaque changement succède à la version lue (`If-Match`, 428 sans, 409 périmée).
- **Mesure :** la consommation se mesure contre la **dernière révision approuvée** ; un site sans révision approuvée est
  `SANS_BUDGET`. Le budget du jour est la part des mois écoulés, au prorata des jours ; l'écart est
  `(réalisé − budget du jour) / budget du jour`, en pourcentage au dixième.
- **Seuils** (`finance.parametres_budget`) : avertissement et critique de 0 à 100 %, au centième, critique ≥ avertissement ;
  remplacés sur la version lue avec `finance.parametrer` et journalisés comme configuration (`finance.budgets.remplacer`). Par
  défaut 5 % et 10 %. Statuts : `CONFORME`, `AVERTISSEMENT`, `CRITIQUE`, `SANS_BUDGET`.
- **Fréquences (EF-53) :** stratégie `Frequence` qui découpe l'exercice en périodes bornées : hebdomadaire (semaines ISO),
  bimensuelle (1er-15, 16-fin), mensuelle, trimestrielle, annuelle. « Par quart » ne s'applique pas : les écritures sont datées
  au jour.
- **Portée (ADR 0101) :** le donneur d'ordre voit tout le tenant ; le prestataire, ses sites ; un budget hors portée ou d'un autre
  tenant rend 404. Le fournisseur n'a aucun accès.
- **Bornes (ADR 0050) :** la consommation lit, pour les sites de la portée, un budget et des cumuls agrégés par site et par jour
  en une requête ; les budgets et les écritures sont paginés.

## Options écartées

- **(a) annuel seul :** ne permet ni la saisonnalité d'un camp ni un budget du jour juste.
- **(c) par période :** changer de fréquence de consultation obligerait à ressaisir le budget.
- **(1) en place :** on perdrait ce qui a été approuvé ; la vérification d'un écart a besoin de l'historique.
- **(3) nouveau budget :** l'unicité par site et exercice deviendrait une règle de lecture, et la consommation hésiterait entre
  plusieurs budgets.
- **(α) sans approbation :** EF-51 suppose un budget convenu ; un prestataire ne fixe pas seul le budget qui le mesure.
- **(γ) circuit configurable :** aucun besoin exprimé au-delà d'un double regard ; ajoutable plus tard sans casser (β).
- **(i) seuils figés :** contraire à ADR 0005.

## Conséquences

- La révision en cours de saisie ne change rien à la mesure tant qu'elle n'est pas approuvée ; l'interface montre les deux.
- Le changement de prestataire en cours d'exercice n'est pas traité : le budget garde le prestataire de sa saisie.
- Aucune conversion de devise : un budget et ses écritures partagent la devise du site.
- Les seuils serviront aussi de source aux alertes de pilotage (VF-14), par le port publié du module `finance`.
