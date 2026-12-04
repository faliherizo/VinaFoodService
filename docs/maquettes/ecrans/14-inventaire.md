# 14 — Inventaire et prises d'inventaire

| | |
|---|---|
| Exigences | EF-31 (valeur de l'inventaire), EF-32 (prises d'inventaire), EF-33 (inventaire théorique), EF-34 (péremption, lots), EF-35 (quantités et valeur), EF-47 (alertes), EF-63 (cohérence des saisies) |
| Stories | VF-11 (inventaire), VF-12 (lots, péremption), VF-14 (alertes), VF-15 (tablette) |
| Rôles | Chef : **E** ; conseiller, gestion de contrats, gérant : **L** |
| Routes | `/site/inventaire`, `/site/prises-inventaire` |
| Maquettes | [inventaire, portable](../svg/14-inventaire-portable.svg) · [prise d'inventaire, tablette](../svg/14-prise-inventaire-tablette.svg) |

![Inventaire d'un site](../svg/14-inventaire-portable.svg)

## Inventaire (portable)

- Indicateurs : valeur de l'inventaire (EF-31), écart à la dernière prise, lots à échéance dans 7 jours, stock critique.
- Onglets : **Par denrée** · **Par lieu de stockage** · **Lots et péremption** (lot, date de péremption, quantité, lieu) ·
  **Mouvements** (ajout seul : réception, production, perte, transfert, ajustement ; date, auteur, motif).
- Tableau par denrée : denrée, lieu, théorique (EF-33), dernière prise, écart, valeur, alerte écrite.
- « Ajuster avec un motif » : un ajustement est un mouvement motivé, jamais une réécriture.

![Prise d'inventaire sur tablette](../svg/14-prise-inventaire-tablette.svg)

## Prise d'inventaire (tablette)

- Progression (« 18 articles comptés sur 42 ») ; onglets par lieu de stockage avec leur nombre d'articles.
- Une carte par article : unité de compte, « − », quantité, « + » (56 px).
- **Comptage à l'aveugle** (paramètre du tenant) : le théorique n'apparaît qu'en cas d'écart hors seuil, avec « Attention :
  écart de −85 % au théorique : recompter ou confirmer » (EF-63).
- « Suspendre la prise » (reprise plus tard, même hors ligne), « Terminer le lieu ».

## États

Prise en cours par un autre appareil : « Prise commencée par M. Tremblay à 07:40 : la reprendre ? ». Hors ligne : la prise
continue, mise en file. Vide : « Aucun article dans ce lieu de stockage ».

## Accessibilité propre

Tableaux avec `caption` ; écarts écrits avec leur signe ; sur la tablette, le message d'écart est relié au champ
(`aria-describedby`) et annoncé.

## Responsive

Inventaire à 390 px : indicateurs empilés, tableau en cartes. Prise d'inventaire à 390 px : même gabarit en une colonne,
boutons « − » et « + » conservés à 56 px.

## Annotations

- Inventaire : 1. Écart entre théorique et dernière prise.
- Prise : 1. Contrôle de cohérence d'un écart hors seuil (EF-63).
