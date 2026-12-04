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
