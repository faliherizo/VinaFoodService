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
