# 15 — Registres : congélation, surplus, pertes (tablette)

| | |
|---|---|
| Exigences | EF-44 (registre de congélation), EF-45 (registre des surplus et du réemploi), EF-46 (registre des pertes par catégories), EF-48 (réemploi proposé), EF-50 (causes des pertes) |
| Stories | VF-12 (congélation), VF-13 (surplus, pertes, causes), VF-15 (tablette) |
| Rôles | Chef : **E** ; conseiller, gestion de contrats, gérant : **L** |
| Route | `/site/registres` (onglet dans l'adresse : `?registre=pertes`) |
| Maquettes | [congélation](../svg/15-registre-congelation-tablette.svg) · [surplus](../svg/15-registre-surplus-tablette.svg) · [pertes](../svg/15-registre-pertes-tablette.svg) |

## Gabarit commun

Bandeau d'état de connexion ; onglets **Congélation**, **Surplus**, **Pertes** ; formulaire en deux colonnes (champs de
56 px) ; bouton principal pleine largeur ; tableau des saisies du jour avec leur état de synchronisation. Toutes les listes
(catégories, causes, durées de conservation, lieux) sont des **données du tenant**.

![Registre de congélation](../svg/15-registre-congelation-tablette.svg)

### Congélation (EF-44)

Produit, quantité, date de congélation, durée de conservation (référentiel), emplacement ; **date limite d'utilisation
calculée** (non saisie). Tableau « Au congélateur » : produit, quantité, emplacement, utiliser avant (avec « Utiliser en
priorité » quand l'échéance approche).

![Registre des surplus](../svg/15-registre-surplus-tablette.svg)

### Surplus et réemploi (EF-45, EF-48)

Mets, quantité, conservation, date limite, lieu. Tableau « Surplus disponibles » avec le **réemploi proposé** (menu et repas,
état : proposé, accepté par le conseiller) ou « Aucun réemploi trouvé » et la suite conseillée (congeler avant…).

![Registre des pertes](../svg/15-registre-pertes-tablette.svg)

### Pertes (EF-46, EF-50)

Denrée ou mets, quantité, **catégorie** (préparation, production, service, inventaire, péremption, retours de cabarets…) et
**cause** (erreur de prévision, surproduction, rotation, péremption, refus, commande, qualité…), lieu, commentaire. Tableau
« Pertes du jour » : heure, objet, quantité, cause, état (En attente, Synchronisée).

## États

Hors ligne : enregistrement local, état « En attente ». Quantité incohérente (perte supérieure à la production du repas) :
« Attention : la perte dépasse la production enregistrée (60 portions). Confirmer ? » (EF-63).

## Accessibilité propre

Onglets `tablist` ; confirmation d'enregistrement annoncée (« Perte enregistrée, en attente de synchronisation ») ; la date
limite calculée est en lecture seule (`output`), pas un champ désactivé.

## Responsive

390 px : formulaire sur une colonne, tableau en cartes. 1280 px : formulaire à gauche, liste du jour à droite.

## Annotations

1. Une saisie, un enregistrement local idempotent (ADR 0102).

## Écarts de la livraison VF-13

Livrés avec [VF-13](../../stories/VF-13.md) ; chaque écart se referme avec la story nommée.

- Onglet **Congélation** affiché mais indisponible (`aria-disabled`, sauté par les flèches) avec la mention écrite « Le
  registre de congélation n'est pas encore offert. » : **refermé par VF-12** (indisponible seulement sans `inventaire.lire`).
- Bandeau d'état de connexion et colonne d'état de synchronisation (En attente, Synchronisée) : VF-15. L'enregistrement est
  en ligne ; la confirmation « Surplus enregistré. » / « Perte enregistrée. » est annoncée (`role="status"`).
- Surplus : la **conservation** n'est pas un champ ; elle découle du type du lieu de stockage choisi (aide du champ). La date
  limite est facultative ; sans date, la limite par défaut calculée par la durée de conservation du tenant est montrée en
  `output`. La quantité d'un mets est en **portions** (les unités kg / L valent pour les denrées).
- Réemploi : la colonne affiche « Aucun réemploi proposé » jusqu'à VF-19 (proposition de réemploi et acceptation par le
  conseiller, EF-48).
- Pertes : le tableau ajoute la catégorie et la **valeur** de la perte (« au moins … » quand un prix manque) ; une perte se
  corrige par une **nouvelle écriture motivée** (commande « Corriger : … », modale), jamais par modification. Le registre
  reste en ajout seul.
- Choix du site et du jour en tête d'écran, partagé avec la fiche 02 ; l'adresse garde le registre, le site, le jour et le
  repas (`?registre=pertes&siteId=…&jour=…&repas=…`), ce qui permet les liens de fin de service de « Ma journée ».

## Écarts de la livraison VF-19

Livrés avec [VF-19](../../stories/VF-19.md) (réemploi des surplus, EF-48 ; ADR 0144).

- La colonne « Réemploi » du tableau des surplus lit les propositions du menu : « Réemploi proposé » (date et repas), « Réemploi
  accepté » (date et repas, en plus de la maquette), « Réemploi refusé » ou « Aucun réemploi trouvé — congeler avant le … ».
  L'écart de VF-13 (« Aucun réemploi proposé ») est **refermé**.
- Le réemploi du menu n'est lu qu'avec `menu.lire` ; sans elle (ou si la lecture échoue), la colonne garde l'état tenu par la
  production.
- L'acceptation se fait sur la page des recommandations (fiche 10), pas depuis le registre.

## Écarts de la livraison VF-12

Livrés avec [VF-12](../../stories/VF-12.md) (EF-44 ; ADR 0133).

- **Produit** : choix écrit entre « Surplus de production (en portions) » — un surplus utilisable du site, congelé par un geste
  explicite du chef — et « Denrée de l'inventaire » — une denrée, son lot (ou le stock hors lot) et son unité. La maquette ne
  montre qu'un champ « Produit » libre.
- **Durée de conservation** : seules les valeurs en vigueur du catalogue désigné pour `inventaire.durees-conservation` dont le
  code est une durée ISO 8601 lisible (`P14D`, `P3M`) sont proposées ; la **date limite calculée** est montrée en `output`
  (« choisir le jour et la durée » tant qu'elle ne peut l'être) et recalculée par le serveur.
- **Emplacement** : lieu de stockage du site (port publié d'organisation) et précision facultative (« tablette 3 »).
- **Tableau « Au congélateur »** : ajoute la colonne « Inscrit par » et la case « Tout le registre, produits sortis compris » ;
  « Utiliser en priorité » ou « Date limite dépassée » sont écrits. Un surplus en sort par « Sortir des portions : … »
  (modale, retrait en ajout seul) ; une denrée sort par les mouvements de l'inventaire (mention écrite), jamais par le registre.
- Bandeau de connexion et enregistrement hors ligne : VF-15 ; l'écran est en ligne, cibles de 56 px pour la tablette.
