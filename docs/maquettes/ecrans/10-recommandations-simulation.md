# 10 — Recommandations de menus et simulation

| | |
|---|---|
| Exigences | EF-23 (popularité relative), EF-24 (composer selon la popularité), EF-26 (recommander des choix), EF-48 (réemploi des surplus), EF-49 (ingrédients communs), EF-28 (simulation), EF-64 (recommandation expliquée), EF-27 (modification tracée) |
| Stories | VF-17 (popularité), VF-19 (recommandation, réemploi, optimisation), VF-20 (simulation) |
| Rôles | Conseiller : **E** (accepter, refuser, simuler) ; gestion de contrats : **L** |
| Route | `/planification/recommandations` |
| Maquette | [portable](../svg/10-recommandations-simulation-portable.svg) |

![Recommandations et simulation](../svg/10-recommandations-simulation-portable.svg)

## Objet

Proposer des changements au cycle (choix plus populaires, ingrédients communs, réemploi des surplus) **avec leurs facteurs**,
et mesurer l'effet d'un scénario avant de toucher aux données réelles.

## Contenu

- Une carte par proposition : ce qui change (jour, repas, plat remplacé), **facteurs** écrits (popularité, ingrédient
  commun, coût, surplus), commandes « Accepter », « Refuser », « Modifier le choix ». Refuser demande un motif court ; le
  refus et son motif alimentent la stratégie (ADR 0104).
- Carte **Popularité relative** (EF-23) : part de chaque type de plat (types du tenant), pour le repas, la saison et le
  contingent ; barres doublées du pourcentage.
- Carte **Simuler un scénario** (EF-28) : nom, variation des présences, jours du cycle ; « Lancer la simulation » ; résultats
  en tableau (coût par repas, quantités, inventaire requis, pertes estimées ; actuel, scénario, écart). Aucune donnée réelle
  n'est modifiée ; un scénario s'enregistre pour être comparé.

## États

Aucune proposition : « Aucune recommandation pour ce cycle. » Simulation en cours : traitement asynchrone, progression écrite
(« Calcul en cours, 40 % »). Recommandation périmée (le cycle a changé) : la carte le dit et propose « Recalculer ».

## Accessibilité propre

Chaque carte est une `section` titrée ; les facteurs sont une liste ; « Accepter » porte le nom complet de la proposition.

## Responsive

390 et 768 px : simulation sous les propositions. 1680 px : propositions sur deux colonnes à gauche, simulation à droite.

## Annotations

1. Proposition expliquée par ses facteurs (EF-64), acceptée ou refusée par une personne.
2. Simulation sans effet sur les données réelles (EF-28).

## Écarts de la livraison VF-17

Livrés avec [VF-17](../../stories/VF-17.md) (popularité relative, EF-23). Un écart suivi d'une story se referme avec elle ; les
autres sont retenus.

- **Propositions et simulation absentes** : la page ne porte que la carte « Popularité relative » ; les cartes de propositions
  (EF-26, EF-48, EF-49) relèvent de VF-19, la simulation (EF-28) de VF-20.
- **Filtres ajoutés au-dessus de la carte** : site, repas, jour de référence (aujourd'hui par défaut) et « Choix offerts
  ensemble » (configurations observées, la plus fréquente d'abord) ; la popularité est relative à ces choix (ADR 0126), il faut
  donc pouvoir les désigner.
- **Sous-titre de la carte** : « Stratégie · N services observés retenus · version » au lieu de « saison, contingent » ; la
  saison, les contingents, les cédules, la fenêtre et les critères relâchés sont dans la liste des facteurs sous les barres
  (ADR 0104), chacun dit retenu ou relâché.
- **« Non estimée »** : sous le minimum d'observations, la carte l'écrit avec le nombre de services retenus au lieu des barres.
- **Commande « Paramètres »** (permission `prevision.parametrer`) : modale `<dialog>` de la stratégie, de la fenêtre, de la
  saison et du minimum, sous `If-Match` ; absente de la maquette.

## Écarts de la livraison VF-19

Livrés avec [VF-19](../../stories/VF-19.md) (propositions de changement, EF-26, EF-48, EF-49 ; ADR 0143, 0144). Un écart suivi
d'une story se referme avec elle ; les autres sont retenus.

- **Propositions livrées** dans une section « Propositions de changement » au-dessus de la carte « Popularité relative » ; la
  simulation (EF-28) reste à VF-20.
- **Formulaire de choix** ajouté au-dessus des cartes : cycle, stratégie (ingrédients communs, mets appréciés, réemploi des
  surplus), jour de départ et horizon (1 à 28 jours). Une stratégie à la fois : chacune a ses facteurs (ADR 0143).
- **Ligne d'état du cycle** (« Cycle approuvé · version 3 · du … au … ») et liste « Facteurs de l'analyse » (horizon, jours
  d'événement écartés, règles bloquantes consultées, bornes) sous le formulaire ; absentes de la maquette.
- **« Modifier le choix » non livré** : la composition à la main reste dans la grille du cycle (fiche 09) ; une proposition
  s'accepte telle quelle ou se refuse.
- **« Accepter » retiré** sur un cycle non modifiable (soumis, approuvé), avec la raison écrite ; « Refuser » reste offert.
- **Réemploi daté** : la carte d'un réemploi de surplus porte sa date et dit que l'accepter n'écrit pas le cycle (ADR 0144) ;
  une liste « Aucun réemploi trouvé » nomme chaque surplus sans repas et « congeler avant le … ».
- **Tableau « Décisions enregistrées »** (date, repas, changement, stratégie, décision, motif, auteur) sous les cartes.
- **Refus** : modale `<dialog>` à motif obligatoire (1 à 500 caractères) ; le refus **exclut** la proposition, il ne pondère pas
  encore la stratégie (point ouvert de l'ADR 0143).

## Écarts de la livraison VF-20

Livrés avec [VF-20](../../stories/VF-20.md) (simulation de scénarios, EF-28 ; ADR 0151, 0152). Un écart suivi d'une story se
referme avec elle ; les autres sont retenus.

- **Carte « Simulation de scénarios »** sous les propositions de changement, à toutes les largeurs : le volet de droite à 1 680 px
  n'est pas livré, les tableaux de résultats demandant toute la largeur.
- **Période** : « jours du cycle » remplacé par un premier jour simulé et un nombre de jours (1 à 28), comme les propositions
  de VF-19.
- **Variations** : au lieu de la seule variation des présences, une liste de variations (au plus dix) de quatre natures —
  présences (nombre absolu ou pourcentage), remplacement d'un mets (mets proposé choisi page par page dans le bottin), prix d'une
  denrée, part d'un mets. La variation des présences **par contingent** est offerte à l'écran depuis VF-42 (voir plus bas).
- **Calcul synchrone**, borné (ADR 0151) : pas de progression en pourcentage ; « Simulation en cours… » est annoncé dans une zone
  `role="status"`, et un calcul trop vaste est refusé par un message qui dit quoi réduire.
- **Résultats** : en plus du tableau actuel / scénario / écart (l'écart écrit « hausse », « baisse » ou « stable », jamais par la
  seule couleur), un tableau de l'effet de chaque variation, les portions par mets, les besoins et achats par denrée, puis les
  facteurs du calcul et l'instant du calcul. Sans permission de lire les coûts, les montants sont absents et le dit.
- **Scénarios enregistrés** : tableau paginé (nom, période, variations, auteur et instant) avec « Relire » (recalculé sur les
  données du moment) et des cases « Comparer » ; « Comparer la sélection » (2 ou 3) affiche un tableau côte à côte.
- **Appliquer au cycle** : offert sur un scénario relu qui remplace au moins un mets d'un cycle modifiable, après confirmation
  dans une modale `<dialog>` ; seuls les remplacements s'appliquent, et la raison est écrite quand le scénario ne s'applique pas.

## Écarts de la livraison VF-42

Livrés avec [VF-42](../../stories/VF-42.md) (ADR 0170), suites de VF-20.

- **Portée des présences** : une variation des présences porte une liste « Portée des présences » — « Tout le site » ou un
  contingent du site. Les contingents proposés sont ceux publiés par la **dernière simulation** du cycle (la simulation ne lit
  pas un autre module pour remplir la liste) ; avant la première simulation, l'option unique dit « Tout le site (simulez
  d'abord pour choisir un contingent) ». L'effet de la variation nomme le contingent (« Présences — Équipe A »).
- **Répartition par popularité observée** : les convives d'un repas se répartissent entre les types de plat selon la popularité
  observée (VF-17), puis également entre les mets d'un même type ; à défaut d'estimation, parts égales. Les facteurs disent
  la répartition retenue, le nombre de repas répartis par la popularité et le nombre de repas au repli.
