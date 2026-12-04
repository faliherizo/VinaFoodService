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
