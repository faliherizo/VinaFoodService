# 89 — Part du budget du prestataire

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-52 (le prestataire voit son budget), EF-53 (consommation par prestataire), EF-51 (budgets par site et par prestataire), ENF-24 (isolement entre organisations) — [VF-75](../../../docs/stories/VF-75.md), [ADR 0195](../../../docs/adr/0195-portee-publie-le-prestataire-rattache-part-du-budget.md) | [`part-du-prestataire.json`](../resources/donnees/part-du-prestataire.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Sur un site que deux prestataires desservent tour à tour, la personne d'un prestataire ne voit que le
budget de son contrat et sa consommation, jamais ceux de l'autre entreprise. Le donneur d'ordre garde la vue du site entier.

**Préparation.** Tenant neuf par scénario ; la pilote inscrit le relais, l'entrant (affecté depuis un mois jusqu'au 1er janvier
2099, puis de nouveau dès le 1er juillet 2099) et le sortant (premier semestre 2099). Le conseiller budgétaire saisit un budget 2099
pour chacun. Le gérant prestataire est rattaché à l'entrant, qui dessert le relais aujourd'hui. Les écritures attribuées par
période, le journal, les comptes à payer, le prévisionnel, les références et la consommation publiée au pilotage sont éprouvés par
`PartDuPrestataireTest`, `PartDuPrestataireControllerTest` et `RegistresBudgetsAdaptateurTest`.

```gherkin
# language: fr
Fonctionnalité: Part du budget du prestataire

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le relais partagé par deux prestataires en 2099 » du jeu « part-du-prestataire »
    Et « conseiller budgétaire » a effectué « les budgets 2099 des deux prestataires » du jeu « part-du-prestataire »
    Et l'identifiant de « gérant prestataire » est retenu sous « gerant »
    Et « pilote » a effectué « le rattachement du gérant à l'entrant » du jeu « part-du-prestataire »

  Scénario: EF-52 — Le gérant d'un prestataire ne voit que le budget de son prestataire
    Quand « gérant prestataire » effectue « les budgets 2099 » du jeu « part-du-prestataire »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].prestataireNom » vaut « Relève du nord »

  Scénario: ENF-24 — Le budget du prédécesseur est introuvable pour le gérant de l'entrant
    Quand « gérant prestataire » effectue « le budget du sortant » du jeu « part-du-prestataire »
    Alors la réponse a le statut 404

  Scénario: EF-53 — La consommation du gérant ne publie que la part de son prestataire
    Quand « gérant prestataire » effectue « la consommation 2099 du relais » du jeu « part-du-prestataire »
    Alors la réponse a le statut 200
    Et le champ « $.sites[0].parts » compte 1 élément
    Et le champ « $.sites[0].parts[0].prestataireNom » vaut « Relève du nord »

  Scénario: ENF-24 — Filtrer sur un autre prestataire ne rend aucun site au gérant
    Quand « gérant prestataire » effectue « la consommation 2099 du relais pour le sortant » du jeu « part-du-prestataire »
    Alors la réponse a le statut 200
    Et le champ « $.sites » compte 0 élément

  Scénario: EF-51 — Le donneur d'ordre garde les budgets de tous les prestataires du site
    Quand « conseiller budgétaire » effectue « les budgets 2099 » du jeu « part-du-prestataire »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 2 »
```
