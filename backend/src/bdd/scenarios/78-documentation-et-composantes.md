# 78 — Documentation remise au client : architecture, données, composantes tierces, aide

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| ENF-01 (composants de l'architecture décrits), ENF-06 (composantes tierces inventoriées), ENF-07 (dictionnaire de données complet), ENF-22 (documentation indexée et aide en français) — [VF-62](../../../docs/stories/VF-62.md) | [`documentation.json`](../resources/donnees/documentation.json) | `EtapesDocumentation` |

**Ce que le client attend.** Les documents remis décrivent le produit tel qu'il est, pas tel qu'il était : le dictionnaire nomme
chaque table et chaque colonne de la base, l'inventaire nomme chaque bibliothèque livrée avec sa licence, l'architecture nomme chaque
service de l'hébergeur que le déploiement utilise. Ajouter l'un sans l'autre fait échouer ce scénario.

**Ce que ce scénario ne prouve pas.** L'exactitude d'une vue d'architecture ou la clarté d'un texte se jugent en revue ; voir la
liste [`exigences.json`](../resources/exigences/exigences.json).

```gherkin
# language: fr
Fonctionnalité: Documentation remise au client, confrontée au produit
```

## Architecture (ENF-01)

```gherkin
  Scénario: ENF-01 — Chaque service de l'hébergeur que le déploiement utilise est décrit, et chaque module a sa page
    Quand les services de l'hébergeur utilisés par le déploiement sont relevés
    Alors chacun est décrit parmi les composants de l'architecture, selon le jeu « documentation »
    Et chaque module du produit a sa page au dictionnaire
```

## Composantes tierces (ENF-06)

```gherkin
  Scénario: ENF-06 — Chaque bibliothèque livrée est inventoriée avec sa version et sa licence
    Quand les dépendances livrées du serveur et du client web sont relevées
    Alors chacune figure à l'inventaire des composantes tierces avec sa version et sa licence
```

## Dictionnaire de données (ENF-07)

```gherkin
  Scénario: ENF-07 — Le dictionnaire décrit exactement la base réelle, et relie chaque opération de l'API
    Quand les tables et les colonnes de la base sont relevées
    Alors le dictionnaire de données décrit exactement ces tables et ces colonnes
    Et chaque opération du contrat d'API figure au dictionnaire
```

## Documentation et aide (ENF-22)

```gherkin
  Scénario: ENF-22 — L'index mène à chaque document annoncé et couvre les sujets attendus
    Quand l'index de la documentation est lu
    Alors chaque document annoncé existe
    Et l'index couvre chaque sujet du jeu « documentation »

  Scénario: ENF-22 — Chaque écran a son aide, en français et en anglais
    Alors l'aide de chaque écran, en français et en anglais, a un objet et des étapes
```
