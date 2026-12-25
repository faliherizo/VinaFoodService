# 98 — Pertes par cause et par catégorie ; faits attribués au prestataire en vigueur à leur date

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-50 (causes de pertes identifiées, catégorisées et analysées), EF-14 (consolidation par prestataire) — [VF-98](../../../docs/stories/VF-98.md), [ADR 0207](../../../docs/adr/0207-faits-des-rapports-attribues-au-prestataire-en-vigueur-a-leur-date.md) | [`pilotage.json`](../resources/donnees/pilotage.json), [`production.json`](../resources/donnees/production.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le gestionnaire analyse les pertes par cause et par catégorie, deux référentiels du tenant, dans le
rapport des pertes valorisées, son filtre et son export. Quand un site change de prestataire, chaque jour de coût ou de perte va au
prestataire qui desservait le site ce jour-là, jamais à celui d'aujourd'hui pour toute la période.

**Préparation.** Tenant neuf par scénario ; le contexte du scénario 36 jusqu'au dîner d'hier inscrit au camp, puis la perte de
3 portions du poulet à la crème (catégorie « Retours de cabarets », cause « Refus des usagers »). Le camp passe hier d'Aurore
traiteur à Relève du nord. Le découpage en tranches, la part du prestataire rattaché et la borne de 48 tranches sont éprouvés par
`AffectationsPrestatairesTest`, `RapportsParCauseEtPrestatairePilotageTest` et `PilotageControllerTest`.

```gherkin
# language: fr
Fonctionnalité: Pertes par cause et prestataire à la date du fait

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
    Et « chef de cuisine » a effectué « la production du dîner d'hier » du jeu « production »
    Et « chef de cuisine » a effectué « la perte de 3 portions » du jeu « production »
    Et « pilote » a effectué « la relève du prestataire du camp hier » du jeu « pilotage »
```

## Analyse par cause et par catégorie (EF-50)

```gherkin
  Scénario: EF-50 — Les pertes du mois se regroupent par cause du tenant
    Quand « gestionnaire de contrats » effectue « les pertes du mois par cause » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.axe » vaut « CAUSE »
    Et le champ « $.lignes.elements » compte 1 élément
    Et le champ « $.lignes.elements[0].cle » vaut « ${refus} »
    Et le champ « $.lignes.elements[0].libelle » vaut « Refus des usagers »
    Et le champ « $.lignes.elements[0].quantiteA » vaut « 3 »

  Scénario: EF-50 — Les pertes du mois se regroupent par catégorie du tenant
    Quand « gestionnaire de contrats » effectue « les pertes du mois par catégorie » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements[0].cle » vaut « ${retours} »
    Et le champ « $.lignes.elements[0].libelle » vaut « Retours de cabarets »

  Scénario: EF-50 — L'export des pertes nomme l'axe et la cause
    Quand « gestionnaire de contrats » effectue « l'export CSV des pertes par cause » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et la réponse contient « Cause de perte »
    Et la réponse contient « Refus des usagers »

  Scénario: EF-50 — La cause ne s'applique qu'aux pertes
    Quand « gestionnaire de contrats » effectue « les portions servies du mois par cause » du jeu « pilotage »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « axe » avec le code « pilotage.rapport.axe-inapplicable »
```

## Prestataire à la date du fait (EF-14)

```gherkin
  Scénario: EF-14 — La perte d'hier va au prestataire qui desservait le camp hier
    Quand « gestionnaire de contrats » effectue « les pertes du mois par prestataire » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements » compte 1 élément
    Et le champ « $.lignes.elements[0].cle » vaut « ${entrantCamp} »
    Et le champ « $.lignes.elements[0].libelle » vaut « Relève du nord »
    Et le champ « $.lignes.elements[0].quantiteA » vaut « 3 »

  Scénario: EF-14 — Sans axe ni part de prestataire, le rapport ne découpe pas la période
    Quand « gestionnaire de contrats » effectue « les pertes du mois par site » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.explication.tranches » vaut « 0 »
```
