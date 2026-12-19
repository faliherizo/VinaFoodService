# 16 — Synchronisation et conflits (tablette)

| | |
|---|---|
| Exigences | EF-38 (tablette hors ligne), EF-58 (iOS et Android) ; ENF-15 |
| Story | VF-15 (ADR 0102) |
| Rôles | Chef (ses propres saisies) |
| Route | `/site/synchronisation` ; le bandeau d'état y mène depuis tout écran de terrain |
| Maquette | [tablette](../svg/16-synchronisation-tablette.svg) |

![Synchronisation et conflit](../svg/16-synchronisation-tablette.svg)

## Bandeau d'état (tous les écrans de terrain)

| État | Genre | Texte | Action |
|---|---|---|---|
| Hors ligne | attention, nuage barré | « Hors ligne » + saisies en attente + date des données | « Réessayer » |
| En ligne | succès, coche | « En ligne » + heure de la dernière synchronisation | « Synchroniser » |
| Synchronisation | information | « Synchronisation en cours » + progression (« 2 sur 5 ») | — |
| Conflit | erreur, point d'exclamation | « Conflit à résoudre » + bilan | « Résoudre » |

Le bandeau est **dans le flux** (sous le bandeau principal, jamais fixe) et ses changements sont annoncés par une région
`aria-live="polite"`.

## Écran de synchronisation

- **Carte de conflit** (une par conflit) : saisie concernée, votre valeur (heure locale), valeur du serveur (auteur, heure) ;
  « Garder ma valeur », « Garder celle du serveur ». Rien n'est écrasé sans choix (ADR 0102).
- **Saisies de la session** : heure, saisie, site, résultat (Appliquée, Doublon ignoré, Conflit, En attente).
- **Données du site** : date de téléchargement, validité (paramètre du tenant), chiffrement local, effacement à la
  déconnexion ; « Télécharger à nouveau les données du site ».

## États

Données expirées : écrans de terrain en lecture seule, bandeau erreur « Données expirées : reconnectez-vous ». Session
révoquée : saisies en attente conservées chiffrées jusqu'à la reconnexion de la même personne, sinon effacées.

## Accessibilité propre

Le résultat de chaque saisie est écrit ; la carte de conflit reçoit le focus à l'ouverture de l'écran ; les deux choix sont
des boutons de même taille (aucun choix par défaut implicite).

## Responsive

390 px : tableau en cartes. 1280 px : conflits et saisies côte à côte.

## Annotations

1. Conflit présenté, jamais écrasé en silence.

## Écarts à VF-15

| Écart | Motif |
|---|---|
| Les saisies hors ligne (constat de réception, compte d'inventaire) se font sur l'écran de synchronisation, sous les données du site | Les écrans de réception (VF-10) et d'inventaire (VF-11) lisent l'API en ligne ; la saisie hors ligne passe par la file chiffrée, qui seule détient les données du site |
| Un choix du site précède le téléchargement | La personne peut travailler sur plusieurs sites ; les données d'un seul site sont conservées à la fois |
| La valeur du serveur d'un conflit est relue dans les données du site retéléchargées après le rejeu ; l'auteur et l'heure viennent de la réponse | La réponse du lot reste une issue par saisie (ADR 0102) ; elle ne transporte pas les données métier |
| Une saisie refusée peut être retirée de la liste (« Retirer ») | Le refus est définitif pour cette saisie ; la personne en prend connaissance puis la retire |
| Les saisies en attente sont conservées par tenant, pas par personne ; elles sont effacées à la déconnexion seulement s'il ne reste ni attente ni conflit | Clé non extractible propre au navigateur (ADR 0153) ; une file liée à la personne exigerait un second secret sur la tablette (question au client) |
| Les quantités sont exprimées dans l'unité principale de la denrée | Les données du site ne portent pas le libellé des unités |


## Écarts à VF-40

| Écart | Motif |
|---|---|
| La saisie hors ligne compte, selon les registres reçus, cinq formulaires de plus : production du repas, surplus du repas, mise au congélateur, sortie du congélateur, lot reçu | Les écrans des registres (maquette 15) lisent l'API en ligne ; hors ligne, seuls les registres joints aux données du site, et seulement à qui peut y écrire, sont saisis (ADR 0168) |
| Le mets d'une production se choisit parmi les mets planifiés du jour ; sans mets planifié, le formulaire est remplacé par un message | La journée téléchargée est celle du jour au fuseau du tenant ; un mets hors plan se saisit en ligne |
| La valeur du serveur d'un conflit de production est la quantité produite (servie à défaut) ; celle d'une sortie, les portions restantes au congélateur | Ce sont les valeurs relues dans les données du site retéléchargées |
