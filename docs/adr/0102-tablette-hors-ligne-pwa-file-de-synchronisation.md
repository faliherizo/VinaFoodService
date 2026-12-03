# ADR 0102 — Tablette hors ligne : PWA et file de synchronisation idempotente

- **Statut :** Accepté · **Date :** 2026-12-03 · **Story :** VF-15 · **Exigences :** EF-38, EF-58, ENF-15

## Contexte
Les chefs cuisiniers saisissent les réceptions, les inventaires et les registres sur une tablette, dans des résidences en
territoire éloigné où le réseau manque (3.2.6.4). Ils doivent le faire sur iOS et Android (3.2.10.5).

## Options
1. Une application native par plateforme : deux bases de code, et un déploiement par magasin d'applications.
2. Une application hybride (Capacitor).
3. **Une application web progressive (PWA)** : service worker, IndexedDB chiffrée, installation depuis le navigateur.

## Décision
**Option 3**, avec une enveloppe hybride en réserve si le client exige une application de magasin (question Q-13).
- **Téléchargement par site** : catalogue, recettes du cycle, commandes ouvertes, lieux de stockage, référentiels.
- **Saisie locale** : une saisie devient une **commande locale** (type, charge utile, horodatage, `Idempotency-Key` UUID) dans une
  file IndexedDB, chiffrée par une clé dérivée de la session.
- **Synchronisation** : à la reconnexion, `POST /api/v1/synchronisation/lots` rejoue les commandes dans l'ordre. Chaque
  résultat est `APPLIQUEE`, `DOUBLON` (même clé, même résultat) ou `CONFLIT` (la version serveur a changé). Un conflit est
  présenté à la personne et n'est jamais écrasé en silence.
- **Bornes** : durée de vie hors ligne (paramètre du tenant), effacement local à la déconnexion, session révocable.

## Conséquences
- (+) Un seul client, des mises à jour immédiates, aucun magasin d'applications.
- (−) Les commandes métier deviennent idempotentes par clé ; le serveur conserve les clés pendant la durée de vie hors ligne.
- (−) Les écrans du terrain se conçoivent hors ligne d'abord : pas de liste paginée côté serveur sur la tablette, mais des
  données de site téléchargées.
