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
  la catégorie et ses substituts ; la substitution recalcule coût et nutrition sans créer de recette. Un gabarit porte la
  pastille « Gabarit ». Sous le nom de la ligne, une liste « Composante de la ligne n » propose la denrée prévue d'abord, puis
  ses substituts, chacun avec sa quantité de base. La variante lue est annoncée, et « Revenir à la recette prévue » la quitte.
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

## Écarts de la livraison VF-04

Livrés avec [VF-04](../../stories/VF-04.md). Un écart suivi d'une story se referme avec elle ; les autres sont retenus.

- **Photographies** (EF-07) : écart refermé par [VF-04b](../../stories/VF-04b.md) (voir « Écarts de la livraison VF-04b »).
- **Coût** (EF-08) : écart refermé par [VF-88](../../stories/VF-88.md) (voir « Écarts de la livraison VF-88 »).
- **Composante substituable** (EF-02) : écart refermé par [VF-05](../../stories/VF-05.md) (voir « Écarts de la livraison VF-05 »).
- **« Imprimer »** : écart refermé par [VF-04b](../../stories/VF-04b.md).
- **Recette en cuisine sur la tablette** (`/planification/recettes/:id/cuisine`, hors ligne, cases « Préparé ») : reportée à
  VF-15, avec la PWA et le téléchargement du cycle.
- **Brouillon modifié dans une page dédiée** (`/planification/recettes/:id/brouillon`) plutôt que sur la fiche. Le contenu
  complet (portions, pertes, ingrédients, étapes, cuisson, maintien, ustensiles) est un long formulaire qui est remplacé d'un
  bloc (`If-Match`). La fiche reste une lecture.
- **Historique** : la fiche le présente en liste de versions dans la colonne de droite plutôt que derrière une commande. Les
  versions vont de la plus récente à la plus ancienne. Chaque version s'ouvre par `?version=n`, la version affichée porte
  `aria-current`, et chaque ligne écrit ses jalons (créée, activée, remplacée).
- **Commandes de la fiche** :
  - « Nouvelle version » ouvre un brouillon copié de la version active, puis mène à sa page.
  - Quand un brouillon est ouvert, « Modifier le brouillon » le remplace.
  - **« Activer le brouillon »** est une commande explicite qui remplace « Examiner la proposition ». Elle exige la permission
    d'approuver. Sa modale de confirmation nomme la version qui sera remplacée et affiche les refus 409 et 422.
  - **« Modifier la fiche »** (nom du mets, type de plat) est ajoutée.
  - Sur une version remplacée, aucune commande n'est offerte.
- **Choix de la denrée** d'un ingrédient : une zone de recherche dépliée dans le flux de la ligne (bouton `aria-expanded`) plutôt
  qu'une modale. La recherche démarre dès deux caractères, et chaque résultat est un bouton « nom — code ». Le choix replie la
  zone et rend le focus au bouton. L'unité est limitée aux unités que la denrée sait convertir.
- **Mise à l'échelle appliquée par un bouton** (« Mettre à l'échelle ») et non à la frappe. Une saisie hors bornes
  (1 à 100 000) est refusée près du champ sans relire la version. Les quantités recalculées sont annoncées (`role="status"`).
- **Dates au format ISO** (AAAA-MM-JJ) dans le bandeau et l'historique, comme le reste de l'application.
- **Deux colonnes à partir de 1 200 px** seulement, au lieu de 1 024 px. Plus étroit, la fiche tient en une colonne où les
  allergènes calculés passent avant les ingrédients. À 390 px, le tableau des ingrédients garde deux colonnes, et la quantité de
  base et l'unité principale passent dans une ligne secondaire. Le bottin s'empile en une carte par rangée.
- **Ingrédients** : une colonne « en unité principale » s'ajoute ; une conversion disparue depuis la saisie y est écrite
  « Conversion absente », jamais supposée.

## Écarts de la livraison VF-05

Livrés avec [VF-05](../../stories/VF-05.md).

- **Choix de la composante** : une liste déroulante sous le nom de l'ingrédient, plutôt qu'une ligne de texte qui énumère les
  substituts. Le choix relit la version : quantités mises à l'échelle et allergènes calculés suivent la variante. La recette
  ne change pas.
- **Coût et nutrition de la variante** : la nutrition est refermée par VF-05b ; le coût par [VF-88](../../stories/VF-88.md)
  (intervalle « Variable » d'un gabarit au bottin compris).
- **Substituts dans le brouillon** : un groupe « Substituts de l'ingrédient n » sous chaque ingrédient, avec recherche de la
  denrée, quantité, unité, « Retirer » et « Ajouter un substitut » (au plus 10).

## Écarts de la livraison VF-04b

Livrés avec [VF-04b](../../stories/VF-04b.md).

- **Position « Photo n sur N »** écrite entre « Photo précédente » et « Photo suivante », au lieu de points de pagination : la
  position n'est pas portée par un indicateur graphique seul (1.4.1).
- **Texte de remplacement en légende** sous la photographie ; « Modifier le texte » et « Retirer la photo » suivent la photo
  affichée.
- **Photographies de la recette**, et non d'une version : une nouvelle version garde l'album.
- **« Imprimer »** parmi les commandes de la recette, absent sur une version remplacée (aucune commande n'y est offerte). La page
  imprimée retire le bandeau, la navigation, les commandes et la mise à l'échelle, et garde la photographie affichée.
- **Ordre de la colonne** : « Photos » passe avant les allergènes calculés, à toute largeur ; sous 1 200 px elle vient juste
  après l'en-tête.

## Écarts de la livraison VF-05b

Livrés avec [VF-05b](../../stories/VF-05b.md).

- **Carte « Valeur nutritive »** dans la colonne de droite, après les allergènes calculés : un tableau « Par portion (recette de
  N portions) » avec trois colonnes (nutriment, quantité arrondie pour l'étiquette, % de la valeur quotidienne). La maquette ne
  plaçait pas la nutrition ; elle se lit à côté des allergènes, qui viennent eux aussi des ingrédients. Sous 1 200 px, elle
  suit les allergènes, avant le contenu de la recette, comme eux.
- **Libellés des nutriments** repris du catalogue (VF-02) : la fiche nomme et arrondit comme l'écran de la denrée.
- **Ce qui manque est écrit** : « Incomplet : manque … » sous la quantité d'un nutriment partiel, et une liste « Ingrédients non
  comptés » qui donne la cause de chaque exclusion (aucune valeur déclarée, ou pas de conversion en grammes). La couleur ne
  porte rien seule (1.4.1).
- **Unité « gramme » non désignée** : la carte le dit. Pour qui détient `recette.approuver`, elle offre « Désigner l'unité de
  masse », qui ouvre une modale `<dialog>` : liste des unités en vigueur, aide, verrou de version. La commande est retirée de la
  page imprimée.
- **Variante** : la carte suit la composante choisie, comme les quantités et les allergènes.

## Écarts de la livraison VF-88

Livrés avec [VF-88](../../stories/VF-88.md). Réservés à qui détient `cout.lire` ; un fournisseur n'en voit rien.

- **Site des coûts** : une liste « Site des coûts » au-dessus de la liste du bottin et en tête de la carte « Coût » de la fiche
  (la maquette parle du « site du sélecteur » sans le placer). Le site est porté dans l'adresse (`?site=`) : il suit le lien
  du bottin vers la fiche et survit aux filtres. Prix **du jour** : la date des prix reste à l'écran 07.
- **Bottin** : colonnes « Coût par portion » et « Intervalle » après les portions de base, seulement quand un site est choisi.
  Un gabarit affiche « Variable » et le coût de sa composition prévue. « Non disponible » pour une recette sans version
  active et pour un coût partiel ; le coût partiel écrit aussi son minimum (« au moins … ») et les ingrédients sans prix. Les
  coûts de la page se lisent en une requête.
- **Carte « Coût »** dans la colonne de droite, après la valeur nutritive : coût de la recette (portions de base), coût par
  portion, intervalle (« Variable (cette variante : …) » pour un gabarit), liste des ingrédients chiffrés avec leur fournisseur,
  ou la cause d'une ligne sans coût. Le **coût par ligne** est dans cette carte plutôt qu'en quatrième colonne du tableau des
  ingrédients : le tableau garde sa largeur à 390 px (1.4.10).
- **Mise à l'échelle** : « Coût du lot (N portions) : … » sous le facteur ; un lot partiel est un minimum.
- **Devise** : les montants s'écrivent dans la devise de tenue du tenant (VF-44), au bottin, sur la fiche et à l'écran 07.
