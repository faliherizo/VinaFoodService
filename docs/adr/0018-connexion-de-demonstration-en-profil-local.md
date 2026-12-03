# ADR 0018 — Connexion de démonstration en profil local, garde de session côté client

- **Statut :** Accepté · **Date :** 2026-11-13

## Contexte
Tant que la connexion OIDC au fournisseur d'identité du tenant n'est pas branchée, le client reçoit un jeton HS256 de
développement : variable `VITE_JETON_DEVELOPPEMENT` (Vite) ou jeton inséré **une fois** au démarrage du conteneur `web` (ADR 0010),
valide 8 h. Passé ce délai, chaque appel répond 401 alors que l'interface continue d'afficher ses pages (« Votre session a expiré ») :
aucun moyen de se reconnecter sans redémarrer le conteneur, ni de changer d'utilisateur de démonstration (approbateur, opérateur de
la plateforme) sans outillage en ligne de commande. Rien n'empêche non plus d'atteindre une page sans session valide.

## Options
1. **Allonger la durée du jeton inséré.** Repousse le problème, garde un seul utilisateur, aucune garde.
2. **Signer les jetons dans le navigateur** avec le secret de développement inséré dans le client. Met un secret de signature dans
   un livrable statique : réutilisable hors de la démonstration si l'image est déployée par erreur.
3. **Émission de sessions de démonstration par l'API, en profil `local` seulement**, profils déclarés en configuration ; côté client,
   une garde qui renvoie vers `/connexion` toute navigation sans session valide (absente, expirée ou refusée par l'API).

## Décision
Option 3.
- `GET /api/v1/developpement/profils` et `POST /api/v1/developpement/sessions` (module `identite`) n'existent qu'en profils `local`
  et `test` : contrôleur, règles d'accès et signataire portent `@Profile({"local", "test"})`, vérifié par `ArchitectureTest`.
  Ailleurs, les routes ne sont pas déclarées : refus par défaut.
- Les profils (code, libellés, sujet, tenant ou portée plateforme et ses permissions) sont des **données de configuration**
  (`vinafood.developpement.connexion.profils`), aucune référence figée dans le code. Le jeton émis est signé avec le secret de
  développement déjà connu du décodeur local ; un jeton de tenant ne porte que l'identité (permissions résolues par les rôles).
- Le client tient la session dans l'onglet (`sessionStorage`) ; une session absente, expirée (`exp`) ou refusée (401) renvoie vers
  `/connexion?retour=…`, qui propose les profils, et la déconnexion la ferme. Hors démonstration, la page dit que la connexion passe
  par le fournisseur d'identité de l'organisation.

## Conséquences
- **Positives :** plus de pages affichées sans session ; reconnexion et changement d'utilisateur en un clic ; la garde et la page de
  connexion restent valables quand l'OIDC remplacera l'émetteur de démonstration (seul l'adaptateur change).
- **Négatives :** en profil `local`, quiconque atteint l'API obtient une session de démonstration : la pile locale ne doit jamais
  être exposée hors du poste (déjà la règle des secrets publics du profil `local`).
