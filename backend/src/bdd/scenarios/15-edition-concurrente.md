# 15 — Édition concurrente : lecture libre, seconde écriture refusée en nommant l'auteur

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-03 (DV-2.2) — story [VM-03](../../../docs/stories/VM-03.md), [ADR 0040](../../../docs/adr/0040-edition-concurrente-verrou-optimiste.md) ; agrégat pilote : l'antimicrobien (VM-01) | [`antimicrobiens.json`](../resources/donnees/antimicrobiens.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Un dossier se consulte pendant qu'un autre utilisateur l'édite ; une édition concurrente est
détectée (EF-03). La lecture n'est jamais bloquée : elle rend la version lue (`ETag`). Une écriture doit présenter la version
qu'elle a lue (`If-Match`) ; si quelqu'un a écrit entre-temps, elle est refusée en nommant l'auteur de la version courante, et
rien n'est écrit. Le même verrou optimiste sert les interventions, les notes, les listes de travail et les rapports
(fonctionnalités 09 à 12).

**Préparation.** Tenant neuf par scénario ; l'administratrice de la pharmacie ajoute la molécule (version 0).

```gherkin
# language: fr
Fonctionnalité: Édition concurrente détectée, lecture jamais bloquée

  Contexte:
    Étant donné un tenant inscrit
    Et « administratrice pharmacie » a effectué « l'ajout de PIP-TAZO » du jeu « antimicrobiens »
```

## Lecture libre et version lue (EF-03)

```gherkin
  Scénario: EF-03 — la lecture rend la version lue, sans rien verrouiller
    Quand « lectrice pharmacie » effectue « la lecture de PIP-TAZO » du jeu « antimicrobiens »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "0" »
    Et le champ « $.version » vaut « 0 »

  Scénario: EF-03 — une écriture sur la version lue est acceptée et rend la version suivante
    Quand « administratrice pharmacie » effectue « la nouvelle abréviation de PIP-TAZO sur la version lue » du jeu « antimicrobiens »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »
```

## Seconde écriture refusée (EF-03)

```gherkin
  Scénario: EF-03 — la seconde écriture sur la même version est refusée en nommant l'auteur, et rien n'est écrit
    Étant donné « collègue pharmacie » a effectué « une autre abréviation de PIP-TAZO sur la version lue » du jeu « antimicrobiens »
    Et « collègue pharmacie » se nomme « Pharm. Bruno Gagnon » dans l'organisme
    Quand « administratrice pharmacie » effectue « la nouvelle abréviation de PIP-TAZO sur la version lue » du jeu « antimicrobiens »
    Alors la réponse a le statut 409
    Et le champ « $.code » vaut « commun.conflit.modification-concurrente »
    Et le champ « $.auteur » vaut « Pharm. Bruno Gagnon »
    Et « lectrice pharmacie » effectue « la lecture de PIP-TAZO » du jeu « antimicrobiens »
    Et le champ « $.abreviation » vaut « PTZ »

  Scénario: EF-03 — après relecture, la saisie est acceptée sur la version courante
    Étant donné « collègue pharmacie » a effectué « une autre abréviation de PIP-TAZO sur la version lue » du jeu « antimicrobiens »
    Quand « administratrice pharmacie » effectue « la nouvelle abréviation de PIP-TAZO sur la version relue » du jeu « antimicrobiens »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "2" »

  Scénario: EF-03 — une écriture sans version lue est refusée
    Quand « administratrice pharmacie » effectue « la nouvelle abréviation de PIP-TAZO sans version lue » du jeu « antimicrobiens »
    Alors la réponse a le statut 428
    Et le champ « $.code » vaut « commun.conflit.version-requise »

  Scénario: EF-03 — une étiquette de version illisible est refusée sur l'en-tête
    Quand « administratrice pharmacie » effectue « la nouvelle abréviation de PIP-TAZO sur une étiquette faible » du jeu « antimicrobiens »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « If-Match » avec le code « commun.validation.format-invalide »
```
