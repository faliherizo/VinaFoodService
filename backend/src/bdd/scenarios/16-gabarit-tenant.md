# 16 — Gabarit de tenant alimentaire

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| ENF-35 (aucune référence fonctionnelle statique), EF-61 (paramètres configurables par l'organisation) — VF-00b, ADR [0106](../../../docs/adr/0106-gabarit-de-referentiels-applique-a-l-inscription.md) | [`gabarit.json`](../resources/donnees/gabarit.json) | `EtapesGabarit`, `EtapesCommunes` |

**Ce que le client attend.** Un nouveau donneur d'ordre ne part pas d'une page blanche : types de repas, unités, allergènes, causes
de pertes et autres référentiels des services alimentaires sont déjà proposés, et il les adapte ensuite. Ces listes sont les
siennes : aucun autre tenant ne les voit, et le logiciel n'en fige aucune.

```gherkin
# language: fr
Fonctionnalité: Gabarit de tenant alimentaire

  Contexte:
    Étant donné un tenant inscrit
```

## Le tenant naît avec les référentiels des services alimentaires (ENF-35, EF-61)

```gherkin
  Scénario: ENF-35 — Le tenant inscrit reçoit chaque type du gabarit
    Quand l'opératrice de la plateforme inscrit un donneur d'ordre
    Alors le nouveau tenant compte autant de catalogues que le gabarit a de types

  Plan du Scénario: EF-61 — Les valeurs initiales sont proposées dans l'ordre du gabarit
    Quand l'opératrice de la plateforme inscrit un donneur d'ordre
    Alors son catalogue « <catalogue> » propose ses valeurs initiales dans l'ordre du gabarit

    Exemples:
      | catalogue   |
      | type-repas  |
      | cause-perte |
```

## Refus et isolation (ENF-24)

```gherkin
  Scénario: ENF-24 — Les catalogues du nouveau tenant sont introuvables depuis un autre tenant
    Quand l'opératrice de la plateforme inscrit un donneur d'ordre
    Et le tenant de référence cherche le catalogue « type-repas » du nouveau tenant
    Alors la réponse a le statut 404

  Scénario: Une gestionnaire de tenant ne peut pas inscrire un donneur d'ordre
    Quand la gestionnaire de contrats tente d'inscrire un donneur d'ordre
    Alors la réponse a le statut 403
    Et aucun tenant n'a été inscrit sous ce nom
```
