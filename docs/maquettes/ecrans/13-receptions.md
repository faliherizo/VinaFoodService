# 13 — Réception, retours et attestation (tablette)

| | |
|---|---|
| Exigences | EF-39 (réception, qualité), EF-40 (retours, attestation, remboursement), EF-41 (bon de livraison contre commande), EF-42 (mise en inventaire), EF-38 (hors ligne) |
| Stories | VF-10 (réception), VF-15 (tablette) |
| Rôles | Chef : **E** ; conseiller : **L, V** (retours et remboursements) ; gestion de contrats, gérant : **L** ; fournisseur : **L (les siennes)** |
| Routes | `/approvisionnement/receptions`, `/approvisionnement/receptions/:commande` |
| Maquette | [tablette](../svg/13-reception-tablette.svg) |

![Réception sur tablette](../svg/13-reception-tablette.svg)

## Objet

Vérifier au quai, article par article, ce qui est livré contre ce qui est commandé, refuser ce qui n'est pas conforme,
attester la réception et mettre en inventaire ce qui est accepté, même sans réseau.

## Parcours en quatre étapes

1. **Bon de livraison** : numéro du bon, date, livreur ; écart global annoncé (articles manquants, en trop).
2. **Articles** (maquette) : « Article 3 sur 12 » ; carte de l'article (commandé, prix convenu) ; quantité livrée, date de
   péremption (lot), lieu de stockage ; qualité « Conforme » / « Non conforme » ; si non conforme : motif (référentiel du
   tenant : erreur, qualité, substitution inadéquate, péremption) et quantité retournée, photo facultative. Carte de
   **substitution** : accepter, ou refuser et retourner.
3. **Retours** : récapitulatif des retours et du montant de remboursement demandé (pas de remplacement : livraison aux deux
   semaines).
4. **Attestation** : récapitulatif accepté / retourné, case « J'atteste la réception de cette commande », « Attester la
   réception ». L'attestation met en inventaire les articles acceptés (EF-42) et crée la demande de remboursement.

Commandes : « Article précédent », « Article suivant » (principale), « Enregistrer et terminer plus tard ».

## États

Hors ligne : tout le parcours fonctionne ; l'attestation est mise en file. Conflit (la commande a été annulée entre-temps) :
présenté dans la file de synchronisation (fiche 16). Livraison sans commande : refusée avec « Aucune commande ouverte pour ce
fournisseur ; prévenir le conseiller ».

## Accessibilité propre

Les étapes forment une liste ordonnée avec `aria-current="step"` ; les boutons radio sont groupés dans un `fieldset` avec
`legend` (« Qualité de l'article Saumon frais ») ; un champ obligatoire manquant renvoie à l'article fautif.

## Responsive

768 px : gabarit de référence. 390 px : étapes réduites à « Étape 2 sur 4 : Articles » ; champs sur une colonne.
1280 px : liste des articles à gauche, article courant à droite.

## Annotations

1. Parcours en quatre étapes, reprenable.
2. Non-conformité : motif et quantité retournée obligatoires.

## Écarts de la livraison VF-10

Livrés avec [VF-10](../../stories/VF-10.md) ([ADR 0130](../../adr/0130-reception-des-commandes-attestation-et-entree-en-inventaire.md)).
Un écart suivi d'une story se referme avec elle ; les autres sont retenus.

- **Lot, lieu de stockage** : non livrés (VF-12). La date de péremption est saisie par article et transportée vers l'inventaire.
- **Photo de la non-conformité** et **livreur** : non livrés (le nom du livreur est un renseignement personnel sans usage établi).
- **Hors ligne** (file, conflit présenté dans la fiche 16) : VF-15 ; la tablette fonctionne en ligne.
- **Qualité** : « Conforme » / « Non conforme » et un motif tiré du catalogue que le tenant désigne
  (`approvisionnement.motifs-retour`), plutôt qu'un état de qualité distinct.
- **Enregistrement** : chaque constat est enregistré à l'unité sur la version de la réception ; « Enregistrer et terminer plus
  tard » devient un lien vers la liste (rien n'est en suspens). « Article précédent / suivant » est remplacé par un bouton
  « Constater {denrée} » par article, qui ouvre la modale `<dialog>` du constat ; la carte résume le dernier constat.
- **Substitution** : une case, la description, un prix facultatif, et la décision « Accepter » ou « Refuser et retourner » ; un
  refus exige le retour de toute la quantité livrée (message annoncé).
- **Écart au bon** : résumé à l'étape du bon (articles manquants, en trop) et écart par article.
- **Retours** : tableau avec le total « Remboursement demandé » ; après l'attestation, le numéro `R-AAAA-NNNN` et le jour
  d'émission de la demande.
- **Livraison sans commande** : non applicable (on ne reçoit qu'une commande envoyée ; la liste ne montre que celles-là).

## Ajout VF-53 — avis de livraison du fournisseur

Livré avec [VF-53](../../stories/VF-53.md) ([ADR 0158, complément](../../adr/0158-avis-de-livraison-entrants-signes-compares-et-offerts-a-la-reception.md)).
La maquette ne prévoyait pas d'avis ; il s'ajoute sans changer le parcours.

- **Résumé de l'avis** (section « Avis de livraison du fournisseur », sous l'en-tête de la réception, tant qu'elle n'est pas
  attestée) : numéro, réception, livraison prévue, nombre d'écarts à la commande et liste des lignes annoncées non commandées
  (signalées, jamais ajoutées).
- **Carte d'article** : ce que l'avis annonce (quantité, lot, péremption) et le type d'écart, en texte, jamais par la seule couleur.
- **Modale du constat** d'un article non encore constaté : quantité, péremption et substitut pré-remplis, avec la mention
  « Proposé par l'avis du fournisseur {numéro} » et le lot annoncé ; la personne vérifie, corrige, puis enregistre. Un article
  déjà constaté reprend son dernier constat.
