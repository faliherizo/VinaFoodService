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

## Écarts de la livraison VF-09

Livrés avec [VF-09](../../stories/VF-09.md) ([ADR 0122](../../adr/0122-commandes-fournisseurs-besoins-a-la-lecture-commande-figee-validation-et-avis.md)).
Un écart suivi d'une story se referme avec elle ; les autres sont retenus.

- **États Confirmée, Reçue partiellement, Reçue, Annulée** : refermé par [VF-92](../../stories/VF-92.md)
  ([ADR 0206](../../adr/0206-cycle-de-vie-des-commandes-statut-derive-avenant-annulation-sort-des-envois.md)) : statut affiché
  dérivé (pastille et filtre de la liste, statut écrit au détail) ; la confirmation est consignée par une personne du client
  tant que l'espace fournisseur (VF-93) n'existe pas ; l'annulation exige un motif.
- **« Envoi en échec » et « Renvoyer »** : refermé par VF-92 : l'échec définitif de l'avis (courriel) ou de l'envoi par API
  est consigné sur la commande ; un bandeau l'annonce au détail, avec « Renvoyer » sur les seuls canaux en échec.
- **Canal d'envoi : portail, courriel, API** : le bandeau annonce le portail, ou le courriel **et** le portail ; l'API vient
  avec VF-28. Le canal se règle depuis la commande (« Régler le canal d'envoi de … », `approvisionnement.configurer`) : il est
  tenu par le module `approvisionnement`, pas par la fiche du partenaire (ADR 0122).
- **« Un changement crée un avenant tracé »** : refermé par VF-92 : « Établir un avenant » (quantités et motif), numéroté,
  historique lisible au détail ; le bon PDF porte « Avenant n » et son motif.
- **Indicateur « auteur »** : nommé « Préparée par » ; la soumission et la dernière décision sont écrites sous l'en-tête.
- **Colonne « commandé »** : un champ et un bouton « Enregistrer la quantité de … » par ligne (pas d'enregistrement à la
  sortie du champ, qui enverrait une requête par frappe de tabulation). La quantité proposée reste écrite sous le champ quand
  elle diffère. Les colonnes « à commander » et « besoin » sont en unité principale de la denrée ; « commandé » est en unités de
  commande du fournisseur, que nomme le format (sous la denrée).
- **Saisie sur tablette hors ligne** (« − », « + », file d'attente) : VF-15. En ligne, la tablette affiche la commande du
  portable (lignes en cartes sous 36 rem).
- **Liste : « Préparer une commande »** : la modale demande le site, les jours de menus couverts (1 à 31), la date de livraison,
  puis un fournisseur **sous contrat ce jour-là** ; un fournisseur sans contrat n'est pas proposé (le refus écrit de la maquette
  reste servi par l'API).
