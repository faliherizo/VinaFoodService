# ADR 0149 — Alertes métier calculées à la lecture : catalogue de types, registre de sources, seuils du tenant

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-14](../stories/VF-14.md) · **Exigence :** EF-47
- **S'appuie sur :** [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (aucune référence figée),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (version lue, If-Match),
  [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation),
  [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés),
  [ADR 0141](0141-tableaux-de-bord-par-profil-indicateurs-strategies-composition-du-tenant.md) (indicateurs lus par des ports publiés)

## Contexte

Le client veut des alertes sur les produits à utiliser en priorité, les dates limites, les surplus disponibles, l'inventaire
critique et les écarts significatifs, avec des seuils configurables (EF-47). Les faits existent déjà dans d'autres modules :
lots et registre de congélation (`inventaire`, VF-12), positions et derniers comptes (`inventaire`, VF-11), surplus et pertes
(`production`, VF-13). Le module `pilotage` compose déjà les indicateurs du tableau de bord à partir de ports publiés (ADR 0141).

Il faut décider :
- où vivent les alertes, et si elles sont stockées ;
- comment ajouter un type ou une source sans toucher au calcul ;
- ce qu'est un seuil, et où sont fixés les niveaux critiques des denrées, que VF-11 a reportés ;
- ce que voit chaque personne, et comment une source en panne se manifeste.

## Options

**Persistance des alertes :**
- (a) des alertes **matérialisées** par des abonnés aux événements des modules sources (lot reçu, surplus saisi, compte terminé) ;
- (b) des alertes **calculées à la lecture** à partir des ports publiés, seul l'accusé étant écrit (ADR 0150).

**Extension :**
- (i) un `switch` sur le type dans un service unique ;
- (ii) **un registre de sources** (`SourceAlertes`) : chaque source porte un type, les permissions de lecture qu'elle exige et son
  calcul ; le registre est une liste de beans.

**Seuils :**
- (1) des constantes ;
- (2) **un réglage par type, donnée du tenant versionnée** (activation et seuil entier borné par le domaine), plus des niveaux
  critiques par denrée, pour un site ou pour tous.

## Décision

Options **(b)**, **(ii)** et **(2)**.

- **Catalogue de types** (`TypeAlerte`, domaine) : `UTILISER_EN_PRIORITE` (jours, 1 à 90, 3 par défaut), `DATE_LIMITE` (jours,
  0 à 30, 1), `SURPLUS` (portions, 1 à 10 000, 1), `INVENTAIRE_CRITIQUE` (marge d'avertissement en %, 0 à 100, 20) et `ECART`
  (%, 1 à 100, 10). Le type est un invariant du domaine ; son seuil et son activation sont des données du tenant (ADR 0005).
- **Registre de sources** : sept sources en stratégies, chacune liée à un type et à ses permissions de lecture :

  | Source | Type | Lit | Permission |
  |---|---|---|---|
  | `LOTS_PRIORITAIRES` | utiliser en priorité | lots qui périment d'aujourd'hui à J+seuil | `inventaire.lire` |
  | `LOTS_PERIMES` | date limite | lots périmés encore en stock | `inventaire.lire` |
  | `CONGELATIONS` | date limite | inscriptions du registre à J+seuil | `inventaire.lire` |
  | `SURPLUS` | surplus | surplus utilisables d'au moins seuil portions | `production.lire` |
  | `STOCKS_CRITIQUES` | inventaire critique | stock théorique des denrées à niveau | `inventaire.lire` |
  | `ECARTS_INVENTAIRE` | écart | écart du dernier compte ≥ seuil | `inventaire.lire` |
  | `PERTES` | écart | portions perdues / (servies + perdues) sur 7 jours ≥ seuil | `production.lire` |

  Ajouter une source, c'est ajouter un bean à la liste ; `CalculAlertes` ne change pas.
- **Ports** : `pilotage` lit l'inventaire par un nouveau port publié étroit, `inventaire.application.port.SurveillanceInventairePubliee`
  (lots et congélations à échéance, au plus 100 par site, les premiers à échéance ; positions des denrées suivies ou au-delà d'un
  écart, au plus 6 000), sans toucher au domaine de l'inventaire. Surplus et pertes viennent des ports publiés existants de la
  production ; les noms des denrées du `RepertoireDenrees` du catalogue.
- **Gravité** (`PolitiqueGraviteAlertes`, domaine) : échéance passée → critique ; aujourd'hui ou demain → avertissement ; sinon
  information. Écart ≥ 2 × seuil → critique, ≥ seuil → avertissement. Stock ≤ niveau → critique, ≤ niveau × (1 + marge) →
  avertissement.
- **Facteurs** (ADR 0104) : chaque alerte publie ses facteurs (péremption, jours restants, quantité et unité, seuil appliqué,
  numéro de lot, stock théorique, niveau, écart, portions…) et l'écran où agir (lots, inventaire, registres).
- **Clé stable** : `TYPE:NATURE:objet:repère` (repère = échéance, jour, ou instant du compte) ; elle relie l'alerte à ses accusés
  (ADR 0150) et change quand la cause change (nouvelle échéance, nouveau compte).
- **Portée** (ADR 0101) : chaque source n'est calculée que sur les sites où la personne détient ses permissions ; un site sans
  source lisible rend 404. Les sites viennent du port de sites du pilotage (≤ 200).
- **Panne isolée** : une source qui échoue est nommée dans `indisponibles` ; les autres alertes sont rendues (comme ADR 0141).
- **Tableau de bord** : un neuvième indicateur `ALERTES` (`SourceAlertesIndicateur`) compte les alertes actives par site, un
  facteur par gravité ; il suit la composition du tenant (`configuration.IndicateurTableau.ALERTES`).
- **Paramètres** : `ParametresAlertes` (agrégat du domaine, version, `If-Match`, 409/428), tables `pilotage.parametres_alertes`,
  `reglage_alerte`, `niveau_critique` ; le remplacement exige `pilotage.alertes.configurer` sur **tout** le tenant (403 sinon) et
  est inscrit au journal de configuration (`pilotage.alertes.remplacer`). Au plus 500 niveaux critiques ; une denrée et un site
  inconnus sont refusés par champ (`niveaux[i].denreeId`).

## Conséquences

- Aucune alerte périmée : une alerte disparaît d'elle-même quand sa cause disparaît (lot consommé, compte corrigé).
- Le coût de lecture est borné par source et par site (SLO `GET /api/v1/pilotage/alertes` T1, 2 s ; ≤ 200 sites) ; la liste est
  paginée en mémoire après calcul (≤ 100 par page).
- Pas d'historique des alertes elles-mêmes : seul l'accusé est conservé (ADR 0150).
- Les niveaux critiques, attendus par la maquette 14 dès VF-11, sont désormais une donnée du tenant tenue par `pilotage`.
- **Ouvert** : notification push (module `notification`) des alertes critiques par abonnement de rôle ; seuils propres à un site
  pour les types autres que l'inventaire critique ; libellé de l'unité plutôt que son code dans les facteurs.

## Options écartées

- **(a) Alertes matérialisées** : une table d'alertes à tenir à jour par des abonnés à chaque événement source, avec le risque
  d'alertes orphelines quand une correction ne publie pas d'événement ; inutile tant que le calcul à la lecture tient sous ses
  bornes.
- **(i) `switch` sur le type** : chaque nouvelle source modifierait le calcul (OCP).
- **(1) Constantes** : contraires à EF-47 (« seuils configurables ») et à l'ADR 0005.
