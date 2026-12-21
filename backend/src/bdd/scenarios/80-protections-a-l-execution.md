# 80 — Protections constatées à l'exécution

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| ENF-25 (protection de l'API), ENF-27 (secrets protégés au repos), ENF-28 (trace infalsifiable), ENF-29 (événements de sécurité suivis et clos) — [VF-62](../../../docs/stories/VF-62.md) | [`protection.json`](../resources/donnees/protection.json) | `EtapesProtection`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Une requête forgée n'apprend rien du système, un secret remis à un partenaire n'est lisible nulle part
dans la base, une trace modifiée se voit, et un accès anormal ouvre un événement que le responsable suit jusqu'à son rapport.

**Portée de la preuve.** L'accès anormal est la consultation répétée d'identifiants masqués. Aucun écran du produit ne démasque
aujourd'hui un identifiant : le scénario appelle la consignation comme le ferait un tel écran. La suite (ouverture, avis, suivi,
clôture) passe par l'API.

```gherkin
# language: fr
Fonctionnalité: Protections constatées à l'exécution

  Contexte:
    Étant donné un tenant inscrit
```

## Protection de l'API (ENF-25)

```gherkin
  Scénario: ENF-25 — Une réponse porte les en-têtes qui isolent le navigateur et interdisent la mise en cache
    Quand « pilote » consulte « /api/v1/referentiels/catalogues »
    Alors la réponse a le statut 200
    Et la réponse porte chaque en-tête de protection du jeu « protection »

  Scénario: ENF-25 — Une route que personne n'a déclarée est refusée, même à un utilisateur authentifié
    Quand « pilote » effectue « une route jamais déclarée » du jeu « protection »
    Alors la réponse a le statut 403
    Et la réponse est refusée avec le code « commun.securite.acces-refuse »

  Scénario: ENF-25 — Un corps illisible est refusé sans rien révéler du serveur
    Quand « pilote » effectue « un corps illisible » du jeu « protection »
    Alors la réponse a le statut 400
    Et l'en-tête « Content-Type » vaut « application/problem+json »
    Et la réponse ne contient pas « Exception »
    Et la réponse ne contient pas « jackson »
```

## Secrets au repos (ENF-27)

```gherkin
  Scénario: ENF-27 — Le jeton remis à l'annuaire du client n'est écrit en clair nulle part dans la base
    Étant donné « pilote » a effectué « l'émission du jeton SCIM » du jeu « protection »
    Alors la valeur retenue sous « jetonScim » ne figure dans aucune table de la base
```

## Trace (ENF-28)

```gherkin
  Scénario: ENF-28 — Une entrée du journal réécrite dans la base est dénoncée par la vérification de la chaîne
    Étant donné « pilote » a effectué « un catalogue créé » du jeu « protection »
    Quand « pilote » effectue « la vérification du journal » du jeu « protection »
    Alors le champ « $.estIntegre » vaut « true »
    Et l'auteur de la première entrée du journal est réécrit directement dans la base
    Quand « pilote » effectue « la vérification du journal » du jeu « protection »
    Alors le champ « $.estIntegre » vaut « false »
    Et le champ « $.premierRangAltere » vaut « 1 »
```

## Événement de sécurité (ENF-29)

```gherkin
  Scénario: ENF-29 — Un accès anormal ouvre un seul événement, prépare l'avis au responsable et se suit jusqu'à son rapport
    Étant donné « pilote » a effectué « un seuil de trois démasquages par heure » du jeu « protection »
    Et « pilote » a effectué « le destinataire des avis de sécurité » du jeu « protection »
    Et « acteur-curieux » a démasqué 5 identifiants en une heure
    Quand « pilote » effectue « le registre des événements » du jeu « protection »
    Alors le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].statut » vaut « OUVERT »
    Et le champ « $.elements[0].acteurEnCause » vaut « acteur-curieux »
    Quand « pilote » effectue « les avis préparés » du jeu « protection »
    Alors le champ « $.elements[0].type » vaut « EVENEMENT_SECURITE »
    Étant donné « pilote » a effectué « les rubriques de l'événement » du jeu « protection »
    Et « pilote » a effectué « la clôture de l'événement » du jeu « protection »
    Quand « pilote » effectue « l'événement » du jeu « protection »
    Alors le champ « $.statut » vaut « CLOS »
    Et le champ « $.rapport.causes » vaut « Session partagée »

  Scénario: ENF-29 — Sous le seuil de l'organisation, aucun événement n'est ouvert
    Étant donné « acteur-ordinaire » a démasqué 2 identifiants en une heure
    Quand « pilote » effectue « le registre des événements » du jeu « protection »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 0 »
```
