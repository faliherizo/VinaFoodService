# Scénarios E2E ajoutés par exigence du client (22 novembre 2026)

Scénarios de bout en bout écrits pour les exigences fonctionnelles de l'appel d'offres de référence qui n'étaient prouvées qu'en
BDD ou en intégration, ou dont l'écran manquait. Chaque fichier rédige ses scénarios en « Étant donné · Lorsque · Alors », nomme la
spécification Playwright qui les exécute (`e2e/tests/`) et son jeu de données JSON (`e2e/donnees/`, validé au chargement par
`e2e/src/donnees.ts`). L'inventaire complet des exigences reste [04_scenarios_exigences](../../docs/dossier-analyse/04_roadmap/04_scenarios_exigences/README.md).

Chaque scénario s'exécute aux quatre largeurs (390, 768, 1280, 1680 px), avec contrôle axe-core et contrôle de mise en page
(`verifierConformite`) à chaque écran traversé.

| Fichier | Exigences | Spécification · données |
|---|---|---|
| [refus-par-exigence.md](refus-par-exigence.md) | refus et cas limites de la structure et des catalogues (26 novembre 2026, recalé par VF-86) | `ef012-referentiels-refus` · JSON homonyme |

Les scénarios des modules de santé du socle sont retirés avec leurs spécifications (VF-54, VF-86) : ces modules ne font pas partie
de VinaFoodService.

## Exécution

```bash
cd e2e && npx playwright test tests/ef012-referentiels-refus.spec.ts --project=largeur-1280   # une spécification, une largeur
```
