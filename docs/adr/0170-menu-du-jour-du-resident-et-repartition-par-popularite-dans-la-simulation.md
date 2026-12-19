# ADR 0170 — Menu du jour du résident sous une permission propre ; répartition de la simulation par la popularité observée

- **Statut :** Accepté · **Date :** 2026-12-19 · **Story :** VF-42 · **Exigences :** EF-28, EF-23, EF-25, EF-64, EF-58, EF-03
- **Amende :** [ADR 0151](0151-simulation-de-scenarios-attribution-sequentielle-recalcul-a-la-lecture.md) (parts égales entre les
  choix d'un repas) ; s'appuie sur l'[ADR 0138](0138-quantites-recommandees-par-mets.md) (part du mets),
  l'[ADR 0126](0126-popularite-relative-parts-observees-et-composition-par-popularite.md) (popularité),
  l'[ADR 0113](0113-versions-de-recette-immuables-allergenes-calcules-mise-a-l-echelle.md) (allergènes calculés) et
  l'[ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée)

## Contexte

Deux suites restaient ouvertes :
1. **Menu du jour de l'espace résident** (VF-30, maquette 20) : la matrice des opérations donne au résident la lecture du menu du
   jour, et rien d'autre du module menu. Les permissions existantes ne conviennent pas : `menu.lire` ouvre les cycles, l'historique,
   les règles, les recommandations et les simulations ; `traiteur.demander` lie la lecture du menu à un service facultatif (la
   maquette prévoit un tenant sans traiteur dont l'espace résident ne montre que le menu).
2. **Répartition de la simulation** (VF-20) : l'ADR 0151 partage les présences d'un repas à parts égales entre ses choix, alors que
   la popularité observée (VF-17) et la part du mets des quantités recommandées (VF-18) existent.

## Options

**Accès au menu du jour**
1. Réutiliser `menu.lire`. Écarté : le résident verrait les cycles, leurs coûts et leur historique (ENF-11).
2. Servir le menu sous `traiteur.demander`, dans le module `traiteur`. Écarté : couple deux besoins distincts ; le module traiteur
   devrait lire les menus approuvés et le bottin.
3. **Permission propre `menu.consulter-jour`**, route dans le module `menu` (`GET /api/v1/menu/menu-du-jour`), filtrée par la
   portée d'organisation, ne publiant que le menu approuvé du jour, les noms et types des plats et leurs allergènes. Retenu.

**Allergènes du menu du jour**
1. Le menu lit les denrées au catalogue et recalcule. Écarté : duplique le calcul de l'ADR 0113 hors du bottin.
2. **Port publié `recette.AllergenesPublies`** : allergènes calculés de la version active (≤ 500 recettes) avec les libellés du
   catalogue désigné. Retenu.

**Répartition de la simulation**
1. Lire les quantités recommandées de VF-18 par repas. Écarté : elles multiplient la part par une consommation observée par
   convive et déduisent des surplus — la simulation compte des portions servies à raison d'une par convive (ADR 0151) et en
   changerait le sens ; chaque repas coûterait une lecture d'historique.
2. **Reprendre la seule part du mets de VF-18** (part prévue du type de plat, partagée entre les mets de ce type) sur la popularité
   publiée (`PopularitesMenu`, déjà lue par les recommandations), calculée dans le domaine du menu. Retenu.
3. Garder les parts égales. Écarté : EF-28 demande l'impact sur les quantités ; ignorer la popularité observée le fausse.

## Décision

- **Menu du jour** : `GET /api/v1/menu/menu-du-jour?siteId&jour` sous `menu.consulter-jour` ; sites ouverts de la portée (404
  sinon) ; jour par défaut aujourd'hui au fuseau du site, fenêtre de ± 7 jours (400) ; menu approuvé par `MenusPublies` ; mets
  actifs (`MetsMenu`), allergènes (`AllergenesPublies`), libellés des types (`ReferencesMenu`). Aucun coût, cycle ni personne.
- **Répartition** (`RepartitionObservee`, domaine du menu) : quand la popularité du repas (jour, type de repas, types de plat
  offerts) est estimée, part du mets = part prévue de son type ÷ mets de ce type, ramenée à un tout ; sinon parts égales (repli).
  Une part fixée par une variation remplace celle du mets ; les autres choix se partagent le reste au prorata de leur part de base.
  La popularité est lue une fois par configuration atteinte par la référence ou par un remplacement (≤ 500, sinon 422).
- **Facteurs** (ADR 0104) : `repartition` = `popularite-observee`, `repasParPopularite`, `repasPartsEgales`.
- **Contingents** : la simulation publie les contingents présents sur la période, que l'écran propose pour une variation des
  présences.

## Conséquences

- Un rôle « résident » reçoit `menu.consulter-jour` (et `traiteur.demander` si le tenant offre le traiteur) ; le gabarit des
  rôles d'un nouveau tenant reste à faire (VF-30).
- Les résultats d'une simulation changent là où la popularité est estimée ; les scénarios enregistrés, recalculés à la lecture
  (ADR 0151), suivent sans migration.
- Une lecture de plus par simulation (popularité, bornée) ; le plan `vf20` la mesure.
- Le port `AllergenesPublies` peut servir à d'autres lecteurs (affichage en cafétéria, tablette).
