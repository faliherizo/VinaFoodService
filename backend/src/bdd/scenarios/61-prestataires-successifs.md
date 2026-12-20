# 61 — Changement de prestataire en cours d'exercice

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-51 (budget par site et par prestataire), EF-52 (budget au jour), EF-53 (consommation par prestataire), ENF-24 (isolement) — [VF-45](../../../docs/stories/VF-45.md), [ADR 0173](../../../docs/adr/0173-budget-par-prestataire-borne-a-sa-periode-de-service.md) | [`prestataires-successifs.json`](../resources/donnees/prestataires-successifs.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Quand un prestataire quitte un site en cours d'exercice et qu'un autre lui succède, chacun a son
budget, borné à la période où il dessert le site : le contrat du sortant ne se mêle pas à celui de l'entrant, et deux budgets ne
couvrent jamais le même jour. Le site, lui, se mesure sur la somme de ses budgets, et la part de chaque prestataire reste lisible.

**Préparation.** Tenant neuf par scénario ; la pilote inscrit le relais, le prestataire sortant (affecté jusqu'au 1er juillet 2099
exclu) et l'entrant (à partir du 1er juillet). L'attribution des écritures par date, le non attribué et le filtre par prestataire
sont éprouvés par `PrestatairesSuccessifsTest` ; la répartition d'un mois partiel par `PeriodeServiceTest` ; la migration et
l'unicité par prestataire par `RegistresBudgetsAdaptateurTest` et `BudgetsControllerTest`.

```gherkin
# language: fr
Fonctionnalité: Changement de prestataire en cours d'exercice

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le relais desservi par deux prestataires successifs en 2099 » du jeu « prestataires-successifs »

  Scénario: EF-51 — Sans période saisie, chaque budget prend la période d'affectation de son prestataire
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du sortant » du jeu « prestataires-successifs »
    Et « conseiller budgétaire » a effectué « le budget 2099 de l'entrant » du jeu « prestataires-successifs »
    Quand « conseiller budgétaire » effectue « les budgets 2099 du relais » du jeu « prestataires-successifs »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 2 »
    Et le champ « $.elements[0].prestataireNom » vaut « Saveurs du sud »
    Et le champ « $.elements[0].periodeDu » vaut « 2099-01-01 »
    Et le champ « $.elements[0].periodeAu » vaut « 2099-06-30 »
    Et le champ « $.elements[1].prestataireNom » vaut « Relève du nord »
    Et le champ « $.elements[1].periodeDu » vaut « 2099-07-01 »
    Et le champ « $.elements[1].periodeAu » vaut « 2099-12-31 »

  Scénario: EF-52 — Un mois hors de la période de service doit valoir 0
    Quand « conseiller budgétaire » effectue « le budget 2099 du sortant sur toute l'année » du jeu « prestataires-successifs »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « montants[6] » avec le code « finance.budget.mois-hors-periode »
    Et l'erreur nomme le champ « montants[11] » avec le code « finance.budget.mois-hors-periode »

  Scénario: EF-51 — Deux budgets d'un même site ne couvrent jamais le même jour
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du sortant » du jeu « prestataires-successifs »
    Quand « conseiller budgétaire » effectue « le budget 2099 de l'entrant dès le 15 juin » du jeu « prestataires-successifs »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « du » avec le code « finance.budget.periodes-chevauchantes »

  Scénario: EF-51 — Un prestataire ne reçoit pas de budget pour une période où il ne dessert pas le site
    Quand « conseiller budgétaire » effectue « le budget 2099 de l'entrant pour le premier semestre » du jeu « prestataires-successifs »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « prestataireId » avec le code « finance.budget.prestataire-non-affecte »

  Scénario: EF-53 — La consommation du site publie la part de chaque prestataire, et se filtre par prestataire
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du sortant » du jeu « prestataires-successifs »
    Et « conseiller budgétaire » a effectué « le budget 2099 de l'entrant » du jeu « prestataires-successifs »
    Quand « conseiller budgétaire » effectue « la consommation 2099 du relais » du jeu « prestataires-successifs »
    Alors la réponse a le statut 200
    Et le champ « $.sites[0].parts » compte 2 éléments
    Et le champ « $.sites[0].parts[0].prestataireNom » vaut « Saveurs du sud »
    Et le champ « $.sites[0].parts[0].au » vaut « 2099-06-30 »
    Et le champ « $.sites[0].parts[1].du » vaut « 2099-07-01 »
    Quand « conseiller budgétaire » effectue « la consommation 2099 du relais pour le sortant » du jeu « prestataires-successifs »
    Alors la réponse a le statut 200
    Et le champ « $.sites[0].parts » compte 1 élément
    Et le champ « $.sites[0].prestataireNom » vaut « Saveurs du sud »

  Scénario: ENF-24 — Les budgets d'un tenant ne se voient pas d'un autre
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du sortant » du jeu « prestataires-successifs »
    Quand « conseiller budgétaire » d'un autre tenant effectue « les budgets 2099 » du jeu « prestataires-successifs »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 0 »
```
