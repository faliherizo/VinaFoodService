# ADR 0185 — Lots dans les transferts intersites, lot hérité au site bénéficiaire, annulation d'un transfert en transit

- **Statut :** Accepté · **Date :** 2026-12-20 · **Story :** [VF-58](../stories/VF-58.md) · **Exigences :** EF-54, EF-34, EF-39
- **S'appuie sur :** [ADR 0132](0132-lots-imputations-en-ajout-seul-premier-perime-premier-sorti.md) (lots en ajout seul, premier
  périmé premier sorti, lot sans valeur propre), [ADR 0134](0134-transfert-intersite-en-deux-temps-verrous-et-separation-des-taches.md) (jambes d'un
  transfert sous le verrou de leur seul site), [ADR 0124](0124-valorisation-de-l-inventaire-au-cout-moyen-pondere.md) (coût moyen
  pondéré), [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (version lue)

## Contexte

VF-23 a livré les transferts intersites sans lot : la sortie consommait les lots de l'émetteur par la politique premier périmé
(ADR 0132), mais le site bénéficiaire recevait la denrée **hors lot** — numéro du fournisseur, péremption et état de congélation
perdus. Un rappel de produits (VF-55, recherche des lots par numéro) ne retrouvait donc pas ce qui avait été transféré. L'émetteur
ne pouvait pas non plus choisir le lot à envoyer (p. ex. un lot à écouler vers un camp plus fréquenté). Enfin, un transfert en
transit ne pouvait être que compensé par un transfert inverse, qui crée une charge interne et brouille le suivi.

## Options

Pour la mémoire des lots d'un transfert :
1. **Relire les imputations** de la sortie au journal de l'inventaire à chaque réception ou retour.
2. **Parts de lots portées par la ligne du transfert** (`finance.lot_transfert`) : désignées à l'envoi, remplacées à l'expédition
   par les lots réellement sortis que l'inventaire rend, avec leur traçabilité.

Pour le lot au site bénéficiaire :
- (a) un lot neuf sans lien ; (b) **un lot hérité** — même numéro, péremption, jour de congélation —, enfant du lot d'origine.

Pour le coût : (i) coût propre à chaque lot ; (ii) **coût moyen pondéré** de la position, comme toute sortie.

Pour l'annulation : (α) transfert inverse ; (β) **état `ANNULE`** depuis « en transit », avec une jambe de **retour** à l'émetteur.

## Décision

**Option 2, lot (b), coût (ii), annulation (β).**
- La ligne d'un transfert de denrées porte des **parts de lots** (`LotTransfere`), dont la somme ne dépasse jamais sa quantité ; le
  reste voyage hors lot. À l'envoi, l'émetteur peut désigner des lots (lus par `GET /api/v1/finance/lots-transferables`, port
  publié `TransfertsInventaire.lots`) ; la valorisation estimée refuse, champ par champ, un lot qui n'est plus en stock pour la
  quantité désignée.
- À la sortie, l'inventaire consomme **d'abord les lots désignés, puis la politique configurée** : la stratégie
  `PolitiqueConsommationDesignee` décore `PolitiqueConsommationLots` (aucun `switch`) ; sous le verrou, un lot désigné devenu insuffisant
  rend 409 `inventaire.transfert.lot-insuffisant`. La jambe rend les lots sortis et leur traçabilité, que le transfert garde.
- À la réception, la quantité reçue remplit les lots **dans l'ordre de la sortie** : un manque se retire d'abord de la part hors
  lot, puis des derniers lots. Chaque part crée au bénéficiaire un **lot hérité** (`Lot.transferer`) : même denrée, numéro,
  péremption et jour de congélation, sans lieu de stockage, `parent_id` = lot d'origine. Un rappel par numéro le retrouve.
- Le coût reste le **coût moyen pondéré** de l'émetteur, figé à l'expédition : un lot n'a pas de valeur propre (ADR 0132) ;
  valoriser par lot changerait la valorisation de tout l'inventaire.
- Un transfert **en transit** (expédié, non reçu) peut être **annulé** par un site émetteur ou bénéficiaire dans la portée de
  `finance.transferer`, avec un motif (1 à 500 caractères) et sur la version lue. Le domaine refuse toute autre transition
  (`TransitionInvalide`, 409) : un transfert reçu ne s'annule plus. Dans la même unité de travail : jambe de **retour** au site
  émetteur au coût unitaire de l'expédition, d'origine dérivée du transfert (`OrigineMouvement.retourTransfert`, écrite une fois
  par denrée), chaque lot sorti retrouvant sa part par une imputation positive ; transfert à `ANNULE` ; événement
  `TransfertAnnule` ; trace au journal des saisies (`finance.transfert-annule`, [ADR 0156](0156-journal-des-saisies-par-interception-en-ajout-seul.md)). Aucune charge interne n'existe avant la
  réception, il n'y a donc rien à contre-passer.

## Conséquences

- Nouvelle table `finance.lot_transfert` (RLS forcée, SELECT / INSERT / DELETE : les parts désignées sont remplacées à
  l'expédition) ; colonnes d'annulation sur `finance.transfert` ; état `ANNULE`.
- `inventaire.lot.parent_id` désigne désormais le lot d'origine d'un lot congelé **ou** transféré.
- Un lot transféré n'a pas d'inscription au registre de congélation du site bénéficiaire, même s'il est congelé (point ouvert).
- Les mets (production centralisée) n'ont pas de lot ; leur annulation ne touche aucun inventaire.
- Le retour rétablit la quantité et la valeur sorties ; le coût moyen de l'émetteur peut différer légèrement de celui d'avant la
  sortie si d'autres mouvements sont intervenus entre-temps (propriété du coût moyen pondéré).
