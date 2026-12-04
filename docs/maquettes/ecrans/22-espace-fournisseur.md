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
