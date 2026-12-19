# 58 — Menu du jour de l'espace résident

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-58 (espace résident sur téléphone), EF-03 (allergènes des mets), ENF-11 (moindre privilège) — [VF-42](../../../docs/stories/VF-42.md), [ADR 0170](../../../docs/adr/0170-menu-du-jour-du-resident-et-repartition-par-popularite-dans-la-simulation.md) | [`menu-du-jour.json`](../resources/donnees/menu-du-jour.json), [`menus.json`](../resources/donnees/menus.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le résident lit sur son téléphone le menu du jour de son site : les repas servis, les plats offerts
et leurs allergènes. Seul un menu approuvé par la gestion de contrats lui est montré ; un menu encore en préparation ne l'est pas.
Il change de jour dans une fenêtre d'une semaine autour d'aujourd'hui. Il ne voit ni coût, ni cycle, ni personne, et il ne lit que
les sites de sa portée.

**Préparation.** Le contexte du scénario 31 : le poulet à la crème, actif, est servi au dîner du jour 1 du cycle d'une semaine
commencé aujourd'hui au camp ; le cycle est soumis puis approuvé. Le « résident du camp » ne détient que `menu.consulter-jour`.

```gherkin
# language: fr
Fonctionnalité: Menu du jour de l'espace résident

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le fournisseur Distribution Nord » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « conseillère en alimentation » a effectué « l'article DN-44120 du fournisseur » du jeu « catalogue »
    Et « gestionnaire de contrats » a effectué « la première liste de prix » du jeu « prix-contrats »
    Et « gestionnaire de contrats » a effectué « le contrat CA-2026-014 » du jeu « prix-contrats »
    Et « pilote » a effectué « les catalogues de la recette désignés » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « le poulet à la crème » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « le brouillon complet » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « l'activation de la version 1 » du jeu « recettes »
    Et « pilote » a effectué « les types de repas désignés » du jeu « menus »
    Et « conseillère en alimentation » a effectué « le cycle d'une semaine au camp » du jeu « menus »
    Et « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
```

## Menu approuvé du jour (EF-58, EF-03)

```gherkin
  Scénario: EF-58 — Le résident lit le dîner approuvé d'aujourd'hui, sans coût ni cycle
    Étant donné « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Et « gestionnaire de contrats » a effectué « l'approbation du cycle soumis » du jeu « menus »
    Quand « résident du camp » effectue « le menu du jour du camp » du jeu « menu-du-jour »
    Alors la réponse a le statut 200
    Et le champ « $.site.id » vaut « ${camp} »
    Et le champ « $.jour » vaut « ${aujourdhui} »
    Et le champ « $.publie » vaut « true »
    Et le champ « $.repas » compte 1 élément
    Et le champ « $.repas[0].typeRepasId » vaut « ${diner} »
    Et le champ « $.repas[0].mets[0].recetteId » vaut « ${recette} »
    Et le champ « $.repas[0].mets[0].nom » vaut « Poulet à la crème »
    Et la réponse ne contient pas « cout »
    Et la réponse ne contient pas « cycleId »

  Scénario: EF-58 — Sans site ni date, le menu est celui du premier site consultable, aujourd'hui
    Étant donné « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Et « gestionnaire de contrats » a effectué « l'approbation du cycle soumis » du jeu « menus »
    Quand « résident du camp » effectue « le menu du jour sans site ni date » du jeu « menu-du-jour »
    Alors la réponse a le statut 200
    Et le champ « $.site.id » vaut « ${camp} »
    Et le champ « $.sites » compte 1 élément
```

## Menu non publié (EF-58)

```gherkin
  Scénario: EF-58 — Un cycle composé mais non approuvé n'est pas montré au résident
    Quand « résident du camp » effectue « le menu du jour du camp » du jeu « menu-du-jour »
    Alors la réponse a le statut 200
    Et le champ « $.publie » vaut « false »
    Et le champ « $.repas » compte 0 élément
    Et la réponse ne contient pas « Poulet à la crème »

  Scénario: EF-58 — Un jour du cycle approuvé sans repas composé ne montre aucun repas
    Étant donné « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Et « gestionnaire de contrats » a effectué « l'approbation du cycle soumis » du jeu « menus »
    Quand « résident du camp » effectue « le menu de demain au camp » du jeu « menu-du-jour »
    Alors la réponse a le statut 200
    Et le champ « $.repas » compte 0 élément
```

## Fenêtre et portée (ENF-11)

```gherkin
  Scénario: EF-58 — Un jour hors de la fenêtre d'une semaine est refusé sur son champ
    Quand « résident du camp » effectue « le menu du camp dans deux semaines » du jeu « menu-du-jour »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « jour » avec le code « menu.menu-du-jour.jour-hors-fenetre »

  Scénario: ENF-11 — Un site hors de la portée du résident rend 404
    Quand « résident du camp » effectue « le menu d'un site inconnu » du jeu « menu-du-jour »
    Alors la réponse a le statut 404

  Scénario: ENF-11 — Sans la permission de consulter le menu du jour, la lecture est refusée
    Quand « résidente » effectue « le menu du jour du camp » du jeu « menu-du-jour »
    Alors la réponse a le statut 403
```
