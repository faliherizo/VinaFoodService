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
