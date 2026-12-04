# 26 — Licences historisées : relevé quotidien des utilisateurs actifs et des sites actifs

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| ENF-16 (métriques de licence historisées), ENF-11 (moindre privilège), ENF-24 (isolement entre tenants) — [VF-32](../../../docs/stories/VF-32.md), [ADR 0114](../../../docs/adr/0114-releves-quotidiens-des-licences-en-ajout-seul.md) | [`licences.json`](../resources/donnees/licences.json) | `EtapesLicences`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Les métriques de licence sont suivies, visibles et historisées pendant toute la durée du contrat :
chaque jour, le nombre d'utilisateurs actifs et de sites actifs du tenant est relevé, et ce relevé n'est jamais modifié.

**Préparation.** Tenant neuf par scénario, sans site. Le relevé est pris comme le fait la tâche planifiée (une transaction pour
le tenant) : aucune route ne le déclenche. La tâche elle-même (tenants actifs, échec isolé) est éprouvée par
`ReleveLicencesPlanifieTest`.

```gherkin
# language: fr
Fonctionnalité: Historique des licences du tenant

  Contexte:
    Étant donné un tenant inscrit
```

## Relevé quotidien (ENF-16)

```gherkin
  Scénario: ENF-16 — Le relevé du jour figure à l'historique du tenant
    Étant donné le relevé quotidien des licences du tenant est pris
    Quand « administratrice du contrat » effectue « l'historique des licences » du jeu « licences »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].sitesActifs » vaut « 0 »

  Scénario: ENF-16 — Un second passage le même jour n'ajoute rien
    Étant donné le relevé quotidien des licences du tenant est pris
    Et le relevé quotidien des licences du tenant est pris
    Quand « administratrice du contrat » effectue « l'historique des licences » du jeu « licences »
    Alors le champ « $.elements » compte 1 élément

  Scénario: ENF-16 — Une période sans relevé rend un historique vide
    Étant donné le relevé quotidien des licences du tenant est pris
    Quand « administratrice du contrat » effectue « l'historique des licences d'une période ancienne » du jeu « licences »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément

  Scénario: ENF-16 — Une période inversée est refusée sur le premier jour
    Quand « administratrice du contrat » effectue « l'historique des licences d'une période inversée » du jeu « licences »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « du » avec le code « licences.intervalle.inverse »

  Scénario: ENF-16 — La console de la plateforme lit l'historique du tenant
    Étant donné le relevé quotidien des licences du tenant est pris
    Quand « opératrice de la plateforme » effectue « l'historique des licences par la console » du jeu « licences »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément
```

## Moindre privilège et isolement (ENF-11, ENF-24)

```gherkin
  Scénario: ENF-11 — Sans licences.lire, l'historique est refusé
    Quand « pilote » effectue « l'historique des licences » du jeu « licences »
    Alors la réponse a le statut 403

  Scénario: ENF-11 — Une session du tenant ne lit pas la route de la console
    Quand « administratrice du contrat » effectue « l'historique des licences par la console » du jeu « licences »
    Alors la réponse a le statut 403

  Scénario: ENF-24 — Un autre tenant ne voit aucun relevé de ce tenant
    Étant donné le relevé quotidien des licences du tenant est pris
    Quand « administratrice du contrat » d'un autre tenant effectue « l'historique des licences » du jeu « licences »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément
```
