# 15 — Édition concurrente : lecture libre, seconde écriture refusée en nommant l'auteur

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| ENF-05 (intégrité des données de configuration) — [ADR 0040](../../../docs/adr/0040-edition-concurrente-verrou-optimiste.md) ; agrégat témoin : un catalogue du référentiel | [`edition.json`](../resources/donnees/edition.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Une fiche se consulte pendant qu'un autre utilisateur l'édite ; une édition concurrente est détectée.
La lecture n'est jamais bloquée : elle rend la version lue (`ETag`). Une écriture doit présenter la version qu'elle a lue
(`If-Match`) ; si quelqu'un a écrit entre-temps, elle est refusée en nommant l'auteur de la version courante, et rien n'est écrit.
Le même verrou servira les recettes, les menus et les commandes (lot A).

**Préparation.** Tenant neuf par scénario ; l'administratrice des référentiels ajoute le catalogue (version 0).

```gherkin
# language: fr
Fonctionnalité: Édition concurrente détectée, lecture jamais bloquée

  Contexte:
    Étant donné un tenant inscrit
    Et « administratrice des référentiels » a effectué « l'ajout du catalogue des types de repas » du jeu « edition »
```

## Lecture libre et version lue

```gherkin
  Scénario: La lecture rend la version lue, sans rien verrouiller
    Quand « lectrice des référentiels » effectue « la lecture du catalogue » du jeu « edition »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "0" »
    Et le champ « $.version » vaut « 0 »

  Scénario: Une écriture sur la version lue est acceptée et rend la version suivante
    Quand « administratrice des référentiels » effectue « le nouveau libellé sur la version lue » du jeu « edition »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »
```

## Seconde écriture refusée

```gherkin
  Scénario: La seconde écriture sur la même version est refusée en nommant l'auteur, et rien n'est écrit
    Étant donné « collègue des référentiels » a effectué « un autre libellé sur la version lue » du jeu « edition »
    Et « collègue des référentiels » se nomme « Bruno Gagnon » dans l'organisme
    Quand « administratrice des référentiels » effectue « le nouveau libellé sur la version lue » du jeu « edition »
    Alors la réponse a le statut 409
    Et le champ « $.code » vaut « commun.conflit.modification-concurrente »
    Et le champ « $.auteur » vaut « Bruno Gagnon »
    Et « lectrice des référentiels » effectue « la lecture du catalogue » du jeu « edition »
    Et le champ « $.libelles.fr-CA » vaut « Repas »

  Scénario: Après relecture, la saisie est acceptée sur la version courante
    Étant donné « collègue des référentiels » a effectué « un autre libellé sur la version lue » du jeu « edition »
    Quand « administratrice des référentiels » effectue « le nouveau libellé sur la version relue » du jeu « edition »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "2" »

  Scénario: Une écriture sans version lue est refusée
    Quand « administratrice des référentiels » effectue « le nouveau libellé sans version lue » du jeu « edition »
    Alors la réponse a le statut 428
    Et le champ « $.code » vaut « commun.conflit.version-requise »

  Scénario: Une étiquette de version illisible est refusée sur l'en-tête
    Quand « administratrice des référentiels » effectue « le nouveau libellé sur une étiquette faible » du jeu « edition »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « If-Match » avec le code « commun.validation.format-invalide »
```
