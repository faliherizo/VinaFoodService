# 22 — Espace fournisseur

| | |
|---|---|
| Exigences | EF-37 (bon de commande reçu par le portail), EF-09 (listes de prix), EF-41 (avis de livraison), EF-43 (demandes de crédit) |
| Stories | VF-09, VF-03, VF-21, VF-28 |
| Rôles | Fournisseur : **L (ses commandes), confirmer** ; **E (ses listes de prix)** ; **L (ses articles, ses crédits)** |
| Routes | `/fournisseur/commandes`, `/fournisseur/articles`, `/fournisseur/prix`, `/fournisseur/credits` |
| Maquette | [portable](../svg/22-espace-fournisseur-portable.svg) |

![Espace fournisseur](../svg/22-espace-fournisseur-portable.svg)

## Objet

Donner au fournisseur, avec une **portée limitée à son organisation** (ADR 0101), ses bons de commande à confirmer, ses
listes de prix et les demandes de crédit qui le concernent.

## Contenu

- Pas de sélecteur de site ; navigation réduite à l'« Espace fournisseur ».
- Indicateurs : bons à confirmer, livraisons de la semaine, demandes de crédit ouvertes.
- Tableau « Bons de commande » : bon, site de livraison, livraison prévue, montant, état ; « Confirmer » (date de livraison
  confirmée, substitutions annoncées), « Voir le bon » (PDF).
- Carte « Mes listes de prix » : dernière liste appliquée, lignes en quarantaine, « Déposer une liste de prix », « Gabarit » ;
  état de l'échange par API.
- Carte « Demandes de crédit » : « Accepter le crédit », « Contester » (motif).

## États

Un bon, une facture ou un site d'un autre fournisseur est introuvable (404). Vide : « Aucun bon de commande en cours. »

## Accessibilité propre

Les boutons de ligne portent le numéro du bon (« Confirmer C-2026-0142 ») ; la confirmation passe par une modale qui récapitule
la date et les substitutions.

## Responsive

390 px : cartes par bon, commandes pleine largeur ; cartes du bas empilées.

## Annotations

1. Portée du fournisseur : ses articles, ses prix, ses commandes seulement.

## Écarts de la réalisation

- **VF-46 (ADR 0174)** : « Mes crédits et charges » est livré seul, sur sa route `/fournisseur/credits`, avant le reste de
  l'espace. La carte « Demandes de crédit » y devient une page : tableau des demandes émises au fournisseur (cartes à 390 px),
  filtre d'état (« Émise » par défaut), « Ouvrir », « Accepter » et « Refuser » — libellé retenu plutôt que « Contester », pour
  reprendre l'état « Refusée » de la demande. Le refus passe par une modale dont le motif est exigé. Les autres cartes et
  routes de l'espace restent à réaliser.
