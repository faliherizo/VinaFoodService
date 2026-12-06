# ADR 0121 — Coût prévisionnel par convive, calculé à la lecture, parts égales entre les choix d'un repas

- **Statut :** Accepté · **Date :** 2026-12-05 · **Story :** [VF-08](../stories/VF-08.md) · **Exigences :** EF-11, EF-22
- **S'appuie sur :** [ADR 0116](0116-cout-de-revient-calcule-a-la-lecture-prix-du-fournisseur-du-site.md) (coût calculé à la
  lecture, coût partiel), [ADR 0104](0104-recommandations-explicables-par-strategies.md) (règle publiée)

## Contexte

EF-11 demande le coût prévisionnel des menus et des cycles avant leur mise en production. Un repas offre plusieurs choix ; le
convive en prend un ou plusieurs, et la popularité de chacun (EF-23) n'est pas encore connue (VF-17). Les effectifs prévus
existent (cédules, VF-07), pas les quantités à produire (VF-18).

## Options

Montant : (a) coût total de production (portions × coût) ; (b) **coût par convive**.

Pondération des choix : (i) somme des choix ; (ii) **parts égales** (moyenne des coûts par portion) ; (iii) popularité.

Calcul : (α) enregistré ; (β) **à la lecture**, au site du cycle et à une date des prix, par le port publié `cout.CoutsPublies`.

## Décision

**(b), (ii) derrière une stratégie, (β).**
- Coût d'un mets = coût par portion de sa version active au site et à la date (VF-06).
- Coût par convive d'un repas = politique `PolitiqueCoutConvive` ; la seule offerte, `parts-egales`, prend la moyenne des coûts
  par portion des choix (chaque choix aussi probable) ; son code est publié dans la réponse.
- Coût d'un jour = somme de ses repas ; coût du cycle = somme de ses jours ; coût moyen par jour = cycle ÷ durée. Les sommes
  restent exactes ; chaque montant rendu est arrondi au cent une seule fois.
- Un mets partiel ou sans coût (plus de version active) n'est jamais compté à 0 $ : il rend partiels son repas, son jour et le
  cycle (« au moins »), et il est listé.
- `cout.CoutsPublies` chiffre au plus 500 mets par appel (au-delà : 422 `cout.demande.trop-de-recettes`) ; `cout` ne dépend
  jamais de `menu`.
- Les mets du cycle sont lus dans le bottin **par leurs identifiants** (`recette.CompositionsRecettes.desRecettes`, requête
  `in` par lots de 500), jamais en parcourant tout le bottin : le coût d'une lecture suit la taille du cycle, pas celle du
  bottin, et aucun plafond de bottin n'existe plus.

## Conséquences

- **Positives** : comparable d'un cycle à l'autre et d'un site à l'autre sans dépendre des effectifs ; suit les prix du jour ;
  explicable.
- **Négatives** : les parts égales surestiment un plat cher peu choisi ; le coût total de production attend les quantités
  (VF-18) ; le budget et l'écart au budget attendent le module `finance`.
- **Suivi** : VF-17 ajoutera une politique pondérée par la popularité, sélectionnable, sans toucher les gestionnaires.

## Options écartées

- **(a)** : exige les quantités à produire (VF-18), absentes ; un coût total dépend de l'effectif, pas du menu.
- **(i)** : un repas de trois plats principaux serait compté trois fois par convive.
- **(iii)** : la popularité n'existe pas encore.
- **(α)** : périmé à chaque nouveau prix (même raison que l'ADR 0116).
