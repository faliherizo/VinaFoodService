# 24 — Fédération du tenant : jeton SCIM, groupes provisionnés, second facteur de l'administration

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| ENF-08 (fédération et provisionnement), ENF-09 (rôles par les groupes), ENF-10 (second facteur), ENF-11 (refus par défaut) — [VF-26](../../../docs/stories/VF-26.md), [ADR 0111](../../../docs/adr/0111-provisionnement-scim-par-tenant-groupes-et-second-facteur-de-l-administration.md) | [`federation-scim.json`](../resources/donnees/federation-scim.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le répertoire du client (Entra ID) crée, modifie et désactive les comptes de l'organisation par
SCIM, avec un jeton que l'administration émet et révoque. Les rôles sont donnés par les groupes du répertoire. Les fonctions
d'administration peuvent exiger un second facteur, sans que l'administration puisse s'en exclure elle-même.

**Préparation.** Tenant neuf par scénario. Les profils ouvrent une session sans preuve de second facteur. Le point `/scim/v2`,
qui exige le jeton SCIM et non une session, est éprouvé par `ScimControllerTest` (cycle Entra complet).

```gherkin
# language: fr
Fonctionnalité: Fédération du tenant, jeton SCIM et second facteur de l'administration

  Contexte:
    Étant donné un tenant inscrit
```

## Jeton SCIM (ENF-08)

```gherkin
  Scénario: ENF-08 — Le jeton émis n'est rendu qu'une fois ; seul son état se relit
    Quand « pilote » effectue « l'émission du jeton SCIM » du jeu « federation-scim »
    Alors la réponse a le statut 201
    Et l'en-tête « Cache-Control » vaut « no-store »
    Et « pilote » effectue « l'état du jeton SCIM » du jeu « federation-scim »
    Et le champ « $.actif » vaut « true »
    Et la réponse ne contient pas « jeton »

  Scénario: ENF-08 — Le jeton révoqué n'est plus actif
    Étant donné « pilote » a effectué « l'émission du jeton SCIM » du jeu « federation-scim »
    Quand « pilote » effectue « la révocation du jeton SCIM » du jeu « federation-scim »
    Alors la réponse a le statut 204
    Et « pilote » effectue « l'état du jeton SCIM » du jeu « federation-scim »
    Et le champ « $.actif » vaut « false »

  Scénario: ENF-11 — Sans identite.administrer, l'état se lit mais le jeton ne s'émet pas
    Quand « collègue de l'organisation » effectue « l'émission du jeton SCIM » du jeu « federation-scim »
    Alors la réponse a le statut 403
    Et « collègue de l'organisation » effectue « l'état du jeton SCIM » du jeu « federation-scim »
    Et la réponse a le statut 200

  Scénario: ENF-11 — Sans identite.lire, l'état du jeton est refusé
    Quand « lectrice des référentiels » effectue « l'état du jeton SCIM » du jeu « federation-scim »
    Alors la réponse a le statut 403
```

## Groupes provisionnés (ENF-09)

```gherkin
  Scénario: ENF-09 — Aucun groupe n'existe tant que le répertoire du client n'en a pas poussé
    Quand « pilote » effectue « la lecture des groupes provisionnés » du jeu « federation-scim »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément

  Scénario: ENF-09 — Lier des rôles à un groupe inconnu est refusé
    Quand « pilote » effectue « les rôles d'un groupe inconnu » du jeu « federation-scim »
    Alors la réponse a le statut 404
    Et le champ « $.code » vaut « identite.scim.groupe-introuvable »
```

## Second facteur de l'administration (ENF-10)

```gherkin
  Scénario: ENF-10 — Exiger le second facteur depuis une session qui n'en porte pas la preuve est refusé, et rien ne change
    Quand « pilote » effectue « le second facteur exigé pour l'administration » du jeu « federation-scim »
    Alors la réponse a le statut 422
    Et le champ « $.code » vaut « identite.protection.second-facteur-requis »
    Et « pilote » effectue « la protection de l'administration » du jeu « federation-scim »
    Et le champ « $.secondFacteurExige » vaut « false »

  Scénario: ENF-10 — Une preuve illisible est refusée en nommant son champ
    Quand « pilote » effectue « une preuve de second facteur illisible » du jeu « federation-scim »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « preuve » avec le code « identite.protection.preuve-invalide »
```
