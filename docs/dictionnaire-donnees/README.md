# Dictionnaire de données

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main. Régénérer :
> `python3 scripts/generer_dictionnaire_donnees.py` ; vérifier qu'il est à jour : `… --verifier`.

Sources : changelogs Liquibase (`backend/src/main/resources/db/changelog/`, changesets de structure seulement), contrat d'API (`docs/api/openapi.json`), fiches d'écrans (`docs/maquettes/ecrans/`), écrans contrôlés en e2e (`e2e/donnees/ecrans.json`) et carnet des stories (`docs/stories/README.md`).

Chaque table est rattachée à son module (le dossier de son changelog), à la story et aux exigences citées par le changeset qui la crée, aux opérations d'API de son module dont un chemin la nomme, et aux écrans des stories du module. Ce rattachement par les noms est indicatif : le contrat d'API fait foi.

**179 tables** dans 24 modules ; **468 opérations d'API** ; tables sans RLS forcée : 0.

| Module | Tables | Opérations d'API | Écrans | Exigences EF |
|---|---|---|---|---|
| [`approvisionnement`](approvisionnement.md) | 10 | 23 | 3 | 15 |
| [`audit`](audit.md) | 4 | 8 | 0 | 2 |
| [`catalogue`](catalogue.md) | 5 | 10 | 1 | 14 |
| [`configuration`](configuration.md) | 5 | 14 | 1 | 6 |
| [`cout`](cout.md) | 1 | 6 | 4 | 19 |
| [`finance`](finance.md) | 22 | 46 | 3 | 16 |
| [`identite`](identite.md) | 25 | 67 | 2 | 12 |
| [`incident`](incident.md) | 2 | 6 | 0 | 0 |
| [`integration`](integration.md) | 16 | 38 | 4 | 12 |
| [`inventaire`](inventaire.md) | 8 | 21 | 3 | 26 |
| [`locataire`](locataire.md) | 5 | 30 | 0 | 0 |
| [`menu`](menu.md) | 11 | 38 | 4 | 19 |
| [`notification`](notification.md) | 2 | 3 | 7 | 10 |
| [`organisation`](organisation.md) | 6 | 18 | 1 | 9 |
| [`pilotage`](pilotage.md) | 11 | 28 | 4 | 18 |
| [`portabilite`](portabilite.md) | 1 | 2 | 0 | 0 |
| [`prevision`](prevision.md) | 7 | 17 | 6 | 20 |
| [`production`](production.md) | 4 | 12 | 2 | 7 |
| [`recette`](recette.md) | 8 | 18 | 2 | 16 |
| [`referentiel`](referentiel.md) | 5 | 19 | 1 | 1 |
| [`retention`](retention.md) | 4 | 8 | 0 | 4 |
| [`synchronisation`](synchronisation.md) | 2 | 5 | 6 | 5 |
| [`tarification`](tarification.md) | 8 | 14 | 2 | 13 |
| [`traiteur`](traiteur.md) | 7 | 17 | 1 | 11 |
