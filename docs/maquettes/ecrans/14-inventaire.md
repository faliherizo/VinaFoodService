# 14 — Inventaire et prises d'inventaire

| | |
|---|---|
| Exigences | EF-31 (valeur de l'inventaire), EF-32 (prises d'inventaire), EF-33 (inventaire théorique), EF-34 (péremption, lots), EF-35 (quantités et valeur), EF-47 (alertes), EF-63 (cohérence des saisies) |
| Stories | VF-11 (inventaire), VF-12 (lots, péremption), VF-14 (alertes), VF-15 (tablette) |
| Rôles | Chef : **E** ; conseiller, gestion de contrats, gérant : **L** |
| Routes | `/site/inventaire`, `/site/prises-inventaire`, `/site/prises-inventaire/:priseId` |
| Maquettes | [inventaire, portable](../svg/14-inventaire-portable.svg) · [prise d'inventaire, tablette](../svg/14-prise-inventaire-tablette.svg) |

![Inventaire d'un site](../svg/14-inventaire-portable.svg)

## Inventaire (portable)

- Choix du site (`?site=`) parmi ceux de la portée ; sans site, la valeur de chaque site de la portée (EF-31).
- Indicateurs : valeur de l'inventaire (EF-31), **écart constaté** à la dernière prise terminée (en dollars),
  **denrées à surveiller** (stock négatif, écart hors seuil), prise en cours (et qui l'a commencée).
- Onglets : **Par denrée** · **Mouvements** (ajout seul : réception, production, perte, transfert, ajustement ; date, auteur,
  motif et commentaire ; par période) · **Bilan** (EF-35 : quantités entrées, utilisées et corrigées, et leur valeur, par
  période).
- Tableau par denrée : denrée, théorique (EF-33), dernière prise (quantité et date), écart (quantité et pourcentage), valeur,
  alerte écrite.
- « Ajuster avec un motif » : un ajustement est un mouvement motivé, jamais une réécriture. « Paramètres de l'inventaire »
  (`inventaire.configurer`) : seuil d'écart et comptage à l'aveugle du tenant.
- **Écarts à VF-11** : l'indicateur « stock critique » attend VF-14 (alertes).
- **Lots et péremption (VF-12, EF-34)** : onglet « Lots et péremption » — lots restants du site, du premier périmé au dernier
  (denrée, lot du fournisseur, péremption, restant, lieu, congelé le, échéance écrite « Approche de la péremption » ou
  « Péremption dépassée »), case « Seulement les lots qui approchent de leur péremption ou l'ont passée », liste paginée.
  « Inscrire un lot » (`inventaire.ecrire`) donne une péremption, un numéro et un lieu à une partie du stock hors lot, sans
  mouvement ; « Paramètres de l'inventaire » ajoute le **délai d'échéance** des lots (1 à 90 jours, 3 par défaut).
- **Écarts à VF-12** : pas d'onglet « Par lieu de stockage » (le lieu est une colonne de l'onglet des lots) ni d'indicateur
  « lots à échéance » en tête (la lecture des lots à échéance est exposée aux alertes, VF-14) ; « Inscrire un lot » est une
  commande de l'onglet « Par denrée » et propose les denrées de la page affichée ; les livraisons reçues créent leurs lots à la
  réception (VF-10).

![Prise d'inventaire sur tablette](../svg/14-prise-inventaire-tablette.svg)

## Prise d'inventaire (tablette)

- L'écran « Prises d'inventaire » commence une prise à une périodicité du tenant, propose de **reprendre** la prise en cours
  (une seule par site) et liste l'historique.
- Progression (« 18 articles comptés sur 42 ») et nombre d'écarts à confirmer ; une liste paginée d'articles, sans onglets par
  lieu de stockage (le comptage reste par denrée : un lot n'est pas compté à part, écart à VF-12).
- Une carte par article : **unité de compte** choisie parmi les conditionnements de la denrée, « − », quantité, « + » (56 px),
  « Enregistrer le compte ».
- **Comptage à l'aveugle** (paramètre du tenant) : le théorique n'apparaît qu'en cas d'écart hors seuil, avec « Attention :
  écart de −85 % au théorique : recompter ou confirmer » (EF-63) et « Confirmer le compte ».
- « Suspendre la prise » revient aux prises du site (la prise reste en cours et se reprend) ; « Terminer la prise » est refusé
  tant qu'un écart reste à confirmer ou que rien n'est compté. Hors ligne : VF-15.

## États

Prise en cours par un autre appareil : « Prise hebdomadaire commencée par Marc Tremblay le … » avec « Reprendre la prise ».
Prise terminée : cartes en lecture seule, théorique affiché, « Retour aux prises ». Hors ligne (VF-15) : la prise continue,
mise en file. Vide : « Aucun article à compter dans cette prise ».

## Accessibilité propre

Tableaux avec `caption` ; écarts écrits avec leur signe ; sur la tablette, le message d'écart est relié au champ
(`aria-describedby`) et annoncé.

## Responsive

Inventaire à 390 px : indicateurs empilés, tableau en cartes. Prise d'inventaire à 390 px : même gabarit en une colonne,
boutons « − » et « + » conservés à 56 px.

## Annotations

- Inventaire : 1. Écart entre théorique et dernière prise.
- Prise : 1. Contrôle de cohérence d'un écart hors seuil (EF-63).
