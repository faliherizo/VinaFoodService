# Dictionnaire de données

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main. Régénérer :
> `python3 scripts/generer_dictionnaire_donnees.py` ; vérifier qu'il est à jour : `… --verifier`.

Sources : changelogs Liquibase (`backend/src/main/resources/db/changelog/`, changesets de structure seulement), contrat d'API (`docs/api/openapi.json`), fiches d'écrans (`docs/maquettes/ecrans/`), écrans contrôlés en e2e (`e2e/donnees/ecrans.json`) et carnet des stories (`docs/stories/README.md`).

Chaque table est rattachée à son module (le dossier de son changelog), à la story et aux exigences citées par le changeset qui la crée, aux opérations d'API de son module dont un chemin la nomme, et aux écrans des stories du module. Ce rattachement par les noms est indicatif : le contrat d'API fait foi.

**159 tables** dans 24 modules ; **423 opérations d'API** ; tables sans RLS forcée : 0.

| Module | Tables | Opérations d'API | Écrans | Exigences EF |
|---|---|---|---|---|
| [`approvisionnement`](approvisionnement.md) | 8 | 18 | 3 | 7 |
| [`audit`](audit.md) | 4 | 8 | 0 | 2 |
| [`catalogue`](catalogue.md) | 5 | 10 | 1 | 3 |
| [`configuration`](configuration.md) | 3 | 11 | 1 | 1 |
| [`cout`](cout.md) | 1 | 4 | 4 | 14 |
| [`finance`](finance.md) | 17 | 36 | 3 | 6 |
| [`identite`](identite.md) | 25 | 67 | 2 | 2 |
| [`incident`](incident.md) | 2 | 6 | 0 | 0 |
| [`integration`](integration.md) | 15 | 36 | 4 | 6 |
| [`inventaire`](inventaire.md) | 8 | 21 | 3 | 11 |
| [`locataire`](locataire.md) | 5 | 30 | 0 | 0 |
| [`menu`](menu.md) | 8 | 33 | 4 | 14 |
| [`notification`](notification.md) | 2 | 3 | 7 | 8 |
| [`organisation`](organisation.md) | 6 | 18 | 1 | 2 |
| [`pilotage`](pilotage.md) | 7 | 15 | 4 | 8 |
| [`portabilite`](portabilite.md) | 1 | 2 | 0 | 0 |
| [`prevision`](prevision.md) | 7 | 17 | 6 | 8 |
| [`production`](production.md) | 4 | 12 | 2 | 3 |
| [`recette`](recette.md) | 8 | 18 | 1 | 8 |
| [`referentiel`](referentiel.md) | 5 | 19 | 1 | 1 |
| [`retention`](retention.md) | 4 | 8 | 0 | 0 |
| [`synchronisation`](synchronisation.md) | 2 | 3 | 6 | 2 |
| [`tarification`](tarification.md) | 8 | 14 | 2 | 3 |
| [`traiteur`](traiteur.md) | 4 | 14 | 1 | 1 |
