# 77 — Contrat publié de l'API : protocole, sécurité et limites

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| ENF-03 (API documentée : protocoles, fonctions, limites, sécurisation) — [VF-62](../../../docs/stories/VF-62.md) | [`contrat-api.json`](../resources/donnees/contrat-api.json) | `EtapesContratApi`, `EtapesConnexion`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Un intégrateur lit le contrat et sait comment se connecter, ce qu'il peut appeler, sous quelle forme
lire une erreur et quelles limites respecter. Ce que le contrat annonce est ce que l'API fait : chaque opération publiée est
demandée ici sans jeton, et seules celles d'une liste fermée, chacune avec son motif, répondent.

**Preuves voisines.** Le contrat versionné ([`docs/api/openapi.json`](../../../docs/api/openapi.json)) est comparé au code par
`ContratApiDocumentationTest`.

```gherkin
# language: fr
Fonctionnalité: Contrat publié de l'API

  Contexte:
    Étant donné un tenant inscrit
```

## Contrat et sécurité (ENF-03)

```gherkin
  Scénario: ENF-03 — Le contrat est publié au format OpenAPI 3.1 et dit comment s'authentifier, lire une erreur et respecter les limites
    Quand « sans jeton » consulte « /v3/api-docs »
    Alors la réponse a le statut 200
    Et le champ « $.openapi » vaut « 3.1.0 »
    Et le champ « $.info.title » vaut « API de VinaFoodService »
    Et le champ « $.components.securitySchemes.jeton.scheme » vaut « bearer »
    Et le champ « $.security » compte 1 élément
    Et la présentation du contrat annonce chaque point du jeu « contrat-api »

  Scénario: ENF-03 — Chaque opération publiée exige un jeton, sauf une liste fermée d'opérations publiques
    Quand chaque opération du contrat publié est demandée sans jeton
    Alors seules les opérations publiques du jeu « contrat-api » répondent autrement que par un refus d'authentification
```

## Limites (ENF-03)

```gherkin
  Scénario: ENF-03 — Une page au-delà de la taille annoncée est refusée sur son champ, au format d'erreur publié
    Quand « chef de cuisine » effectue « une page de 101 éléments » du jeu « contrat-api »
    Alors la réponse a le statut 400
    Et l'en-tête « Content-Type » vaut « application/problem+json »
    Et l'erreur nomme le champ « taille » avec le code « commun.pagination.taille-invalide »

  Scénario: ENF-03 — Au-delà de la fréquence permise, l'API dit combien de temps attendre
    Quand la politique de mot de passe de l'organisation est demandée au-delà du quota par minute
    Alors la réponse a le statut 429
    Et l'en-tête « Retry-After » annonce un délai d'au plus 60 secondes
```
