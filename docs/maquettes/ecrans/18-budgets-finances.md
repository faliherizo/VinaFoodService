# 18 — Budgets et information financière

| | |
|---|---|
| Exigences | EF-51 (information du conseiller), EF-52 (budget et prévisionnel du prestataire), EF-53 (par site et consolidée, fréquences), EF-56 (intégration financière) |
| Stories | VF-22 (budgets, engagements, comptes à payer, vue du prestataire), VF-27 (connecteur financier) |
| Rôles | Conseiller : **E** ; gestion de contrats : **L** ; gérant prestataire : **L (la sienne)** |
| Route | `/finances/budgets` |
| Maquette | [portable](../svg/18-budgets-finances-portable.svg) |

![Budgets et information financière](../svg/18-budgets-finances-portable.svg)

## Contenu

- Sous-titre : exercice et **fraîcheur des données comptables** (date du dernier échange avec le connecteur financier).
- Filtres : exercice, site, prestataire, fréquence (hebdomadaire, bimensuelle, par quart, annuelle : fréquences du tenant).
- Indicateurs : budget annuel, réel à ce jour (et part de l'année écoulée), engagements, comptes à payer.
- Graphique « Prévisionnel hebdomadaire et réel » : barres appariées, **pleines** pour le prévisionnel et **en contour** pour
  le réel, valeur écrite au-dessus de chaque barre ; « Afficher en tableau ».
- Tableau par site : prestataire, budget, réel, engagé, à payer, écart (pastille écrite).
- **Vue du prestataire** : même écran limité à son organisation et à ses sites (portée, ADR 0101) ; le filtre « Prestataire »
  disparaît ; son prévisionnel hebdomadaire est modifiable par lui (EF-52).

## États

Connecteur en retard : bandeau « Attention : données comptables du 2026-11-25 ; l'échange suivant a échoué ». Exercice sans
budget : « Aucun budget saisi pour 2027. Saisir le budget ».

## Accessibilité propre

Le graphique a son tableau équivalent ; la distinction prévisionnel / réel tient à la forme et à la légende écrite, pas à la
couleur.

## Responsive

390 px : graphique remplacé par défaut par le tableau (le graphique reste accessible par un bouton) ; indicateurs empilés.

## Annotations

1. Fréquences de consolidation du tenant (EF-53).
