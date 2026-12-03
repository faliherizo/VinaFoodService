# ADR 0010 — Images de conteneur de l'API, du client, des E2E et de la performance

- **Statut :** Accepté · **Date :** 2026-11-10

## Contexte
La chaîne d'intégration doit construire les livrables sans l'outillage du poste (JDK, Node, JMeter, navigateurs), et l'équipe
doit pouvoir lancer la pile complète d'un seul geste. Le dépôt ne contient aucun secret ; le client n'a pas encore son
authentification OIDC et repose sur un jeton de développement.

## Options
1. Aucune image : livrer le JAR et le `dist/` ; la construction dépend du poste. Rejeté (non reproductible).
2. Une image unique API + client. Rejeté : cycles de vie, mises à l'échelle et surfaces d'attaque différents.
3. **Une image par livrable**, construites en plusieurs étapes, plus deux images d'outillage (E2E, performance).

## Décision
Option 3.
- `backend/Dockerfile` : construction Maven (`-DskipTests` : les tests exigent Testcontainers et tournent **avant** dans la
  chaîne), couches Spring Boot extraites, exécution JRE 25 sous un compte sans privilège ; aucun secret ni profil dans l'image.
- `frontend/Dockerfile` : construction Vite puis nginx sans privilège ; relais `/api` (même origine, aucun CORS), CSP stricte
  sans script ni style en ligne. Cible `production` sans jeton ; cible `demo` qui génère un **jeton de développement au
  démarrage** (jamais figé dans une image), réservée à la démonstration locale.
- `e2e/Dockerfile` (Playwright à la version du projet) et `perf/Dockerfile` (JMeter 5.6.3 à empreinte SHA-512 vérifiée).
- `docker-compose.yml` : base, API et client démarrent sans profil (`docker compose up -d --build` déploie l'application
  complète) ; l'outillage reste derrière les profils `e2e` et `perf` ; `docker compose up -d postgres` reste le mode de
  développement. Révisé le 12 novembre 2026 : le profil `application` est retiré, car `docker compose up` sans profil ne
  démarrait que la base.

## Conséquences
- (+) Construction reproductible (`docker compose --profile e2e --profile perf build`) ; démonstration
  complète sur 5196 (client) et 8123 (API) sans conflit avec les ports de développement.
- (−) La cible `demo` accorde à tout visiteur les permissions du jeton généré : elle ne sort jamais du poste ; la cible
  `production` attend l'authentification OIDC.
- (−) L'image E2E pèse 2,6 Go (navigateurs) : à mettre en cache dans la chaîne.

> **Révision du 13 novembre 2026 ([ADR 0018](0018-connexion-de-demonstration-en-profil-local.md)) :** la cible `demo` n'insère plus
> de jeton au démarrage (il expirait après 8 h et ouvrait l'application à tout visiteur) ; elle sert le même client que la
> production et l'on s'y connecte par la page `/connexion`, alimentée par l'émetteur de démonstration de l'API en profil `local`.
