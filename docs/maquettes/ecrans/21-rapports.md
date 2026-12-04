# 21 — Rapports de coûts

| | |
|---|---|
| Exigences | EF-13 (périodes), EF-14 (consolidation : recette, menu, site, prestataire, organisation), EF-15 (comparaison entre sites et périodes), EF-16 (évolution et attribution des variations), EF-53 |
| Story | VF-24 |
| Rôles | Conseiller, gestion de contrats : **L** ; gérant : **L (ses sites)** ; chef : **L (terrain)** |
| Route | `/finances/rapports` |
| Maquette | [portable](../svg/21-rapports-portable.svg) |

![Rapports de coûts](../svg/21-rapports-portable.svg)

## Contenu

- Paramètres : rapport (coût par repas, coût par recette, pertes, achats…), périodicité (quotidienne à annuelle), période A,
  période B (comparaison), consolider par (recette, menu, site, prestataire, organisation) ; « Produire le rapport ».
- Exports : « Exporter en CSV », « Exporter en PDF » (PDF/A accessible du socle).
- Graphique de comparaison des sites, valeurs écrites, moyenne de l'organisation en sous-titre.
- Tableau **Attribution des variations** (EF-16) : par ligne, valeur période A, période B, écart, et sa décomposition « dû aux
  prix », « dû aux recettes », « dû aux ingrédients » ; ligne de total en gras.

## États

Production longue : traitement asynchrone, « Rapport en préparation » puis lien de téléchargement annoncé. Période sans
données : « Aucune donnée pour octobre 2026. » Portée : un gérant ne voit que ses sites ; la consolidation « Organisation »
lui est absente.

## Accessibilité propre

Tableau avec `caption`, `tfoot` pour le total ; les montants signés s'écrivent avec « plus » ou « moins » dans le nom
accessible ; le PDF exporté est balisé (PDF/UA).

## Responsive

390 px : paramètres empilés, « Produire le rapport » pleine largeur ; tableau d'attribution dans sa région défilante.

## Annotations

1. Graphique doublé de valeurs. 2. Attribution des variations (EF-16) ; la méthode de décomposition reste à fixer (VF-24).
