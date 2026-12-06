# ADR 0138 — Quantités recommandées par mets : présences × part × portions servies par convive, surplus signalés ou déduits, effets additifs publiés

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-18](../stories/VF-18.md) · **Exigences :** EF-25, EF-64
- **S'appuie sur :** [ADR 0104](0104-recommandations-explicables-par-strategies.md) (stratégies qui publient leurs facteurs),
  [ADR 0126](0126-popularite-relative-parts-observees-et-composition-par-popularite.md) (popularité relative),
  [ADR 0125](0125-production-et-registres-en-ajout-seul-evenements-pour-l-inventaire.md) (portions servies, surplus),
  [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (aucune référence figée),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (paramètres versionnés),
  [ADR 0103](0103-quantites-unites-et-conversions.md) (quantités et unités)

## Contexte

EF-25 demande, pour chaque mets d'un repas, la quantité à produire selon les présences prévues, la popularité du mets et
l'historique de ce qui a été réellement servi ; EF-64 exige que la recommandation s'explique. Trois sources existent déjà : la
prévision des présences par repas avec son intervalle (VF-16, module `prevision`), la part de chaque type de plat parmi les
choix d'un repas (VF-17, même module) et les portions servies par mets (VF-13, module `production`). Les surplus enregistrés
(VF-13) restent utilisables jusqu'à leur date limite, mais leur réemploi n'est pas encore suivi (VF-19).

Questions : quelle formule ; comment l'expliquer de façon vérifiable ; que faire des surplus ; d'où viennent les mets du repas
sans créer de dépendance circulaire entre `menu` et `prevision`.

## Options

Formule : (a) présences × part (une portion par convive) ; (b) **présences × part × portions servies par convive observées** ;
(c) régression sur l'historique de chaque mets.

Consommation par convive : (i) par mets ; (ii) **par repas** — toutes les portions servies du type de repas, sur les présences
réelles des mêmes jours.

Explication : (α) facteurs multiplicatifs seuls ; (β) **effets additifs en portions** : chaque étape est arrondie et son effet
est la différence avec l'étape précédente, la somme des effets est la quantité.

Surplus : (A) toujours déduits ; (B) jamais considérés ; (C) **signalés toujours, déduits si le tenant le demande** (défaut :
non).

Mets du repas : (1) `prevision` lit `menu` (cycle : `menu` lit déjà la popularité de `prevision`) ; (2) **port inversé**
`prevision.MetsOfferts`, défini par la prévision et réalisé par l'infrastructure du menu (`MenusPublies`).

## Décision

**(b) derrière un registre de stratégies, (ii), (β), (C), (2).**

- **Calcul** (`ContexteQuantite.quantite`) : P = présences prévues du repas ; part du mets = part de son type (popularité
  VF-17) partagée également entre les mets de ce type au repas, ou des parts égales entre les types quand la popularité n'est
  pas estimée (repli) ; T = portions servies par convive. Étapes arrondies à la portion (HALF_UP) : P → P × part →
  P × part × T → moins le surplus déduit, plancher 0.
- **Facteurs publiés** dans l'ordre du calcul : `FREQUENTATION` (P, effet P), `POPULARITE` (part en %, effet
  arrondi(P×part) − P), `CONSOMMATION` (T, effet de l'étape, nombre de services observés), `SURPLUS` (portions utilisables,
  effet −déduit). Chacun dit s'il est **retenu** ; un facteur non retenu a un effet nul.
- **Intervalle** : les bornes des présences et de la part (popularité) donnent [Pmin × partmin × T − déduit,
  Pmax × partmax × T − déduit], plancher 0, élargi pour contenir la quantité.
- **Stratégies** (registre `PolitiquesQuantites`, code choisi par le tenant) : `consommation-observee` (défaut ; T observé sur
  la fenêtre si au moins *minimum* services, sinon T = 1 et `repli`) et `parts-prevues` (T = 1, la consommation est publiée
  sans être retenue).
- **Fenêtre de consommation** : *fenêtre* jours (7 à 365, défaut 56) jusqu'à la veille, ou jusqu'à hier pour un jour futur ;
  seuls les jours ayant des portions servies et des présences réelles (> 0) comptent.
- **Surplus** : port publié `production.SurplusParMetsPublies` (≤ 100 mets par lecture) — surplus enregistrés au plus tard le jour
  du repas, date limite au plus tôt ce jour, hors le même repas. Ils sont publiés comme facteur ; ils ne sont déduits
  (min(surplus, quantité brute)) que si le tenant l'a demandé, tant que leur réemploi n'est pas suivi (VF-19).
- **Mets** : ceux du menu approuvé du repas (port inversé `MetsOfferts`), puis les mets demandés (`recettes`, ≤ 30) — un mets
  planifié par le chef hors menu a ainsi sa quantité. Un mets inconnu du bottin (aucune version active) est rendu sans
  quantité ; un repas sans présences prévues n'a aucune quantité.
- **Paramètres du tenant** (`ParametresQuantites`, versionnés, journal de configuration
  `prevision.parametres-quantites.remplacer`) : stratégie, fenêtre, minimum (1 à 60, défaut 5), déduction des surplus.
- **API** : `GET /api/v1/prevision/quantites` (permission `prevision.lire`, portée du site), lue par l'écran des prévisions
  (fiche 11) et par « Ma journée » (fiche 02, colonne « Recommandé » et pré-remplissage de la planification, jamais imposé).

## Conséquences

- **Positives** : aucune donnée nouvelle à saisir ; chaque chiffre se vérifie à la main (somme des effets) ; une nouvelle
  stratégie (consommation par mets, pondération récente) s'ajoute au registre ; le menu ne dépend toujours pas de la
  prévision pour ses propres règles, la prévision ne dépend pas du menu (règle ArchUnit `aucunCycleEntreModules`).
- **Négatives** : T est le même pour tous les mets d'un repas (un dessert et un plat principal se partagent la consommation
  moyenne) ; l'arrondi par étape peut décaler d'une portion le produit exact ; les surplus non déduits par défaut peuvent faire
  produire trop tant que le tenant n'active pas la déduction.
- **Suivi** : l'ajustement du chef avec motif reste porté par la production (écart planifié / produit, EF-27) ; la mesure
  `vf18` reste à faire ; VF-19 (réemploi des surplus) permettra de déduire par défaut.

## Options écartées

- **(a)** : ignore l'historique des portions servies exigé par EF-25 ; reste offerte comme stratégie `parts-prevues`.
- **(c)** : inexplicable simplement (EF-64) et sans historique pour un mets nouveau.
- **(i)** : un mets rarement offert n'a pas assez d'observations ; la part (VF-17) porte déjà ce qui distingue les mets.
- **(α)** : un produit de facteurs ne dit pas « combien de portions » chaque facteur ajoute ou retire.
- **(A)** : déduirait des surplus peut-être déjà réemployés hors du logiciel ; **(B)** : contredit EF-45 (surplus à utiliser en
  priorité) et cache une information utile au chef.
- **(1)** : crée un cycle de modules (`menu` → `prevision` → `menu`).
