# ADR 0011 — Portée « plateforme », registre des tenants et contrôle du tenant actif

- **Statut :** Accepté · **Date :** 2026-11-11

## Contexte
L'éditeur doit inscrire, suspendre et réactiver des tenants. Ses opérateurs n'appartiennent à aucun tenant et ne
doivent voir aucune donnée clinique. Un tenant suspendu doit être bloqué immédiatement, données intactes. Jusqu'ici, le tenant
du jeton n'était vérifié que sur sa forme : un tenant inconnu était accepté (contraire à MT-CA-4).

## Options
1. Base de données ou application distincte pour la console : rejeté pour le squelette (double exploitation) ; reste possible.
2. Rôle PostgreSQL `BYPASSRLS` pour la console : rejeté (un oubli expose tous les tenants ; la RLS cesserait d'être forcée).
3. **Portée de jeton « plateforme » + registre sous RLS forcée avec une politique d'exception explicite + contrôle du tenant
   actif dans la validation du jeton.**

## Décision
Option 3.
- Jeton de plateforme : revendication `portee = plateforme`, **sans** `locataire` ; ses autorités sont **filtrées** aux seules
  permissions `plateforme.*`. Réciproquement, les permissions `plateforme.*` sont retirées de tout jeton de tenant. Un jeton
  portant les deux (tenant et portée plateforme) est invalide.
- Registre `locataire.locataire` : `locataire_id` clé primaire, RLS forcée ; politique : la ligne du tenant courant, ou toutes
  si `app.portee = 'plateforme'`. `PorteePlateforme` (commun) pose cette portée en transaction ; **seul** le module `locataire`
  peut l'utiliser (règle ArchUnit).
- `ValidateurLocataireActif` (commun) interroge le port `RegistreLocataires` (commun.application.port, implanté par le module
  `locataire`) à chaque requête de tenant : inconnu ou suspendu → jeton refusé (401). Pas de cache : une suspension prend effet
  à la requête suivante, sur toutes les instances (coût : une lecture par clé primaire, mesurée dans les plans JMeter).

## Conséquences
- (+) Séparation des tâches éditeur / organisation ; MT-CA-4 tenu ; la RLS reste forcée partout.
- (−) Une lecture de plus par requête ; un cache court sera envisagé si la mesure l'exige (ADR à réviser, pas d'affaiblissement).
- (−) Tout jeton de test doit viser un tenant inscrit : l'outillage de test inscrit le tenant du jeton qu'il fabrique.
