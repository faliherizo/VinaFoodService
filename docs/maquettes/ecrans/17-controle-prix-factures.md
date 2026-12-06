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

## Écarts à VF-21 (justifiés)

- **Demandes dans un onglet** « Demandes », à côté de « Lignes contrôlées » : le cycle d'une demande (émise, acceptée, refusée,
  réglée) dure plus d'une semaine ; une liste propre, filtrable par état, la suit sans recharger le contrôle de la semaine.
- **Boutons « Saisir une facture » et « Paramètres de contrôle »** ajoutés : la maquette supposait les factures déjà présentes et
  la tolérance déjà fixée ; aucune autre story ne les crée (le chargement automatisé viendra avec VF-27).
- **Source du prix affichée** (contrat ou liste de prix) à côté du prix convenu : un article sans prix au contrat est comparé au
  prix de la liste en vigueur à la livraison, et l'écart doit dire lequel (ADR 0104, ADR 0147).
- **Pas d'export CSV ni de pièce jointe** : ni l'un ni l'autre n'est exigé par EF-43 ; le stockage de fichiers et l'export sont
  reportés (suite de VF-21) plutôt que livrés à moitié.
- **Brouillon puis émission**, au lieu d'une demande qui « part » à la création : le double contrôle au-delà du seuil exige
  qu'une autre personne émette la demande préparée (ADR 0148) ; la modale « Demande » porte l'émission, la réponse du
  fournisseur et le règlement.
- **Demande de charge** proposée comme suite d'une sous-facturation, au même titre que le crédit (EF-43).
- **Semaine saisie au format ISO `AAAA-Wss`**, avec « Semaine précédente » et « Semaine suivante » : la période contrôlée est la
  semaine ISO de la date de facture ; la semaine se garde dans l'adresse.
- **Quantités sans unité** : la facture compte en unités de commande (caisses, formats du fournisseur), que le contrôle ne
  convertit pas ; afficher une unité de mesure serait trompeur.
- **Sous-titre « Montant en écart »** de l'indicateur : somme des valeurs absolues des écarts retenus, crédits et charges
  confondus, pour que deux écarts de signes opposés ne s'annulent pas.
