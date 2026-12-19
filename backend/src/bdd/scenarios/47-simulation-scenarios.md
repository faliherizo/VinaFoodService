# 47 — Simulation de scénarios de menus et de production

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-28 (simuler des scénarios de menus et de production : impacts sur les coûts, les quantités, les inventaires et les pertes), ENF-11 (moindre privilège), ENF-24 (isolement) — [VF-20](../../../docs/stories/VF-20.md), [ADR 0151](../../../docs/adr/0151-simulation-de-scenarios-attribution-sequentielle-recalcul-a-la-lecture.md), [ADR 0152](../../../docs/adr/0152-port-publie-chiffrages-du-cout-de-revient.md) | [`simulations.json`](../resources/donnees/simulations.json), [`recommandations.json`](../resources/donnees/recommandations.json), [`menus.json`](../resources/donnees/menus.json), [`production.json`](../resources/donnees/production.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La conseillère en alimentation essaie un changement avant de le décider : plus ou moins de
présences, un mets remplacé, un prix ou une part qui change. Elle voit, sans que rien ne soit écrit dans le cycle, l'effet sur
les couverts, les portions, le coût, les achats et les pertes attendues, chaque fois expliqué par ses facteurs. Elle enregistre
ses scénarios, les relit recalculés sur les données du moment, en compare deux ou trois, et n'applique au cycle que les
remplacements de mets, sur la version lue.

**Préparation.** Le contexte du scénario 43 : le poulet à la crème, seul mets actif, est servi au dîner du jour 2 du cycle d'une
semaine commencé aujourd'hui (version 1 après la composition du dîner).

```gherkin
# language: fr
Fonctionnalité: Simulation de scénarios de menus et de production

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
    Et « pilote » a effectué « les référentiels de la production désignés » du jeu « production »
    Et « pilote » a effectué « la chambre froide du camp » du jeu « production »
    Et « pilote » a effectué « les types de repas de la production désignés pour le menu » du jeu « recommandations »
    Et « conseillère en alimentation » a effectué « le cycle d'une semaine au camp » du jeu « menus »
    Et « conseillère en alimentation » a effectué « le dîner du jour 2 » du jeu « recommandations »
```

## Simuler sans rien écrire (EF-28, ADR 0104)

```gherkin
  Scénario: EF-28 — Une hausse des présences est simulée sur la version lue, chaque indicateur comparé et les facteurs publiés
    Quand « conseillère en alimentation » effectue « la simulation d'une hausse des présences de 10 % » du jeu « simulations »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "1" »
    Et le champ « $.cycleId » vaut « ${cycle} »
    Et le champ « $.jours » vaut « 7 »
    Et le champ « $.montantsVisibles » vaut « true »
    Et le champ « $.indicateurs[?(@.code == 'COUT_TOTAL')].code » vaut « ["COUT_TOTAL"] »
    Et le champ « $.variations[0].nature » vaut « presences »
    Et le champ « $.facteurs[?(@.code == 'horizonJours')].valeur » vaut « ["7"] »
    Et le champ « $.facteurs[?(@.code == 'repartition')].valeur » vaut « ["popularite-observee"] »

  Scénario: EF-28 — La simulation n'écrit rien : le cycle reste à sa version
    Étant donné « conseillère en alimentation » a effectué « la simulation d'une hausse des présences de 10 % » du jeu « simulations »
    Quand « conseillère en alimentation » effectue « la lecture du cycle » du jeu « menus »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "1" »

  Scénario: EF-28 — Remplacer un mets par lui-même est refusé sur son champ
    Quand « conseillère en alimentation » effectue « la simulation d'un remplacement par le même mets » du jeu « simulations »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « variations[0].proposeId » avec le code « menu.simulation.remplacement-identique »

  Scénario: EF-28 — Au-delà de dix variations, la simulation est refusée
    Quand « conseillère en alimentation » effectue « la simulation de onze variations » du jeu « simulations »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « variations » avec le code « menu.simulation.variations-trop-nombreuses »
```

## Scénarios enregistrés, comparés, appliqués (EF-28, ADR 0151)

```gherkin
  Scénario: EF-28 — Un scénario enregistré figure à la liste du cycle et se relit recalculé
    Étant donné « conseillère en alimentation » a effectué « le scénario de hausse de 10 % » du jeu « simulations »
    Quand « conseillère en alimentation » effectue « la relecture du scénario » du jeu « simulations »
    Alors la réponse a le statut 200
    Et le champ « $.scenario.nom » vaut « Hausse de 10 % »
    Et le champ « $.variations[0].mode » vaut « POURCENTAGE »

  Scénario: EF-28 — La liste des scénarios du cycle est paginée
    Étant donné « conseillère en alimentation » a effectué « le scénario de hausse de 10 % » du jeu « simulations »
    Quand « gestionnaire de contrats » effectue « les scénarios du cycle » du jeu « simulations »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].nom » vaut « Hausse de 10 % »

  Scénario: EF-28 — Deux scénarios de la même période se comparent côte à côte
    Étant donné « conseillère en alimentation » a effectué « le scénario de hausse de 10 % » du jeu « simulations »
    Et « conseillère en alimentation » a effectué « le scénario de baisse de 5 couverts » du jeu « simulations »
    Quand « conseillère en alimentation » effectue « la comparaison des deux scénarios » du jeu « simulations »
    Alors la réponse a le statut 200
    Et le champ « $.simulations » compte 2 éléments

  Scénario: EF-28 — Un seul scénario ne se compare pas
    Étant donné « conseillère en alimentation » a effectué « le scénario de hausse de 10 % » du jeu « simulations »
    Quand « conseillère en alimentation » effectue « la comparaison d'un seul scénario » du jeu « simulations »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « ids » avec le code « menu.simulation.comparaison-invalide »

  Scénario: EF-28 — Un nom vide est refusé
    Quand « conseillère en alimentation » effectue « un scénario sans nom » du jeu « simulations »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « nom » avec le code « menu.simulation.nom-invalide »

  Scénario: EF-28 — Un scénario sans remplacement ne change rien au cycle et n'est pas appliqué
    Étant donné « conseillère en alimentation » a effectué « le scénario de hausse de 10 % » du jeu « simulations »
    Quand « conseillère en alimentation » effectue « l'application du scénario » du jeu « simulations »
    Alors la réponse a le statut 409
    Et le champ « $.code » vaut « menu.simulation.sans-changement »

  Scénario: EF-28 — Appliquer exige la version lue du cycle
    Étant donné « conseillère en alimentation » a effectué « le scénario de hausse de 10 % » du jeu « simulations »
    Quand « conseillère en alimentation » effectue « l'application du scénario sans version lue » du jeu « simulations »
    Alors la réponse a le statut 428
```

## Droits et isolement (ENF-11, ENF-24)

```gherkin
  Scénario: ENF-11 — Sans la permission d'écrire les menus, enregistrer est refusé
    Quand « gestionnaire de contrats » effectue « le scénario de hausse de 10 % » du jeu « simulations »
    Alors la réponse a le statut 403

  Scénario: ENF-11 — Sans la lecture des menus, simuler est refusé
    Quand « chef de cuisine » effectue « la simulation d'une hausse des présences de 10 % » du jeu « simulations »
    Alors la réponse a le statut 403

  Scénario: ENF-24 — Le cycle d'un autre tenant est introuvable
    Quand « conseillère en alimentation » d'un autre tenant effectue « la simulation d'une hausse des présences de 10 % » du jeu « simulations »
    Alors la réponse a le statut 404
```
