# ADR 0128 — Rapports de coûts calculés à la lecture, attribution séquentielle des variations, périodicités du domaine

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-24](../stories/VF-24.md) · **Exigences :** EF-13, EF-14, EF-15, EF-16
- **Corrigé par :** [ADR 0198](0198-version-de-recette-en-vigueur-au-jour-civil-de-la-plateforme.md) (instant de la version en
  vigueur : minuit du lendemain dans le fuseau de la plateforme, plus en UTC)
- **S'appuie sur :** [ADR 0003](0003-cqrs-sans-event-sourcing.md) (CQRS), [ADR 0005](0005-configuration-dynamique-par-catalogues.md)
  (référentiels du tenant), ADR 0028 et 0054 du socle (PDF/A balisé), [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md)
  (portée d'organisation), [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés),
  [ADR 0116](0116-cout-de-revient-calcule-a-la-lecture-prix-du-fournisseur-du-site.md) (coût de revient, coût partiel),
  [ADR 0125](0125-production-et-registres-en-ajout-seul-evenements-pour-l-inventaire.md) (production et pertes)

## Contexte

Le client veut des rapports de coûts par période (EF-13), consolidés à plusieurs niveaux, comparés entre sites et entre périodes
(EF-14), suivis dans le temps avec l'explication des variations (EF-15) et exportés (EF-16). Les faits existent déjà : portions
servies et pertes valorisées (`production`, VF-13), coût de revient d'une recette au site et au jour (`cout`, VF-06). Il faut
décider où vivent les rapports, comment une variation se décompose, ce qu'est une période et qui voit quoi.

## Options

Stockage : (a) agrégats matérialisés mis à jour par événements ; (b) **calcul à la lecture** dans un module `pilotage` sans table,
borné (≤ 200 sites, ≤ 20 000 agrégats par période, coûts lus par lots de 500, ≤ 5 000 lignes exportées).

Attribution d'un écart de coût entre A et B : (i) aucune ; (ii) indices de prix globaux ; (iii) **décomposition séquentielle**
quantités → version de recette → prix.

Périodicité : (α) catalogue du tenant (comme le MCD le suggère) ; (β) **énumération du domaine** (quotidienne, hebdomadaire ISO,
mensuelle, trimestrielle, annuelle) dont le tenant choisit la valeur à chaque rapport.

Coût d'une période : (1) moyenne des coûts quotidiens ; (2) **coût au jour de référence de la période** — son dernier jour,
ramené à aujourd'hui pour la période en cours (premier jour pour une période future).

Export : (A) traitement différé avec notification ; (B) **synchrone** pour un rapport borné, CSV et PDF/A du socle.

## Décision

**(b), (iii), (β), (2), (B).**
- Le coût unitaire d'une recette se lit pour un couple (jour de la version, jour des prix) par un port publié
  `cout.CoutsHistoriques` ; la version en vigueur à un jour est celle activée avant minuit UTC du lendemain et non remplacée à
  cet instant (port publié `recette.CompositionsEnVigueur`).
- Pour chaque recette servie, avec q la quantité, v la version et p le jour des prix :
  - recettes = (qB − qA) × c(vA, pA) ;
  - ingrédients = qB × (c(vB, pA) − c(vA, pA)) ;
  - prix = qB × (c(vB, pB) − c(vB, pA)), part qui absorbe les arrondis — la somme des trois égale l'écart affiché.
  Un coût manquant reprend le coût voisin (vB,pA → vA,pA ; vB,pB → vB,pA) : la part correspondante vaut 0 au lieu d'être
  inventée, et la ligne est marquée partielle. Les pertes, déjà valorisées à l'écriture (ADR 0125), se comparent sans attribution.
- Toute ligne publie ses facteurs (ADR 0104) : méthode `SEQUENTIELLE`, jours de référence A et B, mets servis sans coût, pertes
  sans valeur.
- Un site n'entre dans un rapport que si l'utilisateur y détient `pilotage.lire` **et** `cout.lire` ; l'axe « organisation » exige
  ces deux lectures sur tout le tenant. Un site demandé hors de la portée rend 404.
- Axes de consolidation : recette, menu (type de repas désigné pour la production), site, prestataire (celui qui dessert le site
  au jour de référence), organisation.

## Conséquences

- **Positives** : aucun état à resynchroniser ni à migrer ; un prix ou une recette corrigés se reflètent au prochain rapport ;
  l'écart s'explique par trois causes qu'un gestionnaire peut vérifier.
- **Négatives** : le coût d'un mois vaut celui de son dernier jour, approximation consignée ; l'ordre des facteurs de la
  décomposition séquentielle influe sur la répartition (convention écrite, non universelle) ; un rapport sur un tenant
  volumineux est plafonné (422 `pilotage.rapport.trop-vaste`) plutôt que différé ; le prestataire est celui du jour de
  référence, pas de chaque jour ; les périodicités « bimensuelle » et « par quart » (EF-53) ne sont pas offertes.
- **Suivi** : coût par convive (présences de `prevision`), achats (VF-09) et inventaire (VF-11) comme nouveaux types de rapport ;
  traitement différé si le volume réel dépasse les bornes ; mesure de performance (plan JMeter `vf24`).

## Options écartées

- **(a)** : il faudrait recalculer l'historique à chaque prix corrigé et tenir un second modèle cohérent avec `cout`.
- **(i)** : EF-15 demande d'expliquer les variations.
- **(ii)** : le bottin n'a pas d'indice de prix et le client raisonne par denrée et par recette.
- **(α)** : une périodicité gouverne l'arithmétique des dates (début de semaine ISO, trimestre civil) ; laissée au tenant, elle
  exigerait un moteur de règles pour un gain nul. Écart au dossier d'analyse (`periodicite` donnée du tenant) justifié ici.
- **(1)** : multiplierait par 30 à 365 les lectures de coût pour une précision que les prix, changés au plus quelques fois par
  mois, n'apportent pas.
- **(A)** : la boîte d'envoi et le stockage des fichiers n'existent pas encore ; un rapport borné se produit en quelques secondes.
