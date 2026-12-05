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
- Fournisseurs qui desservent le site à la date, sous les filtres (origine des prix).
- Bandeau « Attention : n recettes **de cette page** ont des ingrédients sans prix » : leur coût est **partiel** (« ≥ 96,50 $ »)
  et n'entre dans aucun classement. Le coût est calculé à la lecture : le bandeau ne compte que la page affichée.
- Tableau : recette (lien vers la fiche), coût de la recette, portions, coût par portion, intervalle, ingrédients sans prix
  (pastilles nommant l'ingrédient, lien vers la denrée).
- Carte « Intervalles de coût » : bornes du tenant ; « Modifier les bornes » (`cout.ecrire`) ouvre une modale de cet écran (type de
  plat, borne basse, borne haute, sous verrou de version) en attendant la fiche 09 (VF-08).
- Le détail d'une recette (modale) décompose le coût par ingrédient, avec fournisseur et prix utilisés.

## États

Aucun site choisi : « Choisissez un site pour calculer le coût de ses recettes. » Aucun fournisseur pour le site : « Aucun
contrat d'approvisionnement ne dessert ce site. » Vide : « Aucune recette pour ce type de plat. »

## Accessibilité propre

Le coût partiel s'écrit « au moins 96,50 $ » dans le nom accessible (le signe « ≥ » seul ne suffit pas). Montants alignés à
droite, chiffres tabulaires.

## Responsive

390 px : filtres empilés ; chaque recette devient une carte (tableau empilé, comme les prix et le bottin) où chaque valeur est
précédée de son libellé de colonne. Aucune colonne n'est masquée (WCAG 1.4.10) : coût, portions, coût par portion, intervalle,
ingrédients sans coût (liens vers la fiche denrée) et action « Détail ». Le détail s'empile de même, article, prix et coût
unitaire compris.

## Annotations

1. Coût partiel signalé : jamais un ingrédient compté à 0 $.
