# 19 — Transactions intersites

| | |
|---|---|
| Exigence | EF-54 (transferts de denrées, production centralisée, charges internes) |
| Story | VF-23, VF-58 (lots, annulation en transit) |
| Rôles | Chef : **E** ; conseiller : **V** ; gestion de contrats, gérant : **L** |
| Route | `/site/transferts` |
| Maquette | [portable](../svg/19-transferts-intersites-portable.svg) |

![Transactions intersites](../svg/19-transferts-intersites-portable.svg)

## Contenu

- Le site de travail se choisit sur la page (« Site de travail », sites lisibles de la portée) et se garde dans l'adresse
  (`?site=`).
- Onglets : **Envoyés** · **Reçus** · **À approuver (n)** (`finance.approuver` seulement).
- Tableau : transfert (`T-AAAA-NNNN`), autre site (destinataire pour un envoi, origine pour une réception), contenu (nature :
  transfert de denrées ou production centralisée ; premier objet et sa quantité, nombre d'autres lignes), valeur, charge
  interne (« — » avant la réception), état (À approuver, En transit, Reçu, Refusé, Annulé), actions de la ligne (« Recevoir T-… » au
  bénéficiaire, « Approuver ou refuser T-… » à qui approuve, « Annuler T-… » sur un transfert en transit, aux deux sites ;
  commandes espacées de 8 px).
- « Nouveau transfert » (modale, site émetteur seulement) : nature, site destinataire (sites ouverts du tenant), type de charge
  interne (catalogue désigné), lignes (denrée recherchée ou mets ; quantité dans l'unité principale, ou en portions pour un
  mets). La valeur est calculée à l'envoi et affichée dans le tableau. Sous une ligne de denrée, le groupe « Lots — denrée »
  propose les lots en stock au site émetteur (numéro, quantité disponible, péremption) : une quantité par lot choisi ; sans
  choix, le premier périmé sort le premier (VF-58).
- « Annuler le transfert T-… » (modale, `finance.transferer`, transfert en transit) : résumé du transfert et de ses lots,
  explication du retour à l'émetteur sans charge interne, motif requis ; « Annuler le transfert » (danger) et « Fermer sans
  annuler » (VF-58, ADR 0185).
- « Seuil d'approbation » (modale, `finance.parametrer`) : seuil du tenant sur la version lue ; vide, aucune approbation.
- Bandeau d'information : seuil d'approbation du tenant ; la réception par le site bénéficiaire confirme les quantités et
  déclenche la charge interne.

## États

Sans site : « Choisissez un site pour consulter ses transferts. » Vide, par onglet : « Aucun transfert envoyé. », « Aucun
transfert reçu. », « Aucun transfert n'attend d'approbation. » Écart à la réception : le site bénéficiaire saisit la quantité
reçue et un motif (requis dès qu'une quantité diffère) ; l'écart est porté au transfert et la charge interne suit la valeur
reçue. Refus d'un champ : message relié au champ ; refus général : alerte dans la modale.

## Accessibilité propre

Contenu en deux niveaux lu dans l'ordre (nature, puis objet) ; état écrit. Groupe des lots nommé par sa légende et décrit par
son aide ; chaque quantité de lot décrite par sa disponibilité et sa péremption ; liste des lots d'une ligne nommée « Lots ».

## Responsive

390 px : cartes par transfert ; commande « Nouveau transfert » pleine largeur sous le titre.

## Annotations

1. Approbation au-delà du seuil du tenant, par une autre personne que l'expéditeur (ADR 0134).

## Écarts à VF-23 (justifiés)

- **Sélecteur de site sur la page**, et non dans le bandeau : l'application n'a pas de site de travail global ; comme
  l'inventaire (VF-11), le site se garde dans l'adresse.
- **Aucun état « Brouillon »** : la saisie vit dans la modale jusqu'à l'envoi ; un brouillon persistant ajoutait un état et
  des écritures sans besoin exprimé par EF-54 (ADR 0134).
- **Lots dans les lignes depuis VF-58** : choisis à l'envoi (premier périmé par défaut), reçus avec leur numéro et leur
  péremption ; la valeur reste au coût moyen pondéré du site (un lot n'a pas de valeur propre, ADR 0124, ADR 0185).
- **Annulation en transit (VF-58)** : bouton de ligne et modale à motif, absents de la maquette ; offerte au site émetteur et au
  site bénéficiaire (refus à l'arrivée), sans permission nouvelle.
- **Valeur calculée à l'envoi**, et non dans la modale : seule la sortie sous le verrou du site fige le coût moyen ; une
  estimation affichée avant l'envoi pourrait différer de la valeur inscrite.
- **Mets en portions** ; la maquette montrait des litres et des unités : un mets n'a d'unité que la portion de sa recette.
- **Onglet « À approuver » réservé à `finance.approuver`**, et colonne d'action ajoutée (recevoir, décider) : la maquette ne
  montrait pas comment l'action est offerte.
- **Numéros `T-AAAA-NNNN`** (par tenant et par année), au lieu de `T-0318`.
