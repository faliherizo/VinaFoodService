# 07 — Coût de revient

| | |
|---|---|
| Exigences | EF-08 (coût par recette et par portion), EF-10 (selon fournisseur et site), EF-12 (intervalles de coût) |
| Story | VF-06 |
| Rôles | Conseiller, gestion de contrats : **L** ; chef, gérant : **L (leurs sites)** |
| Route | `/planification/couts` |
| Maquette | [portable](../svg/07-cout-de-revient-portable.svg) |

![Coût de revient](../svg/07-cout-de-revient-portable.svg)

## Objet

Montrer le coût de chaque recette et de chaque portion **au site choisi**, puisque le fournisseur du site détermine le prix
des ingrédients, et classer les plats principaux par intervalle de coût.

## Contenu

- Filtres : site, date des prix en vigueur, type de plat ; « Recalculer » (après un changement de prix).
- Bandeau « Attention : n recettes ont des ingrédients sans prix » : leur coût est **partiel** (« ≥ 96,50 $ ») et n'entre
  dans aucun classement.
- Tableau : recette (lien vers la fiche), coût de la recette, portions, coût par portion, intervalle, ingrédients sans prix
  (pastilles nommant l'ingrédient, lien vers la denrée).
- Carte « Intervalles de coût » : bornes du tenant, lien « Modifier les bornes » (fiche 09, règles de composition).
- Le détail d'une recette (modale) décompose le coût par ingrédient, avec fournisseur et prix utilisés.

## États

Aucun fournisseur pour le site : « Aucun contrat d'approvisionnement ne dessert ce site. » Vide : « Aucune recette pour ce
type de plat. »

## Accessibilité propre

Le coût partiel s'écrit « au moins 96,50 $ » dans le nom accessible (le signe « ≥ » seul ne suffit pas). Montants alignés à
droite, chiffres tabulaires.

## Responsive

390 px : filtres empilés ; tableau réduit à recette, coût par portion et intervalle, le reste dans une ligne secondaire.

## Annotations

1. Coût partiel signalé : jamais un ingrédient compté à 0 $.
