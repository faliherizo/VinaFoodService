# ADR 0007 — Permissions définies par le code, rôles et portées définis par le tenant

- **Statut :** Accepté · **Date :** 2026-11-09

## Contexte
Les rôles VinaFoodService (pharmacienne ATB, microbiologiste, infectiologue, gestionnaire, pilote…) et leurs droits diffèrent selon les organisations et ne sont pas
complètement spécifiés. Ils doivent être administrables par tenant, sans affaiblir le refus par défaut.

## Options
1. Rôles codés (`hasRole('CONSEILLERE')`) : rejeté — figé, une version par organisation.
2. Règles d'autorisation saisies librement par l'administrateur : rejeté — non vérifiable, risque d'élévation de privilège.
3. **Permissions élémentaires définies par le logiciel** (une par capacité protégée) **+ rôles = ensembles de permissions définis
   par le tenant + portée** (tout le tenant ou une installation).

## Décision
Option 3. Chaque module déclare ses permissions et ses règles de route dans `infrastructure.securite.ReglesAcces<Module>`
(ex. `patient.lire`, `patient.creer`, `patient.identifiant.demasquer`, `referentiel.lire`, `referentiel.administrer`).
Toute route non déclarée est **refusée** (`denyAll`). Le jeton porte le tenant et l'identité ; les permissions effectives sont
résolues côté serveur par le module `identite`. **Squelette** : avant la résolution par les rôles, elles étaient lues dans la revendication
`permissions` du jeton émis pour le tenant, derrière le même port, sans changement des contrôleurs.

## Conséquences
- (+) Le tenant compose ses rôles librement ; le code garde la maîtrise de ce qui est protégé.
- (+) La matrice route × permission est testée automatiquement.
- (−) Ajouter une capacité protégée = livrer une nouvelle permission (version), ce qui est voulu.
