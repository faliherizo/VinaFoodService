# 17 — Régions, sites et lieux de stockage

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-61 (paramètres de l'organisation), ENF-35 (aucune référence statique), ENF-24 (isolement) — [VF-01a](../../../docs/stories/VF-01a.md) | [`structure.json`](../resources/donnees/structure.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le donneur d'ordre décrit où il nourrit ses travailleurs : des régions, des sites situés dans leur
fuseau horaire avec leur capacité, et dans chaque site des lieux de stockage (sec, réfrigéré, congélateur). Les types viennent de
ses propres catalogues ; aucun autre donneur d'ordre ne voit sa structure.

**Préparation.** Tenant neuf par scénario ; la pilote crée la région Nord.

```gherkin
# language: fr
Fonctionnalité: Régions, sites et lieux de stockage

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « la région Nord » du jeu « structure »
```

## Régions et sites (EF-61)

```gherkin
  Scénario: EF-61 — La gestionnaire de contrats lit les régions du tenant
    Quand « gestionnaire de contrats » effectue « la liste des régions » du jeu « structure »
    Alors la réponse a le statut 200
    Et le champ « $[0].code » vaut « NORD »

  Scénario: EF-61 — Le site est implanté dans sa région, avec son fuseau et sa capacité
    Étant donné « pilote » a effectué « le camp implanté dans la région Nord » du jeu « structure »
    Quand « gestionnaire de contrats » effectue « la liste des sites » du jeu « structure »
    Alors la réponse a le statut 200
    Et le champ « $[0].regionId » vaut « ${region} »
    Et le champ « $[0].fuseau » vaut « America/Edmonton »
    Et le champ « $[0].capacite » vaut « 240 »

  Scénario: Un site créé sans fuseau prend celui de la plateforme
    Étant donné « pilote » a effectué « le camp sans fuseau » du jeu « structure »
    Quand « gestionnaire de contrats » effectue « la liste des sites » du jeu « structure »
    Alors le champ « $[0].fuseau » vaut « America/Toronto »

  Scénario: Un fuseau qui ignore l'heure avancée est refusé, en nommant le champ
    Quand « pilote » effectue « le camp au fuseau inconnu » du jeu « structure »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « fuseau » avec le code « organisation.fuseau-invalide »
```

## Lieux de stockage typés par un catalogue du tenant (ENF-35)

```gherkin
  Scénario: ENF-35 — Le lieu de stockage porte un type du catalogue que le tenant a désigné
    Étant donné « pilote » a effectué « le camp implanté dans la région Nord » du jeu « structure »
    Et « pilote » a effectué « les types de lieu de stockage désignés » du jeu « structure »
    Et « pilote » a effectué « la chambre froide du camp » du jeu « structure »
    Quand « gestionnaire de contrats » effectue « la liste des lieux du camp » du jeu « structure »
    Alors la réponse a le statut 200
    Et le champ « $[0].code » vaut « FROID »
    Et le champ « $[0].typeId » vaut « ${refrigere} »
```

## Refus et isolement (ENF-24)

```gherkin
  Scénario: ENF-24 — Les régions d'un tenant sont invisibles depuis un autre
    Quand « gestionnaire de contrats » d'un autre tenant effectue « la liste des régions » du jeu « structure »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 0 élément

  Scénario: ENF-24 — Les lieux d'un site sont introuvables depuis un autre tenant
    Étant donné « pilote » a effectué « le camp implanté dans la région Nord » du jeu « structure »
    Quand « gestionnaire de contrats » d'un autre tenant effectue « la liste des lieux du camp » du jeu « structure »
    Alors la réponse a le statut 404

  Scénario: La gestionnaire de contrats ne crée pas de région
    Quand « gestionnaire de contrats » effectue « la région Nord » du jeu « structure »
    Alors la réponse a le statut 403
```
