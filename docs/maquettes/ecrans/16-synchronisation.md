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
