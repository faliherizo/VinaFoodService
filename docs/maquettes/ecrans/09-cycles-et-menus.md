# 09 — Cycle de menus et règles de composition

| | |
|---|---|
| Exigences | EF-17 (cycle par site), EF-18 (choix de menus par repas et par jour), EF-19 (journées d'exception), EF-20 (non-redondance), EF-21 (harmonie), EF-22 (équilibre de coût), EF-11 (coût prévisionnel), EF-27 (modification tracée), EF-12 (intervalles) |
| Stories | VF-07 (cycle calé sur les cédules), VF-08 (menus, règles, validation, coût prévisionnel) |
| Rôles | Conseiller : **E** ; gestion de contrats : **E, V** ; chef : **L, ajuster** ; gérant : **L** ; règles : conseiller, gestion de contrats, administrateur **E** |
| Routes | `/planification/cycles`, `/planification/cycles/:id`, `/planification/regles` |
| Maquettes | [cycle](../svg/09-cycle-de-menus-portable.svg) · [règles](../svg/09-regles-de-composition-portable.svg) |

![Cycle de menus](../svg/09-cycle-de-menus-portable.svg)

## Cycle de menus

- En-tête : cycle, site, durée calée sur l'horaire des contingents, version, pastille d'état (Brouillon, En validation,
  Approuvé, Retourné) ; commandes « Soumettre à la validation » (principale) et « Coût prévisionnel ».
- Navigation par 7 jours (« Jours précédents », « Jours suivants », « Jours 1 à 7 sur 21 ») ; case « Afficher les coûts par
  plat ».
- **Grille jours × types de repas** du tenant : chaque cellule liste les choix (plat principal en gras, puis les autres) ;
  activer une cellule ouvre la modale « Choix du repas » (ajouter, remplacer, ordonner ; motif exigé si le choix venait d'une
  recommandation, EF-27).
- Cellule en violation : bordure `erreur` **et** mention « Non conforme » ; journée d'exception : fond d'information **et**
  mention « Exception ».
- Carte **Contrôles du cycle** : chaque règle active avec son résultat écrit (Bloquant, Avertissement, Conforme) et
  l'emplacement de la violation (lien qui place le focus sur la cellule).
- Carte **Coût prévisionnel** (EF-11) : coût par repas, écart au budget, coût du cycle complet, lien vers le détail.
- **Validation** par la gestion de contrats : la même page, en lecture, avec « Approuver le cycle » et « Retourner avec
  commentaires » (commentaire par cellule) ; une règle bloquante empêche la soumission.

![Règles de composition](../svg/09-regles-de-composition-portable.svg)

## Règles de composition

- Tableau : règle (stratégie offerte par le logiciel), paramètres (famille, accords, intervalle, écart minimal : données du
  tenant), portée (tous les sites, un type de site), sévérité (Bloquante, Avertissement), active (case), « Modifier »
  (modale de paramétrage). « Ajouter une règle » choisit une stratégie puis ses paramètres.
- Carte **Intervalles de coût** (EF-12) : bornes « Moins cher sous » et « Plus cher à partir de ».
- Toute modification est versionnée et journalisée ; un cycle déjà approuvé garde la version des règles qui l'a validé.

## États

Cycle vide : « Aucun menu pour ces jours. Composer à partir des recommandations » (fiche 10). Cycle approuvé : lecture
seule, « Nouvelle version » pour le modifier. Conflit de version : `AlerteConflitVersion`.

## Accessibilité propre

La grille est un **tableau** (jours en `th scope="col"`, repas en `th scope="row"`), navigable au clavier cellule par
cellule ; chaque cellule s'annonce avec son état (« Jour 3, dîner, non conforme : poulet deux fois »). Aucune action par
glisser-déposer sans alternative par boutons (2.5.7).

## Responsive

390 px : un jour à la fois (« Jour précédent », « Jour suivant »), repas en cartes. 768 px : 3 jours par écran. 1680 px :
7 jours avec les coûts par plat affichés d'office.

## Annotations

- Cycle : 1. Violation d'une règle bloquante, écrite. 2. Journée d'exception (EF-19). 3. Contrôles et coût prévisionnel.
- Règles : 1. Stratégies du logiciel, paramètres et sévérité choisis par le tenant (ADR 0005).

## Écarts de la livraison VF-08

Livrés avec [VF-08](../../stories/VF-08.md). Un écart suivi d'une story se referme avec elle ; les autres sont retenus.

- **« Coût prévisionnel » dans l'en-tête** : la carte « Coût prévisionnel » est affichée d'office sous la grille (avec
  `cout.lire`), sans commande dédiée ; elle donne le coût par convive du cycle, le coût moyen par jour et le coût de chaque
  jour affiché. **Écart au budget** et lien « détail » : absents, le budget relève du module `finance`.
- **Case « Afficher les coûts par plat »** (et coûts par plat d'office à 1 680 px) : non livrée ; le coût par portion de
  chaque mets est rendu par l'API (`cout-previsionnel`) mais la grille ne l'affiche pas (point ouvert).
- **Motif exigé sur un choix recommandé** (EF-27) : le motif est facultatif ; il deviendra exigé avec les recommandations
  (VF-19). Même renvoi pour « Composer à partir des recommandations » à l'état « cycle vide » : la cellule écrit « Aucun mets ».
- **Retour avec commentaire par cellule** : un commentaire global (1 à 2 000 caractères) est livré, affiché dans l'en-tête du
  cycle retourné (point ouvert).
- **« Nouvelle version » d'un cycle approuvé** : non livrée ; un cycle approuvé est en lecture seule (point ouvert).
- **390 px, repas en cartes** : la grille reste un tableau d'un seul jour (repas en lignes), ce qui garde la sémantique
  `th scope` et la navigation au clavier sans second balisage.
- **Règles : colonne « Portée » (type de site)** : absente ; toute règle vaut pour tous les sites du tenant (point ouvert).
- **Règles : carte « Intervalles de coût »** : remplacée par un renvoi vers l'écran du coût de revient (VF-06), seul à écrire
  les bornes ; la page des règles porte en plus la carte « Familles des mets » (classement des mets, lu par la
  non-redondance et l'harmonie).
- **« Un cycle déjà approuvé garde la version des règles qui l'a validé »** : les contrôles s'évaluent toujours sur les
  règles actives à la lecture (point ouvert).
- **Historique** : une modale « Historique des modifications » (paginée) ; un mets qui n'est plus servi par le cycle s'y écrit
  « mets retiré du cycle ».

## Écarts de la livraison VF-17

Livrés avec [VF-17](../../stories/VF-17.md) (menus composés selon la popularité, EF-24).

- **Popularité prévue dans la grille** : chaque mets d'un repas estimé porte sa popularité prévue (« 31 % », nom accessible
  « Popularité prévue : 31 % ») ; la maquette n'en montre pas. Un repas non estimé n'affiche rien.
- **Modale « Choisir les plats »** : une section « Popularité prévue » rappelle la part de chaque mets du repas et ses facteurs.
- **Règles** : la stratégie « Popularité minimale » (seuil 1 à 50 %, types de repas visés) s'ajoute aux cinq stratégies de
  VF-08 ; ses violations nomment la popularité prévue, le seuil et les services observés.

## Écarts de la livraison VF-89

Livrés avec [VF-89](../../stories/VF-89.md) (coûts des menus, EF-11 ; [ADR 0204](../../adr/0204-variante-servie-et-cout-par-convive-pondere-par-la-popularite.md)).

- **Coûts par plat** : la case « Afficher les coûts par plat » n'est offerte qu'avec `cout.lire` ; cochée d'office à 1 680 px et
  plus. Chaque plat montre son coût par portion, « au moins … » s'il est partiel, ou « Non disponible » et sa cause écrite.
- **Variante servie** : la modale « Choix du repas » ajoute une section « Variantes servies » (une liste par composante
  substituable de chaque gabarit choisi, la denrée prévue d'abord) ; la grille écrit « Tofu au lieu de Poulet » sous le plat.
- **Coût prévisionnel** : la carte nomme la stratégie appliquée et le nombre de repas pondérés par la popularité ou aux parts
  égales.
- **Règles de composition** : une carte « Coût par convive » (stratégie du tenant, Enregistrer ; lecture seule sans
  `menu.configurer`), absente de la maquette.

## Écarts de la livraison VF-90

Livrés avec [VF-90](../../stories/VF-90.md) (versions, retours par repas, portée et règles figées, EF-18, EF-20 à EF-22, EF-27 ;
[ADR 0205](../../adr/0205-nouvelle-version-d-un-cycle-approuve-et-regles-figees-a-l-approbation.md)).

- **Nouvelle version** : un cycle approuvé offre « Créer une nouvelle version » (avec `menu.ecrire`) ; l'écran passe au brouillon
  créé. Un bandeau écrit « Version n du cycle », qui l'a créée et quand, et offre « Voir la version précédente » ou « Voir la
  nouvelle version ». Un cycle remplacé porte l'état « Remplacé ».
- **Retour par repas** : la modale « Retourner avec commentaires » ajoute la section « Commentaires par repas » (jour du cycle,
  repas, commentaire ; ajout et retrait par boutons, au plus 100) ; le commentaire général devient facultatif s'il y en a. La grille
  écrit « Commentaire du retour : … » dans la cellule, et l'en-tête dit combien de repas sont commentés.
- **Noms** : « Soumis par », « Décidé par », « Créée par » et l'historique nomment la personne par son nom affiché ; à défaut, par son
  sujet.
- **Recommandé** : la grille et la modale « Choix du repas » marquent le mets placé par une recommandation ; l'aide du motif dit qu'il
  est exigé quand ce mets est écarté ; l'historique nomme les mets recommandés écartés.
- **Règles** : colonne « Portée » et liste « Portée de la règle » (tous les sites, ou un type de site en vigueur) ; la carte
  « Contrôles du cycle » dit si elle applique les règles actives ou celles figées à l'approbation, avec leur date.
