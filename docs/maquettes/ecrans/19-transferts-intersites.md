# 19 — Transactions intersites

| | |
|---|---|
| Exigence | EF-54 (transferts de denrées, production centralisée, charges internes) |
| Story | VF-23 |
| Rôles | Chef : **E** ; conseiller : **V** ; gestion de contrats, gérant : **L** |
| Route | `/site/transferts` |
| Maquette | [portable](../svg/19-transferts-intersites-portable.svg) |

![Transactions intersites](../svg/19-transferts-intersites-portable.svg)

## Contenu

- Le site de travail vient du sélecteur du bandeau (ici la cuisine centrale).
- Onglets : **Envoyés** · **Reçus** · **À approuver (n)** (conseiller).
- Tableau : transfert, site destinataire, contenu (nature : transfert de denrées ou production centralisée ; objet et
  quantité), valeur, charge interne, état (Brouillon, À approuver, En transit, Reçu, Refusé).
- « Nouveau transfert » (modale) : nature, site destinataire (sites de la portée), lignes (denrée ou mets, quantité, lot),
  valeur calculée.
- Bandeau d'information : seuil d'approbation du tenant ; la réception par le site bénéficiaire confirme les quantités et
  déclenche la charge interne.

## États

Vide : « Aucun transfert envoyé. » Écart à la réception : le site bénéficiaire saisit la quantité reçue et un motif ; l'écart
est porté au transfert.

## Accessibilité propre

Contenu en deux niveaux lu dans l'ordre (nature, puis objet) ; état écrit.

## Responsive

390 px : cartes par transfert ; commande « Nouveau transfert » pleine largeur sous le titre.

## Annotations

1. Approbation au-delà du seuil du tenant.
