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

1. Graphique doublé de valeurs. 2. Attribution des variations (EF-16) : décomposition séquentielle recettes → ingrédients →
prix, fixée par l'[ADR 0128](../../adr/0128-rapports-de-couts-calcules-a-la-lecture-attribution-sequentielle.md) ; le bloc
« Facteurs » publie la méthode, les jours de référence et les lacunes.

## Écarts de la livraison VF-24

Livrés avec [VF-24](../../stories/VF-24.md) ; chaque écart se referme avec la story ou le point ouvert nommé.

- **Rapports offerts** : « Coût des portions servies » et « Valeur des pertes » seulement. Coût par repas ou par convive
  (présences de la prévision) et achats (commandes VF-09) restent des points ouverts de VF-24.
- **Périodes** : saisies par un champ date (le jour choisi désigne la période qui le contient selon la périodicité) plutôt que
  par un champ mois — la périodicité peut être quotidienne, hebdomadaire, trimestrielle ou annuelle.
- **Champ « Site »** ajouté : restreint le rapport à un site de la portée.
- **Graphique** : compare le **coût par portion** des lignes (le tableau compare les totaux) ; sous-titre « moyenne de
  l'ensemble du rapport » plutôt que « de l'organisation », la portée pouvant être restreinte. Les valeurs sont écrites et un
  tableau équivalent l'accompagne.
- **Colonnes variables** : sans période B, ni écart ni attribution ; pour les pertes, comparaison sans attribution (valeurs
  figées à l'écriture).
- **Section « Évolution »** ajoutée (EF-15) : 2 à 12 périodes, 6 par défaut, en graphique doublé d'un tableau.
- **Bloc « Facteurs »** ajouté (ADR 0104) : méthode, jours de référence des coûts, mets sans coût, pertes sans valeur.
- **Pagination** du tableau ; le total couvre le rapport entier.
- **Exports** : boutons affichés une fois le rapport produit ; export **synchrone** (« Export en préparation… » annoncé) au lieu
  du traitement asynchrone avec lien de téléchargement — rapport borné (ADR 0128).
- **390 px** : le tableau d'attribution devient une liste de cartes au lieu d'une région défilante (une région défilante
  focalisable enfreint la règle ESLint `no-noninteractive-tabindex` du dépôt).
- **Navigation** : nouveau groupe « Finances » ; « Prix facturés » et « Budgets » n'existent pas encore.

## Écarts de la livraison VF-51

- **Rapports ajoutés** à la liste « Rapport » : « Achats reçus », « Valeur de l'inventaire », « Coût par convive »
  ([VF-51](../../stories/VF-51.md), [ADR 0179](../../adr/0179-rapports-comptables-par-registre-et-presences-prevues.md)).
- **« Consolider par »** n'offre que les axes du rapport choisi : « Fournisseur » et « Famille d'aliments » pour les achats ;
  site, prestataire et organisation seulement pour la valeur de l'inventaire et le coût par convive.
- **Colonnes** : achats et valeur de l'inventaire en montant seul (ni portions, ni coût unitaire, ni écart à la moyenne) ; coût
  par convive en « Présences » et « Coût par convive ». Le graphique compare le montant (achats, valeur) ou le coût par convive.
- **Facteurs** : méthode de chaque rapport, jours de référence de la valeur ; pour le coût par convive, nombre de jours de site
  comptés en présences prévues (coûts marqués « ≥ »).

## Écarts de la livraison VF-98

- **« Consolider par »** offre, pour les pertes valorisées seulement, « Cause de perte » et « Catégorie de perte » : deux
  référentiels du tenant publiés par la production ([VF-98](../../stories/VF-98.md),
  [ADR 0207](../../adr/0207-faits-des-rapports-attribues-au-prestataire-en-vigueur-a-leur-date.md)). Une perte dont la valeur
  n'a plus de libellé s'affiche « Sans cause » ou « Sans catégorie ». Le filtre par site et l'export suivent l'axe choisi.
- **Prestataire à la date du fait** : consolidé par prestataire, ou lu par la personne d'un prestataire, chaque jour va au
  prestataire qui desservait le site ce jour-là. Les facteurs ajoutent alors « Tranches de prestataire : n » (absent quand la
  période n'est pas découpée) ; l'export porte la même ligne.
- Aucun nouvel élément interactif : les cibles, la mise en page aux quatre largeurs et le parcours au clavier sont ceux de VF-24.
