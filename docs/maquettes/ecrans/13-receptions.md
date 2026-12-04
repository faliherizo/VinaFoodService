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
