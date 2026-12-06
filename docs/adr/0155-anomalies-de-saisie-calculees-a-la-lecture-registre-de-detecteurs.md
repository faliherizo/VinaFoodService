# ADR 0155 — Anomalies de saisie calculées à la lecture : registre de détecteurs, seuils du tenant, traitements en ajout seul

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-31](../stories/VF-31.md) · **Exigence :** EF-63 (et EF-47 par
  l'alerte « Anomalie »)
- **S'appuie sur :** [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (aucune référence figée),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (version lue, If-Match),
  [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation),
  [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés),
  [ADR 0149](0149-alertes-metier-calculees-a-la-lecture-registre-de-sources.md) (alertes calculées à la lecture),
  [ADR 0150](0150-accuses-d-alerte-en-ajout-seul.md) (accusés en ajout seul),
  [ADR 0156](0156-journal-des-saisies-par-interception-en-ajout-seul.md) (journal des saisies)

## Contexte

Le client veut des contrôles de cohérence des saisies et le signalement des anomalies qui faussent les analyses ou les
recommandations, dont les modifications suspectes (EF-63). Les données en cause sont saisies dans d'autres modules : présences
réelles (`prevision`), production et portions servies (`production`), comptes d'inventaire (`inventaire`). La prévision, la
popularité, les quantités recommandées, les besoins des commandes et les rapports de coûts les lisent. Une correction répétée ne
se voit que si chaque saisie est tracée : c'est l'objet de l'ADR 0156.

Il faut décider :
- si les anomalies sont stockées, ou calculées quand on les lit ;
- comment ajouter un détecteur sans toucher au calcul ;
- quelles statistiques fondent un « écart hors norme » et comment elles s'expliquent ;
- ce qu'est un seuil, une fenêtre, et qui les règle ;
- comment une anomalie se traite, et ce qu'elle déclenche.

## Options

**Persistance :**
- (a) un **traitement périodique borné** (tâche planifiée qui écrit les anomalies détectées) ;
- (b) des anomalies **calculées à la lecture**, seul le traitement étant écrit.

**Extension :**
- (i) un `switch` sur le type dans un service unique ;
- (ii) **un registre de détecteurs** (`DetecteurAnomalies`) : chaque détecteur porte un code, un type, les permissions de lecture
  qu'il exige et son calcul ; le registre est une liste de beans.

**Norme statistique :**
- (1) moyenne et écart type ;
- (2) **médiane et écart absolu médian (MAD)**, score robuste.

## Décision

Options **(b)**, **(ii)** et **(2)**.

- **Calcul à la lecture** : comme les alertes (ADR 0149), sans tâche planifiée ni table d'anomalies. Une anomalie disparaît
  d'elle-même quand la donnée est corrigée. Le calcul est borné :
  - ≤ 200 sites ;
  - fenêtre d'au plus 30 jours (14 par défaut) ;
  - ≤ 5 000 saisies tracées par site ;
  - historique ≤ 90 jours ;
  - une page ≤ 100.
- **Catalogue de types** (`TypeAnomalie`, domaine) ; chaque type a un seuil et une fenêtre bornés par le domaine :

  | Type | Seuil (défaut) | Fenêtre (défaut) |
  |---|---|---|
  | `CORRECTIONS_REPETEES` | corrections 2–20 (3) | heures 1–168 (24) |
  | `ECART_HORS_NORME` | dixièmes du score 20–100 (35) | jours d'historique 14–90 (56) |
  | `SAISIE_INCOHERENTE` | portions par convive 1–20 (4) | sans objet |
  | `MODIFICATION_TARDIVE` | jours 1–60 (3) | sans objet |

- **Registre de détecteurs** : cinq détecteurs en stratégies, qui ne lisent que des **ports publiés** par des ports
  anti-corruption du pilotage :

  | Détecteur | Type | Lit | Permissions de plus |
  |---|---|---|---|
  | `corrections-repetees` | corrections répétées | `audit.SaisiesPubliees` | — |
  | `presences-hors-norme` | écart hors norme | présences réelles (`prevision`) | `prevision.lire` |
  | `portions-hors-norme` | écart hors norme | portions servies (`production`) | `production.lire` |
  | `saisies-incoherentes` | saisie incohérente | présences et portions | `prevision.lire`, `production.lire` |
  | `modifications-tardives` | modification tardive | `audit.SaisiesPubliees` | — |

  Ajouter un détecteur, c'est ajouter un bean à la liste ; `CalculAnomalies` ne change pas.
- **Politiques du domaine** (invariants communs à tous les tenants) :
  - **corrections répétées** : n + 1 saisies d'une même donnée dans une fenêtre glissante de T heures, c'est n corrections ;
    critique à deux fois le seuil ;
  - **écart robuste** : score 0,6745 × (valeur − médiane) / MAD, sur au moins 7 observations ; MAD d'au moins une unité, pour
    qu'un historique constant ne rende pas toute variation infinie ; critique à deux fois le seuil ;
  - **saisie incohérente** : portions servies sans présence, ou au-delà du seuil par convive ; critique ;
  - **modification tardive** : saisie faite plus de N jours après le jour concerné ; avertissement à trois fois le délai.
- **Facteurs** (ADR 0104) : chaque anomalie publie ses facteurs.
  - Valeur, médiane, dispersion, bornes attendues, score, seuil appliqué, observations.
  - Nombre de corrections, valeurs successives, première et dernière saisie.
  - **Rôles des auteurs, jamais leur nom.** Les rôles sont lus en une requête par le port `RolesActeurs`, défini dans `commun` et
    implémenté par `identite`.
  - Les **analyses qu'elle peut fausser** (`AnalyseFaussee`).
  - L'**écran où corriger** (présences, journée de production, inventaire).
- **Clé stable** : `TYPE|site|jour|donnée`. Elle relie une anomalie à ses traitements.
- **Traitements en ajout seul** (`pilotage.traitement_anomalie`, `SELECT`/`INSERT` seulement), comme les accusés de l'ADR 0150 :
  - prise en charge ; justifiée ou exclue des calculs, ces deux décisions exigeant un motif ;
  - le dernier traitement fait l'état ;
  - un traitement n'est accepté que pour une anomalie recalculée **sur le seul site désigné** et lisible par la personne (404
    sinon).
- **Portée** (ADR 0101) :
  - chaque détecteur n'examine que les sites où la personne détient `pilotage.anomalies.lire` **et** ses permissions propres ;
  - un site sans anomalie lisible rend 404 ;
  - un détecteur en échec est nommé dans `indisponibles`, sans éteindre les autres.
- **Paramètres** :
  - `ParametresAnomalies` est un agrégat versionné, sous `If-Match` (409/428) ;
  - tables `pilotage.parametres_anomalies` et `reglage_anomalie` ;
  - le remplacement exige `pilotage.anomalies.configurer` sur **tout** le tenant (403 `pilotage.anomalies.hors-portee` sinon) ;
  - il est inscrit au journal de configuration (`pilotage.anomalies.remplacer`).
- **Alerte VF-14** : un sixième type d'alerte, `ANOMALIE` (seuil en jours, 1–30, 7 par défaut), et sa source `SourceAnomalies`.
  Chaque anomalie **à examiner** des N derniers jours devient une alerte qui mène à l'écran des anomalies. Elle compte ainsi dans
  l'indicateur `ALERTES` du tableau de bord.

## Conséquences

**Bénéfices :**
- aucune donnée dupliquée ni désynchronisée ; une correction efface l'anomalie à la lecture suivante ;
- l'ajout d'un détecteur est local (OCP) ;
- les règles sont explicables et identiques pour tous les tenants ; seuls les seuils et fenêtres sont du tenant.

**Coûts :**
- chaque lecture recalcule. La liste est classée T1 (2 s) au document des SLO, et le plan JMeter `vf31` la mesure en volume
  (22 sites × 30 jours × 3 repas).

**Points ouverts :**
- **« Exclue des calculs »** ne fait pour l'instant que consigner la décision : la prévision, la popularité et les rapports ne
  filtrent pas encore les données exclues. Le futur port publié `DonneesExcluesPilotage` sera lu par ces modules.
- **Détecteurs non livrés.** Le brief cite servi > produit, perte > stock, réception > commandé, écarts des prix reçus et
  modification après clôture d'une période. Ils attendent des ports publiés (pertes, réceptions, clôture) et s'ajouteront au
  registre sans toucher au calcul.
- Les comptes d'inventaire sont tracés mais ne sont pas encore examinés par un détecteur.

**Options écartées :**
- **(a) traitement périodique** : il faut un ordonnanceur multi-tenant, et il montre des anomalies périmées entre deux passages.
- **(i) `switch`** : chaque ajout de détecteur modifierait le calcul.
- **(1) moyenne et écart type** : une seule saisie aberrante déplace la norme qu'elle devait révéler.
