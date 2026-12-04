# 12 — Commandes

| | |
|---|---|
| Exigences | EF-36 (préparer les commandes selon prévisions, menus, inventaire, en attente), EF-37 (bon de commande envoyé), EF-38 (saisie sur tablette hors ligne) |
| Stories | VF-09 (commandes, bon PDF, envoi), VF-15 (tablette) |
| Rôles | Chef : **E** ; conseiller : **V** ; gestion de contrats, gérant : **L** ; fournisseur : **L (les siennes), confirmer** (fiche 22) |
| Routes | `/approvisionnement/commandes`, `/approvisionnement/commandes/:id` |
| Maquettes | [préparation, portable](../svg/12-commande-preparation-portable.svg) · [saisie, tablette](../svg/12-commande-saisie-tablette.svg) |

![Préparation d'une commande](../svg/12-commande-preparation-portable.svg)

## Liste (sans maquette dédiée)

Tableau paginé : numéro, fournisseur, site, livraison prévue, montant, état (Brouillon, À valider, Envoyée, Confirmée,
Reçue partiellement, Reçue, Annulée) ; filtres site, fournisseur, état ; « Préparer une commande » (chef).

## Préparation et validation (portable)

- En-tête : numéro, pastille d'état, fournisseur, site, date de livraison ; commandes selon le rôle : conseiller « Valider et
  envoyer », « Retourner au chef » ; chef « Soumettre au conseiller ».
- Indicateurs : montant estimé, lignes, jours de menus couverts, auteur.
- Formule écrite : besoin = menus prévus × présences prévues − inventaire − commandes en attente (EF-36).
- Tableau : denrée, besoin des menus, inventaire, en attente, à commander, **commandé** (champ, arrondi à l'unité de commande
  du fournisseur), prix convenu. Une quantité modifiée garde la proposition à côté.
- Bandeau : canal d'envoi du fournisseur (portail, courriel, API) ; un bon validé ne se modifie plus, un changement crée un
  avenant tracé.

![Saisie d'une commande sur tablette](../svg/12-commande-saisie-tablette.svg)

## Saisie sur tablette (hors ligne)

Recherche de denrée ; une carte par ligne proposée avec « − », quantité, « + » (56 px) ; « Soumettre la commande au
conseiller ». Hors ligne, la commande est mise en file et soumise au retour du réseau (ADR 0102).

## États

Vide : « Aucune commande. Préparer une commande ». Envoi en échec : état « Envoi en échec », « Renvoyer » (boîte d'envoi,
ADR 0014). Fournisseur sans contrat pour le site : refus écrit.

## Accessibilité propre

Les champs « Commandé » ont un nom complet (« Quantité commandée, bœuf haché, en caisses de 10 kg ») ; les boutons « − » et
« + » ont un nom accessible (« Diminuer », « Augmenter ») et le changement est annoncé.

## Responsive

Portable à 390 px : lignes en cartes, indicateurs empilés, commandes de page pleine largeur.

## Annotations

- Portable : 1. Quantité commandée arrondie à l'unité de commande.
- Tablette : 1. Saisie hors ligne, soumise au retour du réseau.
