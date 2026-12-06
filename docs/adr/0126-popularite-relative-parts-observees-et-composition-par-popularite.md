# ADR 0126 — Popularité relative des plats : parts observées par configuration de choix, saison par proximité calendaire, règle de composition « popularité minimale »

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-17](../stories/VF-17.md) · **Exigences :** EF-23, EF-24
- **S'appuie sur :** [ADR 0104](0104-recommandations-explicables-par-strategies.md) (stratégies qui publient leurs facteurs),
  [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (types de plat, données du tenant),
  [ADR 0119](0119-regles-de-composition-strategies-du-logiciel-parametres-du-tenant.md) (stratégies de composition),
  [ADR 0125](0125-production-et-registres-en-ajout-seul-evenements-pour-l-inventaire.md) (portions servies),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (paramètres versionnés)

## Contexte

EF-23 demande la popularité **relative** des plats : la part d'un plat dépend des **autres choix** offerts au même repas, du
**contingent** présent, de la **saison** et du **site**. EF-24 demande que les menus soient composés en tenant compte de cette
popularité. Les portions servies par mets existent depuis VF-13 (module `production`) ; les types de plat sont des valeurs du
catalogue que le tenant désigne pour les recettes (`recette.types-plat`) ; les contingents présents chaque jour viennent des
cédules (VF-07). Aucune popularité n'est saisie : elle s'observe.

Trois questions : que mesure-t-on (un plat, un type de plat) ; comment les critères d'EF-23 filtrent-ils l'historique, et que
faire quand il manque d'observations ; comment la composition s'en sert-elle.

## Options

Unité observée : (a) la recette ; (b) **le type de plat** (grillade, casserole, dessert…, catalogue du tenant).

Autres choix : (i) ignorés ; (ii) pondérés ; (iii) **même configuration exigée** — on ne compare que les services qui offraient
exactement les mêmes types de plat.

Saison : (α) table mois → saison figée ; (β) saison du catalogue des aliments (`catalogue.saison`) ; (γ) **proximité
calendaire** — un jour observé est de la même saison que le jour de référence s'il en est à au plus *N* jours, quelle que soit
l'année (*N* réglé par le tenant, 7 à 91 jours).

Manque d'observations : (A) ne rien dire ; (B) **relâcher dans un ordre publié** — les contingents (et leurs cédules), puis la
saison ; jamais les autres choix ni le site — puis dire « non estimée » sous le minimum.

Composition : (1) proposer des menus (génération) ; (2) **règle de composition** `popularite-minimale` (stratégie du logiciel,
seuil et types de repas du tenant) **et** indicateur de popularité prévue dans la grille du cycle.

Calcul : (I) enregistré (table de popularités) ; (II) **à la lecture**, comme le coût (ADR 0116, 0121).

## Décision

**(b), (iii), (γ), (B), (2), (II).**

- **Observation** : pour un site, un jour et un type de repas, les portions servies de chaque mets (port publié
  `production.PortionsServiesPubliees`, ≤ 25 000 lignes par lecture, refus explicite au-delà) sont regroupées par type de plat
  de la recette (port `prevision.TypesMets` → `recette.CompositionsRecettes`) ; un mets sans type n'est pas un plat principal et
  est ignoré ; un service sans portion n'observe rien.
- **Stratégie `parts-observees`** (`PolitiquePopulariteObservee`, registre `PolitiquesPopularite`, code choisi par le tenant) :
  parmi les services du site qui offraient la **même configuration** (`ChoixOfferts`, 1 à 8 types), ceux de la même saison et
  avec les mêmes contingents présents ; la part d'un type est la **moyenne de ses parts quotidiennes** (un jour d'affluence ne
  pèse pas plus qu'un autre), arrondie à 0,1 % ; l'intervalle s'étend d'un écart type, borné à [0, 100]. Paliers : (saison +
  contingents) → (saison) → (aucun). `repli` est vrai dès qu'un critère est relâché ; sous le minimum d'observations, la
  popularité est « non estimée » (aucune part).
- **Facteurs publiés** (ADR 0104), dans l'ordre : `AUTRES_CHOIX` (types offerts), `SITE`, `SAISON` (« MM-JJ » début et fin),
  `CONTINGENT` (noms), `CEDULE` (rotations « 14-7 »), `HISTORIQUE` (du, au), `OBSERVATIONS` (nombre retenu) ; chacun dit s'il a
  été **retenu** ou relâché.
- **Fenêtre** : de *fenêtre* jours (28 à 730) jusqu'à la veille du jour de référence, ou jusqu'à hier pour un jour futur.
- **Paramètres du tenant** (`ParametresPopularite`, versionnés, journal de configuration
  `prevision.parametres-popularite.remplacer`) : stratégie, fenêtre (365), écart de saison (45), minimum (5).
- **Port publié** `prevision.PopularitesPubliees` (≤ 500 repas par demande) : la même estimation pour l'écran de la prévision et
  pour le menu.
- **Menu** : stratégie de composition `popularite-minimale` (seuil 1 à 50 %, types de repas visés) — un mets dont la popularité
  prévue est sous le seuil est une violation expliquée (`seuil`, `popularitePrevue`, `observations`) ; le nombre de repas non
  estimés est un facteur de la règle (`repasNonEstimes`). La popularité d'un mets est la part de son type partagée également
  entre les mets de ce type au même repas ; elle est prévue à la **prochaine date** où son jour du cycle sera servi.
  Le contrôle ne consulte la prévision que si une règle active la lit. La grille lit la même popularité
  (`GET /api/v1/menu/cycles/{id}/popularites`).

## Conséquences

- **Positives** : la popularité ne dépend que de données déjà saisies (portions servies, cédules) ; aucun référentiel figé ;
  la configuration exigée rend la popularité réellement **relative** ; chaque chiffre est expliqué et dit ce qu'il a relâché ;
  une nouvelle stratégie (pondération récente, régression) s'ajoute au registre sans toucher les gestionnaires.
- **Négatives** : une configuration nouvelle n'a aucune observation (non estimée) tant qu'elle n'a pas été servie *minimum*
  fois ; deux plats du même type au même repas se partagent la part également ; la lecture d'un cycle lit jusqu'à 365 jours de
  portions servies à chaque contrôle (mesure `vf17` à faire).
- **Suivi** : le coût par convive pondéré par la popularité (politique annoncée par l'ADR 0121) n'est pas livré par VF-17 :
  les parts égales restent la seule politique de coût ; la propositions de menus (VF-19) et la simulation (VF-20) liront le même
  port publié.

## Options écartées

- **(a)** : une recette nouvelle n'a pas d'historique ; le type de plat est la grandeur que le menu compose (couverture des
  types, VF-08) et que le tenant nomme.
- **(i)** : contredit EF-23 (« relative » aux autres choix) ; **(ii)** : exigerait un modèle de substitution non spécifié et
  inexplicable simplement.
- **(α)** : référence fonctionnelle figée (interdite, ADR 0005) et fausse d'un site à l'autre (nord, sud) ; **(β)** : la saison
  du catalogue décrit la disponibilité d'un aliment, pas la préférence d'un convive.
- **(A)** : un site neuf ou une configuration rare n'aurait jamais de réponse ; le relâchement publié reste explicable.
- **(1)** : la génération de propositions relève de VF-19 ; une règle de composition réutilise le contrôle, la sévérité et
  l'activation du tenant (ADR 0119).
- **(I)** : périmée à chaque service saisi et à chaque changement de paramètres ; la lecture bornée suffit.
