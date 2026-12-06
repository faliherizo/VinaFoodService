# ADR 0144 — Réemploi des surplus : propositions datées qui n'écrivent jamais le cycle, registre lu par le menu

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-19](../stories/VF-19.md) · **Exigences :** EF-48
- **S'appuie sur :** [ADR 0143](0143-recommandations-de-menus-strategies-gloutonnes-bornees-decisions-tracees.md),
  [ADR 0125](0125-production-et-registres-en-ajout-seul-evenements-pour-l-inventaire.md) (registre des surplus),
  [ADR 0133](0133-registre-de-congelation-date-limite-calculee-durees-du-referentiel.md) (congélation)

## Contexte

Un surplus (VF-13) est un mets déjà produit, à servir avant sa date limite. Un cycle de menus, lui, se **répète** : remplacer
un plat du jour 3 du cycle vaut pour toutes ses rotations. Le registre des surplus est dans `production` ; les cycles, dans
`menu` ; `menu` lit déjà `production` (portions servies), l'inverse créerait un cycle entre modules.

## Options

Effet de l'acceptation : (a) modifier le cycle ; (b) créer une exception datée dans le cycle ; (c) **enregistrer la décision
seulement** — la proposition est **datée** (repas réel du site) et sert d'instruction au chef.

Affichage au registre : (i) `production` lit `menu` ; (ii) **le client lit `GET /api/v1/menu/reemplois`** à côté du registre ;
(iii) événement de `menu` vers `production`.

## Décision

**(c), (ii).**

- **Stratégie `reemploi-surplus`** : pour chaque surplus du site (port publié étroit `production.SurplusReemployables`,
  ≤ 100), la fenêtre va du lendemain du surplus à sa date limite, sur les repas ordinaires de l'horizon ; la première date
  qui sert le même mets, ou un mets du même type de plat, est proposée si les règles bloquantes l'admettent. Facteurs :
  `surplusPortions`, `utiliserAuPlusTard`, `memeMets`, `joursEvenementEcartes`, `reglesRespectees`.
- **Aucun réemploi** : le surplus est rendu « introuvable » avec `utiliserAuPlusTard` et la suite conseillée (« congeler
  avant … », ADR 0133), les repas examinés et les jours d'événement écartés.
- **Acceptation** : la décision est enregistrée (ADR 0143) sans toucher le cycle ; la version du cycle est inchangée.
- **Registre** : `GET /api/v1/menu/reemplois?siteId&jour` (`menu.lire`, portée du site) rend, pour chaque surplus, l'état
  `PROPOSE`, `ACCEPTE`, `REFUSE` (la dernière décision fait foi) ou `AUCUN` avec `congelerAvant`. Le cycle courant est le plus
  récent cycle approuvé commencé, sinon le plus récent commencé (20 examinés). Le client l'affiche dans la colonne
  « Réemploi » du registre, seulement si la personne détient `menu.lire`.

## Conséquences

- **Positives** : un cycle répété n'est jamais faussé par un surplus ponctuel ; aucun cycle de dépendance entre modules ;
  le registre garde sa seule responsabilité (ajout seul).
- **Négatives** : le réemploi accepté n'apparaît pas dans la grille du cycle ; le registre fait deux lectures ; le choix du
  cycle courant est une heuristique (un site avec deux cycles approuvés commencés prend le plus récent).
- **Suivi** : la fiche de production du jour (fiche 02) pourra lire les réemplois acceptés ; la congélation conseillée reste
  une action du chef (aucune écriture automatique).
