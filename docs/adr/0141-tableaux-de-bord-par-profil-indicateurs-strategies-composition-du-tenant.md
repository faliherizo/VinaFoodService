# ADR 0141 — Tableaux de bord par profil : horizons du domaine, indicateurs en stratégies, composition du tenant

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-25](../stories/VF-25.md) · **Exigence :** EF-60
- **S'appuie sur :** [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (aucune référence figée),
  [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation),
  [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés),
  [ADR 0128](0128-rapports-de-couts-calcules-a-la-lecture-attribution-sequentielle.md) (rapports de coûts calculés à la lecture)

## Contexte

Le client veut des tableaux de bord adaptés au profil de la personne : terrain, gestionnaire, direction, organisation (EF-60).
Les indicateurs existent déjà dans d'autres modules : coût des portions servies et des pertes (`pilotage`, VF-24), valeur de
l'inventaire et denrées à surveiller (`inventaire`, VF-11), commandes à valider et envoyées (`approvisionnement`, VF-09), cycles
de menus en validation (`menu`, VF-08) et présences prévues (`prevision`, VF-16). Le socle offrait déjà un écran de composition
du tableau de bord du tenant (`configuration.IndicateurTableau`, MT-06), dont les valeurs venaient encore de VinaMedic.

Il faut décider :
- ce qu'est un profil ;
- qui choisit les indicateurs, et comment ils sont lus sans toucher aux tables des autres modules ;
- ce que voit chaque personne ;
- comment une lecture qui échoue se manifeste.

## Options

**Profil :**
- (a) un rôle du tenant ;
- (b) un catalogue de profils du tenant, chacun avec ses indicateurs ;
- (c) **un horizon du domaine**, chacun fixant une périodicité, un périmètre et une comparaison :

  | Profil | Périodicité | Périmètre | Comparaison |
  |---|---|---|---|
  | terrain | jour | un site | aucune |
  | gestionnaire | semaine ISO | sites de la portée | aucune |
  | direction | mois | sites de la portée | mois précédent |
  | organisation | mois | tenant entier | mois précédent |

**Indicateurs :**
- (i) une formule saisie par le tenant ;
- (ii) **une stratégie codée par indicateur**, dont le tenant choisit la liste et l'ordre ;
- (iii) des agrégats matérialisés par événements.

**Lecture des sources :**
- (α) requêtes sur les tables des autres modules ;
- (β) **un port publié par module source** (`inventaire.InventairesPublies`, `approvisionnement.CommandesPubliees`,
  `menu.CyclesPublies`, `prevision.PrevisionsPubliees`, `configuration.CompositionTableauPubliee`), lu par une couche
  anticorruption du `pilotage`. Le calcul des coûts de VF-24 est réutilisé tel quel.

**Échec d'une source :**
- (1) l'appel entier échoue ;
- (2) **l'indicateur seul devient « indisponible »**, avec son motif.

## Décision

Options retenues : **(c), (ii), (β), (2)**.

**Composition**
- Les huit indicateurs sont des stratégies fermées du code :
  - `COUTS_SERVIS` ;
  - `PRESENCES_PREVUES` ;
  - `PERTES` ;
  - `COMMANDES_A_VALIDER` ;
  - `COMMANDES_ENVOYEES` ;
  - `VALEUR_INVENTAIRE` ;
  - `DENREES_A_SURVEILLER` ;
  - `CYCLES_EN_VALIDATION`.
- Chaque indicateur déclare ses permissions, son horizon (période, jour, instant) et son unité.
- Le tenant les retient et les ordonne dans l'écran de composition existant : ses valeurs VinaMedic sont remplacées par ces huit
  indicateurs.
- Sans composition enregistrée, les huit indicateurs s'affichent dans l'ordre du code.
- Une seule composition vaut pour tous les profils.

**Visibilité d'un indicateur**
- Un indicateur n'est mesuré que sur les sites où l'utilisateur détient **toutes** ses permissions (ADR 0101).
- Pour l'organisation, il faut détenir ces permissions sur tout le tenant.

**Profils offerts**
- Le profil terrain est offert dès qu'un indicateur est lisible sur un site.
- Les profils gestionnaire et direction exigent en plus `pilotage.lire` et `cout.lire` sur au moins un site.
- Le profil organisation exige ces deux lectures sur tout le tenant.

**Route**
- `GET /api/v1/pilotage/tableau-de-bord` est ouverte à toute session du tenant : le refus est porté par chaque indicateur.
- Une session qui ne lit rien reçoit un tableau vide, pas un 403.
- Réponses aux demandes invalides :

  | Demande | Réponse |
  |---|---|
  | profil inconnu | 400 `pilotage.tableau.profil-invalide` |
  | profil non offert | 400 `pilotage.tableau.profil-non-offert` |
  | site demandé avec le profil organisation | 400 `pilotage.tableau.site-hors-profil` |
  | site hors de la portée | 404 |

**Contenu de chaque indicateur**
- Chaque indicateur publie :
  - sa définition ;
  - sa période, qui est le jour même pour un état instantané ;
  - le nombre de sites comptés ;
  - sa valeur comparée, s'il y a lieu ;
  - ses facteurs (ADR 0104) ;
  - sa valeur par site.
- Une valeur qui omet des coûts manquants est marquée partielle (« au moins »).

**Échec d'une source**
- L'indicateur porte le code de la règle métier en cause (ex. `pilotage.rapport.trop-vaste`).
- Pour toute autre erreur, il porte `pilotage.indicateur.indisponible`.
- Les autres indicateurs restent servis.

**Bornes**
- Au plus 200 sites par lecture. Un port source refuse d'aller au-delà plutôt que de tronquer.
- Chaque source garde sa propre borne (rapport de coûts : 20 000 agrégats par période).

## Conséquences

**Positives**
- Aucun état à synchroniser.
- Le tableau reflète les sources à chaque lecture.
- Un nouveau module ajoute un indicateur par une stratégie et un port publié, sans toucher aux autres (OCP).
- Une source en panne n'éteint pas le tableau.

**Négatives**
- Le coût d'une lecture est la somme des sources, au pire huit lectures bornées (SLO 2 s, plan JMeter `vf25`).
- Les profils ne sont pas paramétrables par le tenant : écart assumé à l'esprit de l'ADR 0005. Un profil gouverne
  l'arithmétique des périodes et le périmètre, et des profils libres exigeraient un moteur de règles.
- La composition est unique pour tous les profils.
- Le coût est affiché par portion servie, pas par repas.

**Suivi**
- Alertes (VF-14) comme indicateur.
- Composition propre à chaque profil.
- Comparaison au budget (VF-23 et `finance`).
- État de la tablette et des réceptions (VF-10).
- Suites de contrat pour les nouveaux ports publiés.

## Options écartées

- **(a)** : un rôle dit ce qu'on peut faire, pas l'horizon qu'on regarde. Une même personne regarde le jour puis le mois.
- **(b)** : il faudrait au tenant une arithmétique des périodes ; reportée tant qu'aucun client ne la demande.
- **(i)** : un langage de formules serait une surface d'erreurs et de failles sans besoin exprimé.
- **(iii)** : il faudrait un second modèle à tenir cohérent avec chaque source (même raison que l'ADR 0128).
- **(α)** : interdit par l'isolation des modules.
- **(1)** : un tableau de bord sert à voir l'état d'ensemble ; un indicateur en panne ne doit pas cacher les autres.
