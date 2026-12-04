# 17 — Contrôle des prix facturés, crédits et charges

| | |
|---|---|
| Exigences | EF-43 (contrôle hebdomadaire des prix facturés, crédit ou charge), EF-51 (demandes et émissions de crédits et charges) |
| Story | VF-21 |
| Rôles | Conseiller : **E, V** ; gestion de contrats : **L** ; fournisseur : **L (les siens)**, fiche 22 |
| Route | `/finances/prix-factures` |
| Maquette | [portable](../svg/17-controle-prix-factures-portable.svg) |

![Contrôle des prix facturés](../svg/17-controle-prix-factures-portable.svg)

## Objet

Chaque semaine, comparer chaque ligne de facture au prix convenu du contrat d'approvisionnement et aux quantités reçues, puis
demander un crédit (ou émettre une charge) pour chaque écart.

## Contenu

- Filtres : semaine, fournisseur, case « Écarts seulement » ; « Exporter ».
- Indicateurs : factures contrôlées, lignes en écart (avec le seuil du tenant), montant en écart.
- Tableau : facture, fournisseur, article, prix convenu, prix facturé, quantité, écart (signé), suite : « Demander un crédit »
  ou l'état (Crédit demandé, Crédit accordé, Sous le seuil, écart de quantité « Livré 20, facturé 40 »).
- « Demander un crédit » ouvre une modale : montant proposé (calculé), motif, pièce jointe ; la demande part au fournisseur
  et, s'il y a lieu, au connecteur financier (VF-27).

## États

Aucune facture reçue : « Aucune facture pour cette semaine. » Facture sans réception attestée : « Réception non attestée »,
contrôle suspendu.

## Accessibilité propre

Les écarts sont écrits avec leur signe et leur unité (« plus 48,00 $ ») ; la colonne « Suite » a un en-tête, ses boutons sont
nommés avec la facture et l'article.

## Responsive

390 px : une carte par ligne (facture et article, puis convenu, facturé, écart, puis l'action pleine largeur).

## Annotations

1. Chaque écart a une suite : crédit, charge ou justification sous le seuil.
