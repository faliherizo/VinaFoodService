# ADR 0103 — Quantités, unités et conversions

- **Statut :** Accepté · **Date :** 2026-12-03 · **Story :** VF-02 · **Exigences :** EF-05, EF-08, EF-29

## Contexte
Recettes, commandes, inventaires et coûts manipulent des quantités dans des unités variées : g, kg, ml, unité, caisse de 12, sac
de 10 kg. Une erreur d'unité fausse tous les coûts et toutes les commandes.

## Décision
- **Valeur `Quantite(valeur, unite)`** : `BigDecimal`, jamais de flottant. Les unités sont un référentiel du tenant, avec leur
  dimension (masse, volume, unité) et leur facteur vers l'unité de base de la dimension.
- **Conversions entre dimensions** (ml → g pour une denrée, « caisse » → unités) : des **conversions par denrée**, données du
  tenant. Une conversion absente est une erreur explicite (`catalogue.conversion-absente`), jamais une supposition.
- **Arrondis** : l'arrondi n'intervient qu'à l'affichage et à la commande (multiple du format du fournisseur) ; les montants sont
  arrondis au cent au moment de les présenter.

## Conséquences
- (+) Coûts et besoins exacts ; mise à l'échelle des recettes sans dérive.
- (−) Le tenant doit tenir ses conversions ; l'écran du catalogue signale les denrées employées sans conversion.
