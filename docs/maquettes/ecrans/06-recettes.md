# 06 — Bottin de recettes, fiche recette, recette en cuisine

| | |
|---|---|
| Exigences | EF-01 (une recette active par mets), EF-02 (gabarits, composantes substituables), EF-03 (recette complète, allergènes), EF-04 (portions, rendement), EF-05 (mise à l'échelle), EF-06 (ustensiles), EF-07 (photos), EF-08 (coût par portion) |
| Stories | VF-04 (bottin), VF-05 (gabarits), VF-06 (coût) |
| Rôles | Conseiller : **E, V** ; chef : **L, proposer** ; gestion de contrats, gérant, administrateur : **L** |
| Routes | `/planification/recettes`, `/planification/recettes/:id`, `/planification/recettes/:id/cuisine` |
| Maquettes | [bottin](../svg/06-bottin-recettes-portable.svg) · [fiche](../svg/06-fiche-recette-portable.svg) · [tablette, en cuisine](../svg/06-recette-en-cuisine-tablette.svg) |

![Bottin de recettes](../svg/06-bottin-recettes-portable.svg)

## Bottin

- Filtres : mets, type de plat, allergène exclu, état (listes du tenant).
- Colonnes : mets (lien), version active, type de plat, portions de base, coût par portion (au site du sélecteur), intervalle
  de coût (Moins cher, Neutre, Plus cher ; Variable pour un gabarit), allergènes, état (Active, Brouillon, vN proposée).
- « Nouvelle recette » refuse un second mets actif de même nom (EF-01) : le message propose d'ouvrir la recette existante
  pour en créer une version.

![Fiche recette](../svg/06-fiche-recette-portable.svg)

## Fiche recette

- En-tête : nom et version, pastille d'état, type ; commandes « Nouvelle version » (principale), « Historique »,
  « Imprimer ».
- **Mise à l'échelle** (EF-05) : portions à produire, facteur, coût du lot ; le tableau des ingrédients recalcule les
  quantités et convertit les unités (ADR 0103).
- **Ingrédients** : ingrédient, quantité de base, quantité à produire, coût. Une **composante substituable** (EF-02) affiche
  la catégorie et ses substituts ; la substitution recalcule coût et nutrition sans créer de recette.
- **Préparation** : étapes numérotées, cuisson, **maintien de la qualité** (EF-03).
- Colonne de droite : photos (EF-07, texte de remplacement obligatoire, navigation par boutons), allergènes **calculés** à
  partir des ingrédients (non modifiables), portion et **ustensile** de service (EF-06), coût par portion et intervalle,
  proposition d'un chef en attente (« Examiner la proposition »).
- Le chef « propose » une version (brouillon soumis) ; le conseiller l'approuve, et elle devient la seule active.

![Recette en cuisine](../svg/06-recette-en-cuisine-tablette.svg)

## Recette en cuisine (tablette, hors ligne)

Lecture en grand pour le lot à produire : « − 10 portions », « + 10 portions », « Revenir à 148 » ; ingrédients à cocher
(« Préparé ») ; étapes à cocher ; consigne de maintien en gras. Disponible hors ligne pour les recettes du cycle téléchargé.
Les cases cochées sont un aide-mémoire local, non synchronisé.

## États

Recette sans prix pour un ingrédient : coût marqué « partiel » (fiche 07). Version archivée : bandeau « Version 2,
remplacée le … » et lecture seule. Photo absente : cadre « Aucune photo » et commande « Ajouter une photo » (conseiller).

## Accessibilité propre

Le tableau des ingrédients a un `caption` qui dit le facteur (« Ingrédients pour 148 portions, facteur 2,96 ») ; la quantité
recalculée est annoncée après modification des portions ; les photos ont un texte de remplacement saisi par le conseiller.

## Responsive

Fiche à 390 px : photo et allergènes passent sous l'en-tête, avant les ingrédients ; tableau en deux colonnes (ingrédient,
quantité à produire), le reste dans une ligne secondaire. 768 px : une colonne.

## Annotations

- Bottin : 1. L'état dit l'unicité (une seule « Active » par mets) et les propositions en attente. 2. Un gabarit a un coût
  variable selon les substituts.
- Fiche : 1. Mise à l'échelle et coût du lot. 2. Composante substituable (EF-02).
- Tablette : 1. Portions modifiables par pas de 10, sans clavier.
