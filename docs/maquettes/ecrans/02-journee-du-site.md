# 02 — Ma journée (chef cuisinier, tablette)

| | |
|---|---|
| Exigences | EF-25 (quantités recommandées), EF-64 (recommandation expliquée), EF-55 (présences prévues), EF-45 (surplus), EF-47 (alertes), EF-38 (tablette hors ligne) |
| Stories | VF-18, VF-13, VF-15 (données : VF-16, VF-14) |
| Rôles | Chef cuisinier : **L, ajuster** (prévisions), **E** (production, surplus, pertes) |
| Route | `/site/journee` (page d'accueil du chef) |
| Maquette | [tablette 768 px](../svg/02-journee-du-site-tablette.svg) |

![Ma journée, tablette hors ligne](../svg/02-journee-du-site-tablette.svg)

## Objet

L'écran de travail du chef pour le repas en cours : combien de personnes, combien produire de chaque mets, quoi utiliser en
priorité, puis enregistrer la production, les surplus et les pertes en fin de service.

## Contenu

- Bandeau d'état de connexion (hors ligne, 3 saisies en attente, date des données du site).
- Onglets des **types de repas du tenant** (ici déjeuner, dîner, souper, collation de nuit).
- Carte « Présences prévues au dîner : 148 » : intervalle, réel du repas précédent, résumé des facteurs, lien « Pourquoi ce
  chiffre ? » (ouvre la modale des facteurs, fiche 11).
- Tableau « Production » : mets (recette, ustensile), recommandé, **à produire** (champ numérique), état (Prévu, Ajusté,
  Produit).
- Carte « À utiliser en priorité » : dates limites et surplus du site (EF-47, EF-45).
- Commandes : « Enregistrer la production du dîner » (principale), « Enregistrer un surplus », « Enregistrer une perte »,
  « Saisir les présences réelles », « Ouvrir la recette ».

## Actions et règles

- Modifier une quantité à produire marque la ligne « Ajusté » et **demande un motif** si l'écart dépasse le seuil du tenant
  (EF-27, EF-63) ; l'écart recommandé / réalisé alimente la correction suivante (ADR 0104).
- « Enregistrer la production » crée une commande locale idempotente (ADR 0102) ; la confirmation « Production du dîner
  enregistrée, en attente de synchronisation » est annoncée (`aria-live`).
- « Ouvrir la recette » mène à la recette en cuisine, mise à l'échelle sur la quantité saisie (fiche 06).

## États

Hors ligne (bandeau attention), en ligne (succès), synchronisation en cours (info), conflit (erreur, renvoi à la fiche 16).
Données du site expirées : l'écran passe en lecture seule et demande une reconnexion. Aucun menu publié pour le repas : « Le
menu de ce repas n'est pas encore publié. »

## Accessibilité propre

Cibles de 56 px ; champs numériques `inputmode="decimal"` avec l'unité dans le nom accessible (« À produire, Pâté chinois, en
portions ») ; l'état de chaque ligne est écrit.

## Responsive

768 px : gabarit de référence. 390 px : tableau en cartes (une carte par mets). 1280 px et plus : barre latérale ouverte,
production et « À utiliser en priorité » côte à côte.

## Annotations

1. Présences prévues et facteurs (EF-55, EF-64).
2. Recommandé contre ajusté : l'ajustement est tracé.
3. Commandes de fin de service, pleine largeur, 56 px.

## Écarts de la livraison VF-13

Livrés avec [VF-13](../../stories/VF-13.md) ; chaque écart se referme avec la story nommée.

- Carte « Présences prévues » et colonne « Recommandé » : absentes jusqu'à VF-18 (quantités recommandées). D'ici là, le
  tableau compte les colonnes **Planifiée**, **Produite** et **Servie** (en portions), qui portent EF-45 ; l'écart planifié /
  produit au-delà du seuil du tenant demande le motif (EF-27, EF-63) et l'état écrit « ajusté » le signale.
- Bandeau d'état de connexion, file locale et message « en attente de synchronisation » : VF-15 (tablette hors ligne,
  ADR 0102). L'enregistrement est aujourd'hui en ligne, un envoi par repas ; la confirmation est annoncée (`role="status"`).
- « À utiliser en priorité » ne liste que les surplus du site ; les dates limites des lots en stock (EF-47) viennent avec
  VF-11 et VF-14.
- « Saisir les présences réelles » mène à l'écran des prévisions (fiche 11), qui porte cette saisie ; affiché seulement avec la
  permission de lire les prévisions.
- Commande « Paramètres » ajoutée (permission `production.parametrer`) : seuil d'écart et durée de conservation des surplus
  sont des données du tenant (ADR 0005), il leur faut un écran.
- Choix du site et du jour en tête d'écran : le chef d'un site unique le retrouve présélectionné par l'adresse
  (`?siteId=…&jour=…&repas=…`), qui garde aussi le repas actif.
- « Ajouter un mets » (bottin paginé) : un mets non planifié peut être produit ; il se retire tant qu'il n'est pas enregistré.
- Aucun menu publié pour le repas : le message devient « Aucun mets n'est encore planifié pour ce repas. » tant que la
  planification ne vient pas des menus publiés (VF-18).

## Écarts de la livraison VF-18

Livrés avec [VF-18](../../stories/VF-18.md) ; ils referment les deux premiers écarts de VF-13.

- Carte « Présences prévues — dîner : 148 » : intervalle et repli des présences écrits ; **sans** réel du repas précédent ni
  résumé des facteurs des présences, et sans « Pourquoi ce chiffre ? » propre : les présences sont le premier facteur de chaque
  quantité et leur explication complète reste sur l'écran des prévisions (fiche 11). Repas non prévu : « aucune prévision » ;
  aucun menu approuvé : la carte le dit.
- Colonne **Recommandé** entre le mets et la planifiée : portions entières et « Pourquoi ce chiffre ? » (modale des facteurs de
  la quantité, dans l'ordre du calcul, comme la fiche 11). Elle n'apparaît qu'avec la permission de lire les prévisions ; un
  échec de lecture s'annonce sans empêcher la saisie.
- Commande **« Pré-remplir avec le recommandé »** : ajoute les mets du menu approuvé absents et remplit les planifiées vides,
  sans jamais écraser une quantité saisie ; rien n'est enregistré avant « Enregistrer la production ». La colonne « à produire »
  de la maquette reste la **Planifiée** de VF-13 ; l'état « Ajusté » et le motif suivent toujours l'écart planifié / produit
  (EF-27).
- Les mets planifiés hors menu sont joints à la demande (au plus 30) : ils reçoivent aussi leur recommandé.
