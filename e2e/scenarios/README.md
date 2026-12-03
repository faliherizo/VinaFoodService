# Scénarios E2E ajoutés par exigence du client (22 novembre 2026)

Scénarios de bout en bout écrits pour les exigences fonctionnelles de l'appel d'offres SQO-2627-034-L qui n'étaient prouvées qu'en
BDD ou en intégration, ou dont l'écran manquait. Chaque fichier rédige ses scénarios en « Étant donné · Lorsque · Alors », nomme la
spécification Playwright qui les exécute (`e2e/tests/`) et son jeu de données JSON (`e2e/donnees/`, validé au chargement par
`e2e/src/donnees.ts`). L'inventaire complet des exigences reste [04_scenarios_exigences](../../docs/SQO-2627-034-L_Dossier_Analyse/04_roadmap/04_scenarios_exigences/README.md).

Chaque scénario s'exécute aux quatre largeurs (390, 768, 1280, 1680 px), avec contrôle axe-core et contrôle de mise en page
(`verifierConformite`) à chaque écran traversé.

| Fichier | Exigences | Spécification · données |
|---|---|---|
| [ef025-recherche-identifiant.md](ef025-recherche-identifiant.md) | EF-025, EF-020 | `ef025-recherche-identifiant` · `ef025-recherche-identifiant.json` |
| [a410-sejours-duree.md](a410-sejours-duree.md) | A.4.10, A.7.1, A.7.2 | `a410-sejours-duree` · `a410-sejours-duree.json` |
| [st20-sejours-profil.md](st20-sejours-profil.md) | A.7.2 (ST-20, 24 novembre 2026) | `st20-sejours-profil` · `st20-sejours-profil.json` |
| [refus-par-exigence.md](refus-par-exigence.md) | refus et cas limites des exigences du patient, du parcours et des référentiels (26 novembre 2026) | `ef023-patient-refus`, `ef004-parcours-refus`, `ef012-referentiels-refus` · JSON homonymes |

## Exécution

```bash
cd e2e && npx playwright test tests/ef025-recherche-identifiant.spec.ts --project=largeur-1280   # une spécification, une largeur
cd e2e && npx playwright test tests/ef025-recherche-identifiant.spec.ts tests/a410-sejours-duree.spec.ts \
  tests/st20-sejours-profil.spec.ts                                                            # les nouvelles, 4 largeurs
```

## Restent hors E2E

Bloqués par une réponse du client : Q-04 (GIC, Renal insight, eClinibase, ERDV, Radimage ; synchronisation vers l'admission), Q-05
(chargement historique), Q-51 (ESV2). Ils n'ont pas de scénario E2E tant que le flux ou le champ n'existe pas.
