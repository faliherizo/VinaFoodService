# 05 — Prix fournisseurs et contrats d'approvisionnement

| | |
|---|---|
| Exigences | EF-09 (prix par denrée et par fournisseur, chargement automatisé), EF-10 (prix déterminé par le fournisseur du site), EF-43 (prix convenus au contrat) |
| Stories | VF-03 (prix, contrats, chargement de fichier, quarantaine), VF-28 (listes de prix par API) |
| Rôles | Conseiller : **E** ; gestion de contrats, administrateur : **L** ; chef : **L (prix du site)** ; fournisseur : **E (ses listes)**, fiche 22 |
| Route | `/approvisionnement/prix` |
| Maquette | [portable](../svg/05-prix-et-contrats-portable.svg) |

![Prix et contrats](../svg/05-prix-et-contrats-portable.svg)

## Objet

Tenir les prix par fournisseur et par période, sans jamais écraser un prix (ajout seul), et les contrats d'approvisionnement
qui fixent les prix convenus et les sites desservis.

## Contenu

- Onglets : **Listes de prix** · **Contrats d'approvisionnement** · **Quarantaine (n)**.
- Bandeau « Attention : n lignes en quarantaine » quand un chargement contient des variations hors seuil (seuil du tenant) ;
  lien « Examiner ».
- Carte « Charger une liste de prix » : fournisseur, date d'entrée en vigueur, fichier (gabarit CSV ou tableur), « Charger et
  contrôler ». Les listes par API arrivent par le connecteur (VF-28) et passent par le même contrôle.
- Tableau des listes : fournisseur, période d'application, source (fichier, API), nombre de lignes, état (Appliquée,
  Remplacée, n en quarantaine), « Consulter » ou « Examiner ». Paginé.
- Onglet « Contrats » (sans maquette dédiée) : fournisseur, numéro, période, sites desservis, nombre d'articles à prix convenu,
  état ; fiche du contrat avec ses lignes (article, prix convenu, unité, tolérance).
- Onglet « Quarantaine » : ligne par ligne, ancien prix, nouveau prix, variation, « Accepter » ou « Rejeter » (motif).

## États

Chargement en cours (traitement asynchrone, état « En contrôle » puis résultat annoncé). Fichier refusé : message qui cite la
ligne et la colonne fautives. Vide : « Aucune liste de prix. Charger une liste ».

## Accessibilité propre

Le champ fichier est un `input type="file"` libellé ; le résultat du contrôle est annoncé (`role="status"`) ; la variation
de prix est écrite avec son signe (« +27 % »), jamais par la seule couleur.

## Responsive

390 px : la carte de chargement passe sur une colonne, le bouton pleine largeur ; tableau en deux niveaux (fournisseur et
période, puis source, lignes, état).

## Annotations

1. Quarantaine : un prix suspect n'entre jamais dans un calcul de coût avant d'être examiné.

## Écarts de la livraison VF-03

Livrés avec [VF-03](../../stories/VF-03.md) ; un écart suivi d'une story se referme avec elle, les autres sont retenus.

- Chargement synchrone : le contrôle rend son résultat dans la réponse, sans état intermédiaire « En contrôle » ; pendant
  l'envoi, le bouton est désactivé et « Contrôle du fichier en cours… » est annoncé (`role="status"`).
- Fichier CSV seulement (`code_produit`, `prix`) : le tableur n'est pas accepté. Listes par API : VF-28.
- Seuil de variation du tenant affiché au-dessus de la carte de chargement, modifiable dans une modale (`tarification.ecrire`).
- Liste de prix et fiche de contrat : pages distinctes (`/approvisionnement/prix/listes/:id`,
  `/approvisionnement/prix/contrats/:id`) plutôt que des volets de l'écran. Le rapport ligne par ligne cite la colonne
  fautive, et l'examen « Accepter » ou « Rejeter » (motif en modale) se fait sur la page de la liste.
- Onglet « Quarantaine » : il présente les **listes** en examen ou rejetées, chacune avec « Examiner », et non les lignes
  elles-mêmes. Le compteur de l'onglet et du bandeau additionne les lignes en quarantaine et les listes rejetées.
- Filtre par fournisseur au-dessus des tableaux de listes ; filtre par statut sur la page d'une liste.
- Dates au format ISO (AAAA-MM-JJ), comme le reste de l'application.
- 390 px : chaque tableau s'empile en une carte par rangée, chaque valeur précédée du libellé de sa colonne, au lieu des deux
  niveaux prévus.
- Fiche du contrat : sans colonne « unité », le format de l'article en tient lieu.

## Périmètre de l'utilisateur (VF-03b)

Ajouté par [VF-03b](../../stories/VF-03b.md) ([ADR 0139](../../adr/0139-perimetre-de-la-tarification-fournisseur-et-sites.md)) ;
la maquette ne prévoyait que la conseillère du donneur d'ordre. Ce que l'écran propose suit le périmètre rendu par le serveur.

- Sous le titre, une phrase dit le périmètre : « Prix et contrats de tous les fournisseurs du tenant », « Vos listes de prix :
  chargez-les et suivez leur contrôle » (fournisseur), « Prix des fournisseurs de vos sites, et leurs contrats » (chef de site,
  prestataire).
- **Fournisseur** : onglets « Listes de prix » et « Quarantaine (n) » seulement (pas de contrats) ; seuil en lecture ; carte
  de chargement avec son fournisseur présélectionné ; ni « Accepter » ni « Rejeter » sur la page d'une liste.
- **Chef de site** : les trois onglets, sans carte de chargement, sans modification du seuil, sans « Nouveau contrat » ni
  « Nouveau prix convenu ».
- Tant que le périmètre n'est pas lu, aucun onglet n'est présenté ; une panne de cette lecture est annoncée (`role="alert"`).
