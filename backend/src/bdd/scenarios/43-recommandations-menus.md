# 43 — Recommandations de menus expliquées ; réemploi des surplus ; décisions tracées

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-26 (recommander des choix de menus selon la période, les événements et le site), EF-48 (repérer les surplus et proposer leur réemploi), EF-49 (optimiser les ingrédients communs : le calcul du gain est couvert par les essais d'intégration du menu, le jeu n'ayant qu'un mets actif), ENF-11 (moindre privilège), ENF-24 (isolement) — [VF-19](../../../docs/stories/VF-19.md), [ADR 0143](../../../docs/adr/0143-recommandations-de-menus-strategies-gloutonnes-bornees-decisions-tracees.md), [ADR 0144](../../../docs/adr/0144-reemploi-des-surplus-propositions-datees-sans-ecriture-du-cycle.md) | [`recommandations.json`](../resources/donnees/recommandations.json), [`menus.json`](../resources/donnees/menus.json), [`production.json`](../resources/donnees/production.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La conseillère en alimentation reçoit des propositions de changement de ses cycles, chacune
expliquée par ses facteurs, et décide : elle accepte ou elle refuse avec un motif ; la décision est tracée et une proposition
décidée n'est plus proposée. Un surplus laissé en cuisine est proposé à un repas prochain qui sert le même mets ; sinon, on
lui dit de le congeler avant sa date limite. Le chef voit le réemploi au registre des surplus.

**Préparation.** Le contexte du scénario 34 (poulet à la crème actif au camp, référentiels de la production, chambre froide) ;
le catalogue des types de repas de la production est aussi désigné pour le menu ; un cycle d'une semaine commence aujourd'hui
et sert le poulet à la crème au dîner du jour 2 (demain).

```gherkin
# language: fr
Fonctionnalité: Recommandations de menus, réemploi des surplus et décisions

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

## Réemploi des surplus (EF-48)

```gherkin
  Scénario: EF-48 — Un surplus laissé aujourd'hui est proposé au prochain repas qui sert le même mets, expliqué
    Étant donné « chef de cuisine » a effectué « le surplus de poulet laissé aujourd'hui » du jeu « recommandations »
    Quand « conseillère en alimentation » effectue « les propositions de réemploi » du jeu « recommandations »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "1" »
    Et le champ « $.strategie » vaut « reemploi-surplus »
    Et le champ « $.propositions » compte 1 élément
    Et le champ « $.propositions[0].jour » vaut « 2 »
    Et le champ « $.propositions[0].date » vaut « ${aujourdhui+1} »
    Et le champ « $.propositions[0].datee » vaut « true »
    Et le champ « $.propositions[0].propose.nom » vaut « Poulet à la crème »
    Et le champ « $.propositions[0].facteurs[?(@.code == 'memeMets')].valeur » vaut « ["true"] »
    Et le champ « $.propositions[0].facteurs[?(@.code == 'reglesRespectees')].valeur » vaut « ["true"] »

  Scénario: EF-48 — Le réemploi accepté est tracé sans modifier le cycle, et le registre le dit accepté
    Étant donné « chef de cuisine » a effectué « le surplus de poulet laissé aujourd'hui » du jeu « recommandations »
    Et « conseillère en alimentation » a effectué « les propositions de réemploi » du jeu « recommandations »
    Et « conseillère en alimentation » a effectué « l'acceptation du réemploi » du jeu « recommandations »
    Quand « conseillère en alimentation » effectue « les réemplois du registre » du jeu « recommandations »
    Alors la réponse a le statut 200
    Et le champ « $.cycleId » vaut « ${cycle} »
    Et le champ « $.reemplois[0].etat » vaut « ACCEPTE »
    Et le champ « $.reemplois[0].jourCycle » vaut « 2 »

  Scénario: EF-48 — Accepter rend la version du cycle, inchangée, et la décision figure au cycle
    Étant donné « chef de cuisine » a effectué « le surplus de poulet laissé aujourd'hui » du jeu « recommandations »
    Et « conseillère en alimentation » a effectué « les propositions de réemploi » du jeu « recommandations »
    Quand « conseillère en alimentation » effectue « l'acceptation du réemploi » du jeu « recommandations »
    Alors la réponse a le statut 201
    Et le champ « $.version » vaut « 1 »

  Scénario: EF-48 — Une proposition décidée n'est plus proposée
    Étant donné « chef de cuisine » a effectué « le surplus de poulet laissé aujourd'hui » du jeu « recommandations »
    Et « conseillère en alimentation » a effectué « les propositions de réemploi » du jeu « recommandations »
    Et « conseillère en alimentation » a effectué « le refus motivé du réemploi » du jeu « recommandations »
    Quand « conseillère en alimentation » effectue « les propositions de réemploi » du jeu « recommandations »
    Alors la réponse a le statut 200
    Et le champ « $.propositions » compte 0 élément

  Scénario: EF-48 — Le refus exige un motif
    Étant donné « chef de cuisine » a effectué « le surplus de poulet laissé aujourd'hui » du jeu « recommandations »
    Et « conseillère en alimentation » a effectué « les propositions de réemploi » du jeu « recommandations »
    Quand « conseillère en alimentation » effectue « le refus du réemploi sans motif » du jeu « recommandations »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « menu.recommandation.motif-requis »

  Scénario: EF-48 — Le registre lit le réemploi proposé, daté
    Étant donné « chef de cuisine » a effectué « le surplus de poulet laissé aujourd'hui » du jeu « recommandations »
    Quand « conseillère en alimentation » effectue « les réemplois du registre » du jeu « recommandations »
    Alors la réponse a le statut 200
    Et le champ « $.reemplois[0].etat » vaut « PROPOSE »
    Et le champ « $.reemplois[0].date » vaut « ${aujourdhui+1} »
```

## Stratégies, période et refus (EF-26, EF-49, ADR 0104)

```gherkin
  Scénario: EF-49 — Les ingrédients communs publient l'analyse, sans proposition quand aucun mets n'en partage davantage
    Quand « conseillère en alimentation » effectue « les propositions d'ingrédients communs » du jeu « recommandations »
    Alors la réponse a le statut 200
    Et le champ « $.strategies » compte 3 éléments
    Et le champ « $.propositions » compte 0 élément
    Et le champ « $.facteurs[?(@.code == 'horizonJours')].valeur » vaut « ["7"] »
    Et le champ « $.facteurs[?(@.code == 'denreesAvant')].valeur » vaut « ["1"] »

  Scénario: EF-26 — Les mets appréciés publient la saison observée
    Quand « conseillère en alimentation » effectue « les propositions de mets appréciés » du jeu « recommandations »
    Alors la réponse a le statut 200
    Et le champ « $.facteurs[?(@.code == 'saisonJours')].valeur » vaut « ["28"] »

  Scénario: EF-26 — Un horizon au-delà de 28 jours est refusé sur son champ
    Quand « conseillère en alimentation » effectue « les propositions sur 40 jours » du jeu « recommandations »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « horizonJours » avec le code « menu.recommandation.horizon-invalide »

  Scénario: EF-26 — Une stratégie inconnue est refusée sur son champ
    Quand « conseillère en alimentation » effectue « les propositions d'une stratégie inconnue » du jeu « recommandations »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « strategie » avec le code « menu.recommandation.strategie-inconnue »

  Scénario: EF-26 — Une proposition inconnue ou périmée est refusée
    Quand « conseillère en alimentation » effectue « l'acceptation d'une proposition inconnue » du jeu « recommandations »
    Alors la réponse a le statut 409

  Scénario: EF-26 — Décider exige la version lue du cycle
    Quand « conseillère en alimentation » effectue « l'acceptation sans version lue » du jeu « recommandations »
    Alors la réponse a le statut 428

  Scénario: EF-26 — Sans la permission d'écrire les menus, décider est refusé
    Quand « gestionnaire de contrats » effectue « l'acceptation d'une proposition inconnue » du jeu « recommandations »
    Alors la réponse a le statut 403

  Scénario: EF-26 — Sans la lecture des menus, les propositions sont refusées
    Quand « chef de cuisine » effectue « les propositions d'ingrédients communs » du jeu « recommandations »
    Alors la réponse a le statut 403

  Scénario: EF-26 — Le cycle d'un autre tenant est introuvable
    Quand « conseillère en alimentation » d'un autre tenant effectue « les propositions d'ingrédients communs » du jeu « recommandations »
    Alors la réponse a le statut 404
```
