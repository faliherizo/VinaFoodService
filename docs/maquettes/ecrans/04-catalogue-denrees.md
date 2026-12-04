# 04 — Catalogue des denrées et fiche denrée

| | |
|---|---|
| Exigences | EF-29 (catalogue centralisé), EF-30 (valeurs nutritives) ; prépare EF-03 (allergènes) et EF-09 (prix) |
| Story | VF-02 |
| Rôles | Conseiller : **E** ; gestion de contrats, chef, gérant, administrateur : **L** ; fournisseur : **L (ses articles)**, fiche 22 |
| Routes | `/approvisionnement/catalogue`, `/approvisionnement/catalogue/:id` |
| Maquettes | [liste](../svg/04-catalogue-portable.svg) · [fiche](../svg/04-fiche-denree-portable.svg) |

![Catalogue des denrées](../svg/04-catalogue-portable.svg)

## Liste

- Filtres : recherche (nom, code produit, code fournisseur), catégorie, allergène (listes du tenant), case « Sans prix
  seulement ». Filtrage côté serveur ; liste **paginée** (10 par page).
- Colonnes : code, denrée (lien vers la fiche), catégorie, unité principale, nombre de fournisseurs, prix courant (ou pastille
  « Sans prix »), allergènes.
- Commandes : « Nouvelle denrée » (modale), « Importer » (renvoie à la reprise des données, fiche 23).

![Fiche denrée](../svg/04-fiche-denree-portable.svg)

## Fiche denrée

- Onglets : **Général** (nom, catégorie, code, unité principale, état) · **Valeurs nutritives** (par 100 g ou par portion,
  base nord-américaine, % de la valeur quotidienne) · **Fournisseurs et articles** (article du fournisseur, format, unité de
  commande, prix courant, lien vers « Prix et contrats ») · **Conversions d'unités** (ex. 1 caisse = 12 × 1 kg ; ADR 0103).
- Carte « Allergènes et intolérances » (référentiel du tenant ; traces déclarées) ; carte « Source des valeurs » et lien vers
  les recettes qui emploient la denrée.
- Commandes « Modifier » (modale) et « Retirer du catalogue » (destructeur, confirmation ; refusé si une recette active
  emploie la denrée).

## États

Vide : « Aucune denrée ne correspond. Effacer les filtres ». Denrée sans prix : pastille « Sans prix » qui mène au coût de
revient partiel (fiche 07). Retrait refusé : message qui nomme les recettes concernées.

## Accessibilité propre

Le champ de recherche annonce le nombre de résultats (`aria-live`) ; les allergènes sont du texte, jamais un pictogramme seul.

## Responsive

390 px : code, catégorie et fournisseurs passent sous le nom ; filtres repliables (« Filtres (2) »). Fiche : onglets défilant
dans leur région, cartes empilées.

## Annotations

- Liste : 1. Filtres côté serveur, combinables. 2. Une denrée sans prix est signalée, jamais comptée à 0 $.
- Fiche : 1. Valeurs nutritives par 100 g ; les recettes recalculent leur valeur nutritive.

## Écarts de la livraison VF-02

Livrés avec [VF-02](../../stories/VF-02.md) ; chaque écart se referme avec la story nommée.

- Colonne « prix courant », pastille et case « Sans prix seulement », lien « Prix et contrats » : absents jusqu'à VF-03 (une
  colonne vide laisserait croire à une denrée gratuite, annotation 2).
- Commande « Importer » : absente jusqu'à VF-29.
- Lien « recettes qui emploient la denrée » et refus du retrait d'une denrée employée : VF-04.
- Filtres : élément `<details>` natif (repli « Filtres (n) »), ouvert par défaut aux grandes largeurs.
- Vue d'un fournisseur sur ses seuls articles : VF-09 ; d'ici là, le catalogue lui est fermé (403).
