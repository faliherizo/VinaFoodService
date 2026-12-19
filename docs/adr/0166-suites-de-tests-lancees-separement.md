# ADR 0166 — Suites de tests lancées séparément, couverture fusionnée, connexions de test mises en commun

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-38](../stories/VF-38.md) · **Exigence :** ENF-28 (changements
  testés, SDLC sécuritaire)
- **Précise :** les portes de qualité du socle ([ADR 0100](0100-socle-repris-de-vinamedic.md),
  [normes §6](../normes/04-normes-de-developpement.md)), sans en changer les seuils

## Contexte

Un seul `mvn verify` enchaînait Checkstyle, ≈ 6 500 tests unitaires, les règles ArchUnit, ≈ 2 400 tests d'intégration sur
PostgreSQL (Testcontainers), les 557 scénarios BDD, puis les portes JaCoCo. Le 6 décembre 2026, il a duré **3 h 25**, dont
**2 h 45 pour le BDD**. Il bloquait le poste pendant ce temps, et un seul test en échec privait de tout résultat de couverture.
La CI n'avait qu'un job « serveur » de 45 min, qui ne pouvait plus réussir.

Trois constats :

- **Rien ne permettait de lancer une seule famille de tests.** Les tests unitaires (3 min) attendaient le BDD.
- **Le BDD était lent par accident.** `Jetons.preparer`, qui inscrit les rôles et permissions d'un jeton de test, ouvrait une
  connexion PostgreSQL **hors pool** par instruction : une authentification SCRAM à chaque fois, des centaines par scénario.
  Un scénario de facturation passait 4,7 s dans ses 299 commandes et ≈ 45 s à se connecter.
- **Les portes de couverture valent sur l'ensemble** : agrégée (≥ 96 % des lignes, ≥ 92 % des branches) et **par classe**
  (≥ 96 %). Une suite seule n'en mesure qu'une part ; l'appliquer suite par suite fausserait le chiffre.

## Options

1. **Étiquettes JUnit et un profil Maven par suite**, une trace JaCoCo par suite, fusionnée avant les portes.
2. Modules Maven distincts (tests d'intégration dans un module à part) : sépare les classpaths, mais déplace 250 classes et
   oblige à agréger la couverture entre modules.
3. Surefire pour l'unitaire et Failsafe (`*IT`) pour l'intégration : renomme ≈ 250 classes, et ne sépare ni l'architecture ni
   le BDD.
4. Garder un seul `verify` et paralléliser les forks : n'isole pas un échec et multiplie les conteneurs PostgreSQL.

## Décision

**Option 1.**

### Suites et étiquettes

| Suite | Sélection | Commande |
|---|---|---|
| analyse | Checkstyle (phase `validate`) | `./mvnw validate` |
| unitaires | tout test **non étiqueté** ; moteurs ArchUnit, suite JUnit et Cucumber exclus | `./mvnw verify -Punitaires` |
| architecture | `@Tag("architecture")` (JUnit) et `@ArchTag("architecture")` (ArchUnit) | `./mvnw verify -Parchitecture` |
| integration | `@Tag("integration")`, **hérité** de `IntegrationPostgres` ; posé à la main sur les rares tests qui démarrent un conteneur sans cette base | `./mvnw verify -Pintegration` |
| bdd | moteur `junit-platform-suite` (`ScenariosBddTest`, Cucumber) | `./mvnw verify -Pbdd` |
| couverture | aucun test : fusion de `target/jacoco/*.exec`, rapport, portes | `./mvnw verify -Pcouverture` |

- Chaque profil de suite écrit sa trace dans `target/jacoco/<suite>.exec` et désactive le rapport et les portes JaCoCo
  (exécutions `rapport` et `portes` liées à la phase `none`).
- Le profil `couverture` fusionne les traces (`jacoco:merge`, phase `package`), puis applique **les mêmes portes, aux mêmes
  seuils**, agrégée et par classe. Aucun seuil n'est abaissé.
- **`./mvnw verify` sans profil est inchangé** : toutes les suites, puis les portes, en une passe.
- Côté client, `npm run verifier` enchaîne lint, tsc, Vitest avec couverture et construction ; chaque étape garde son script.
- Côté e2e, `VINAFOOD_E2E_SUITE` choisit `ecrans` (axe-core et géométrie de chaque écran, aux quatre largeurs) ou `parcours`
  (specs des stories) : `npm run test:ecrans`, `npm run test:parcours`. Une valeur inconnue arrête le tir.
- Le script `scripts/tester.sh` lance les suites nommées une à une, chronométrées, et nomme la première en échec.

### Garde exécutable

`SuitesDeTestsTest` (suite architecture) vérifie la répartition :

- toute classe de test qui démarre Spring, Testcontainers ou la base porte l'étiquette `integration`, héritage compris ;
- toute classe ArchUnit porte `architecture`.

Sans cette garde, un nouveau test d'intégration non étiqueté tomberait dans la suite unitaire, la ralentirait et y échouerait sans
Docker.

### Connexions de test mises en commun

`IntegrationPostgres.proprietaire()` s'appuie sur un pool Hikari de 4 connexions du propriétaire, et non plus sur
`DriverManagerDataSource`. Aucun test ne laisse d'état de session sur ces connexions : le seul `set_config` de la suite
(`InventaireInfrastructureTest`) ouvre sa propre connexion.

### Pipeline

`ci.yml` ouvre un job par suite :

- `serveur-analyse` ;
- `serveur` en matrice : unitaires, architecture, integration, bdd ; chaque leg dépose sa trace JaCoCo ;
- `serveur-couverture` : télécharge les traces, fusionne et applique les portes ;
- `interface` en matrice : lint, typecheck, test:couverture, build ;
- `e2e` en matrice : ecrans, parcours.

`fail-fast: false` : un échec ne masque pas le résultat des autres suites. Les flux `perf.yml` (JMeter) et `intrusion.yml`
restent à part.

## Conséquences

- Une suite se lance et se lit seule. Le temps d'attente devient celui de la suite la plus longue (le BDD), et non plus la somme
  des suites.
- La porte de couverture reste unique et agrégée. Elle n'a de sens qu'après les quatre suites : en local, une trace ancienne
  restée dans `target/jacoco/` fausserait la fusion, d'où `./mvnw clean` avant une série complète. En CI, chaque exécution
  repart d'un dossier vide.
- La CI compile le serveur cinq fois au lieu d'une : quelques minutes de calcul en plus, contre un retour plus rapide et lisible.
- Les classes de la fusion doivent être identiques à celles des suites : même JDK, même source, même commit. C'est le cas en CI.
- **Mutation** (`-Ppitest`) : profil inchangé.
