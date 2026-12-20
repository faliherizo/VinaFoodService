# 60 — Devise de tenue et taux de change

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-51 (comptes à payer et écritures dans une seule devise, montant d'origine conservé), EF-52 (budget dans la devise de tenue), ENF-11 (moindre privilège), ENF-24 (isolement) — [VF-44](../../../docs/stories/VF-44.md), [ADR 0172](../../../docs/adr/0172-devise-de-tenue-et-taux-de-change-dates.md) | [`devises.json`](../resources/donnees/devises.json), [`portee-organisation.json`](../resources/donnees/portee-organisation.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Les livres sont tenus dans une seule devise, choisie par le tenant (le dollar canadien par défaut). Une
facture d'un fournisseur étranger est convertie au taux en vigueur à sa date, et son montant d'origine reste consultable ; sans taux
en vigueur, elle est refusée plutôt que convertie au hasard. La devise de tenue ne change plus dès qu'un budget ou une écriture
existe : un changement après coup mélangerait deux devises dans les mêmes totaux.

**Préparation.** Tenant neuf par scénario ; la pilote inscrit le camp et le prestataire qui le dessert. La conversion d'une facture
étrangère, ligne par ligne au cent près, et son refus sans taux en vigueur sont éprouvés par `DevisesTest`, `SaisirFactureTest`,
`FactureFournisseurTest` et `RegistresBudgetsAdaptateurTest` (comptes à payer et journal en devise de tenue, montant d'origine et
taux publiés) ; le contrôle du prix converti par `RequetesControlePrixTest`.

```gherkin
# language: fr
Fonctionnalité: Devise de tenue et taux de change

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le camp et la cafétéria » du jeu « portee-organisation »
    Et « pilote » a effectué « le prestataire qui dessert le camp » du jeu « portee-organisation »

  Scénario: EF-51 — La personne qui paramètre la finance ajoute un taux daté et le retrouve dans le référentiel
    Étant donné « conseiller budgétaire » a effectué « le taux du dollar américain au 1er décembre » du jeu « devises »
    Quand « conseiller budgétaire » effectue « les taux du dollar américain » du jeu « devises »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].dateEffet » vaut « 2026-12-01 »
    Et le champ « $.elements[0].source » vaut « SAISIE »

  Scénario: EF-51 — Un taux de la devise de tenue, sans date ni taux positif, est refusé champ par champ
    Quand « conseiller budgétaire » effectue « un taux de la devise de tenue sans date ni taux positif » du jeu « devises »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « devise » avec le code « finance.taux.devise-tenue »
    Et l'erreur nomme le champ « dateEffet » avec le code « finance.taux.date-requise »
    Et l'erreur nomme le champ « taux » avec le code « finance.taux.taux-invalide »

  Scénario: EF-52 — La devise de tenue se choisit avant toute pièce, puis le premier budget la fige
    Étant donné « conseiller budgétaire » a effectué « la tenue des livres en euros » du jeu « devises »
    Quand « conseiller budgétaire » effectue « le budget 2099 du camp en dollars canadiens » du jeu « devises »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « devise » avec le code « finance.budget.devise-non-tenue »
    Quand « conseiller budgétaire » effectue « le budget 2099 du camp dans la devise de tenue » du jeu « devises »
    Alors la réponse a le statut 201
    Quand « conseiller budgétaire » effectue « les budgets 2099 » du jeu « devises »
    Alors le champ « $.elements[0].devise » vaut « EUR »
    Quand « conseiller budgétaire » effectue « le retour de la tenue en dollars canadiens » du jeu « devises »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « deviseTenue » avec le code « finance.devise.tenue-figee »

  Scénario: ENF-11 — Sans la permission de paramétrer la finance, le référentiel des taux est refusé
    Quand « gérant prestataire » effectue « les taux de change » du jeu « devises »
    Alors la réponse a le statut 403

  Scénario: ENF-24 — Les taux d'un tenant ne se voient pas d'un autre
    Étant donné « conseiller budgétaire » a effectué « le taux du dollar américain au 1er décembre » du jeu « devises »
    Quand « conseiller budgétaire » d'un autre tenant effectue « les taux de change » du jeu « devises »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément
```
