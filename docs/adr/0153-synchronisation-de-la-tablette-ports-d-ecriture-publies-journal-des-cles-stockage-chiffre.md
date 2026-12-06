# ADR 0153 — Synchronisation de la tablette : ports d'écriture publiés, journal des clés, stockage chiffré du navigateur

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** VF-15 · **Exigences :** EF-38, EF-58, ENF-15
- **Précise :** [ADR 0102](0102-tablette-hors-ligne-pwa-file-de-synchronisation.md) (PWA et file de synchronisation idempotente)

## Contexte

L'ADR 0102 retient une application web progressive : les saisies faites hors ligne vont dans une file locale chiffrée, puis sont
rejouées par `POST /api/v1/synchronisation/lots`, une réponse par saisie. Cinq questions restaient ouvertes.

1. Comment le module `synchronisation` écrit-il dans les modules cibles sans lire ni écrire leurs tables ?
2. Comment garantir qu'une saisie rejouée deux fois n'est appliquée qu'une fois ?
3. Comment reconnaître un conflit ?
4. Quelle clé chiffre la file ?
5. Où vivent, côté client, les adaptateurs propres au navigateur (IndexedDB, WebCrypto, état du réseau) ?

## Options

**Écriture dans les modules cibles**
1. Le module `synchronisation` appelle les gestionnaires de commande des autres modules. C'est refusé : ArchUnit interdit
   d'atteindre un autre module hors de ses `application.port`, `application.vue` et `domaine.evenement`.
2. **Chaque module cible publie un port d'écriture étroit**, dans son `application.port`, qui délègue à sa propre commande :
   - `approvisionnement.ReceptionsHorsLigne` (lecture des réceptions en cours, constat sur la version lue) ;
   - `inventaire.ComptesHorsLigne` (lecture de la prise en cours, compte daté de la lecture).

**Idempotence**
1. Les clés reçues sont gardées en mémoire. C'est refusé : elles seraient perdues au redémarrage et invisibles d'une instance à
   l'autre.
2. **Journal `synchronisation.operation`**, clé `(locataire_id, id)`. La clé est réservée par
   `INSERT … ON CONFLICT DO NOTHING`, dans la même transaction `REQUIRES_NEW` que la commande cible :
   - une saisie refusée annule sa réservation et peut être corrigée puis rejouée ;
   - une saisie appliquée laisse sa clé, et tout rejeu de cette clé rend `DOUBLON` ;
   - chaque saisie a sa propre transaction : un refus n'annule pas les saisies voisines du lot.

**Conflit**
- **Constat de réception** : verrou optimiste de la réception, par la version lue que la tablette envoie. Le client calcule
  cette version : celle des données téléchargées, plus un par constat de la même réception encore en attente.
- **Compte d'inventaire** : la ligne de comptage n'a pas de version. Le port refuse le compte si la ligne a été comptée par une
  autre personne après l'instant où la tablette l'a lue (`luLe`). Il lève alors `ModificationConcurrente`, qui nomme l'auteur et
  l'instant.
- **Classement de l'issue** :
  - `ModificationConcurrente` ou `ConflitMetier` (par exemple une réception déjà attestée) donne `CONFLIT`, avec l'auteur et
    l'instant quand ils sont connus ;
  - toute autre exception métier donne `REFUSEE`, avec son code (pour `ValidationEchouee`, le code du premier champ refusé).

**Clé de la file**
1. Clé dérivée du jeton de session. C'est refusé : à la réauthentification, le jeton change, et les saisies en attente seraient
   illisibles alors qu'elles doivent attendre la nouvelle session (ADR 0102, maquette 16).
2. Clé dérivée d'un code personnel (PBKDF2). C'est reporté : ce serait un second secret à saisir sur la tablette en cuisine.
   L'option reste ouverte si le client l'exige (question au client).
3. **Clé AES-GCM 256 générée dans le navigateur, non extractible** :
   - elle est conservée comme `CryptoKey` (clonage structuré) dans la base IndexedDB du tenant ; ses octets ne sont jamais
     lisibles par un script ;
   - chaque écriture a un nouveau vecteur d'initialisation aléatoire ;
   - une enveloppe altérée est refusée, grâce à l'authentification GCM.

**Adaptateurs du navigateur**
1. Ajouter `fake-indexeddb` ou `vite-plugin-pwa`/Workbox. C'est refusé : ce serait une dépendance nouvelle pour un besoin borné.
2. **Adaptateurs écrits à la main** :
   - `StockageChiffre` et `StockageIndexedDb` dans `commun/infrastructure/stockage`, nouveau type d'élément ESLint
     `infrastructure-stockage` ;
   - `etatReseauNavigateur` dans `app/composition` ;
   - une doublure IndexedDB réduite dans `src/test`, sous la même suite de contrat que le double mémoire.

## Décision

**Option 2 pour l'écriture, l'idempotence et le conflit ; option 3 pour la clé ; option 2 pour les adaptateurs.** S'y ajoutent les
règles suivantes.

**Fenêtre hors ligne.** Elle est un paramètre du tenant : `synchronisation.parametres`, de 1 à 720 h, 72 h par défaut. Le serveur
refuse :
- une saisie plus ancienne que la fenêtre (`synchronisation.operation.expiree`) ;
- une saisie datée de plus de 5 minutes dans le futur (`synchronisation.operation.future`).

Le client met en lecture seule les données de site expirées.

**Données de site.** Leur lecture est bornée, au plus 50 réceptions en cours, et suit le moindre privilège :
- réceptions et motifs de retour seulement avec `approvisionnement.recevoir` sur le site ;
- prise en cours seulement avec `inventaire.ecrire` sur le site.

La route elle-même exige `synchronisation.synchroniser` (refus par défaut). Un site hors portée ou d'un autre tenant rend 404.

**Lot.** Il contient de 1 à 100 saisies, rejouées dans l'ordre reçu, et ne donne qu'une réponse par saisie.

**Client.**
- `FileSynchronisation` (`application/cas-utilisation`) garde la file d'un tenant par session.
- Elle rejoue au retour du réseau, par lots, et un seul rejeu à la fois.
- Sans session ouverte, elle n'envoie rien.
- Un 401 laisse les saisies en attente (`synchronisation.reauthentification`).
- À la déconnexion, elle efface le stockage du tenant s'il ne reste ni saisie en attente ni conflit.
- Un conflit se résout par un choix explicite :
  - « Garder ma valeur » rejoue la saisie sous une nouvelle clé, sur la donnée relue ;
  - « Garder celle du serveur » abandonne la saisie.

**Service worker.** Il ne met en cache que la coquille de l'application (`index.html`, fichiers fingerprintés, manifeste,
icônes), et jamais `/api`, `/scim` ni `/oidc` : hors ligne, les données ne vivent que dans le stockage chiffré.

## Conséquences

- (+) Les modules cibles gardent leurs invariants, sur une seule commande et une seule transaction par saisie. Le module
  `synchronisation` ne connaît que deux ports étroits.
- (+) Un rejeu (réseau coupé après l'envoi, double appui) ne double rien. Une saisie refusée peut être corrigée sans purge.
- (+) Aucun cache HTTP ne contient de données métier en clair ; une clé exfiltrée par script est impossible.
- (−) La clé non extractible protège contre la lecture par script, pas contre l'examen judiciaire du profil du navigateur sur un
  appareil volé. Le chiffrement de l'appareil (gestion de flotte) reste le contrôle de base.
- (−) La base IndexedDB est propre au tenant, pas à la personne : deux chefs qui partagent une tablette partagent une file en
  attente jusqu'à sa synchronisation.
- (−) Le journal des clés croît. Une purge planifiée au-delà de la fenêtre hors ligne reste à faire.
- (−) Les registres de production et de congélation, ainsi que les lieux de stockage, ne sont pas encore dans les données de
  site : chaque nouveau type de saisie hors ligne ajoute un port publié et un `ExecutantOperation`, sans modifier l'existant
  (registre par type).
