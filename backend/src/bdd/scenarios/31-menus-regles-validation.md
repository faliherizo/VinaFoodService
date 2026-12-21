# 31 — Menus d'un cycle, règles de composition et validation

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-11 (coût prévisionnel du cycle, par convive), EF-18 (composition des repas du cycle et validation par la gestion de contrats), EF-20 (règles de composition : répétition, classement par familles), EF-27 (modification d'un repas, tracée) ; la non-redondance, l'harmonie et l'équilibre de coût (EF-20, EF-21, EF-22) sont éprouvés par le [scénario 76](76-regles-de-composition.md) — [VF-08](../../../docs/stories/VF-08.md) | [`menus.json`](../resources/donnees/menus.json), [`cout-de-revient.json`](../resources/donnees/cout-de-revient.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`recettes.json`](../resources/donnees/recettes.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La conseillère en alimentation compose, pour chaque jour du cycle et chaque type de repas, les mets
offerts tirés du bottin. Les règles de composition que le tenant choisit parmi les stratégies offertes (non-redondance, harmonie,
équilibre de coût, répétition, couverture des types de plat) contrôlent le cycle : une règle bloquante violée empêche de le soumettre.
La gestion de contrats approuve ou retourne le cycle avec ses commentaires, jamais l'auteur lui-même. Chaque modification d'un repas
est tracée, et le coût prévisionnel par convive suit les prix du fournisseur du site.

**Préparation.** Tenant neuf par scénario ; le contexte du scénario 29 (camp desservi par Distribution Nord, poulet à la crème actif
à 0,75 $ la portion), puis la pilote désigne les types de repas et les familles d'aliments, et la conseillère crée un cycle de 7 jours
au camp.

```gherkin
# language: fr
Fonctionnalité: Menus d'un cycle, règles de composition et validation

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
```

## Composition des menus (EF-18, EF-27)

```gherkin
  Scénario: EF-18 — Le dîner composé rend la nouvelle version du cycle
    Quand « conseillère en alimentation » effectue « le dîner du jour 1 » du jeu « menus »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »

  Scénario: EF-18 — Le cycle lu présente ses repas et le nom de chaque mets
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Quand « conseillère en alimentation » effectue « la lecture du cycle » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.repas » compte 1 élément
    Et le champ « $.repas[0].choix[0].nom » vaut « Poulet à la crème »

  Scénario: EF-18 — Seuls les mets actifs du bottin sont offerts, par type de plat
    Quand « conseillère en alimentation » effectue « les mets de la casserole » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].nom » vaut « Poulet à la crème »

  Scénario: EF-18 — Un type de repas hors du catalogue désigné est refusé sur son champ
    Quand « conseillère en alimentation » effectue « un repas d'un type inconnu » du jeu « menus »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « typeRepasId » avec le code « menu.repas.type-repas-inconnu »

  Scénario: EF-18 — Un jour hors du cycle est refusé sur son champ
    Quand « conseillère en alimentation » effectue « un dîner au jour 8 » du jeu « menus »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « jour » avec le code « menu.exception.jour-hors-cycle »

  Scénario: EF-18 — Un repas écrit sur une version dépassée est refusé
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Quand « conseillère en alimentation » effectue « le dîner du jour 1 sur une version dépassée » du jeu « menus »
    Alors la réponse a le statut 409

  Scénario: EF-18 — Un repas sans version lue est refusé
    Quand « conseillère en alimentation » effectue « le dîner du jour 1 sans version lue » du jeu « menus »
    Alors la réponse a le statut 428

  Scénario: EF-18 — Le chef de cuisine ne compose pas les menus
    Quand « chef de cuisine » effectue « le dîner du jour 1 » du jeu « menus »
    Alors la réponse a le statut 403

  Scénario: EF-18 — Le cycle d'un autre tenant est introuvable
    Quand « conseillère en alimentation » d'un autre tenant effectue « le dîner du jour 1 » du jeu « menus »
    Alors la réponse a le statut 404

  Scénario: EF-27 — Chaque modification d'un repas est tracée avec son motif
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Quand « gestionnaire de contrats » effectue « l'historique du cycle » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].jour » vaut « 1 »
    Et le champ « $.elements[0].motif » vaut « Menu de départ »
    Et le champ « $.elements[0].avant » compte 0 élément
```

## Règles de composition (EF-18, EF-20)

```gherkin
  Scénario: EF-20 — Six stratégies de composition sont offertes, dont la popularité minimale (VF-17)
    Quand « conseillère en alimentation » effectue « les stratégies offertes » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 6 éléments

  Scénario: EF-20 — Une règle créée rend son emplacement et sa version
    Quand « conseillère en alimentation » effectue « la règle de répétition bloquante » du jeu « menus »
    Alors la réponse a le statut 201
    Et l'en-tête « ETag » vaut « "0" »

  Scénario: EF-20 — Une stratégie que le logiciel n'offre pas est refusée
    Quand « conseillère en alimentation » effectue « une règle d'une stratégie inconnue » du jeu « menus »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « strategie » avec le code « menu.regle.strategie-inconnue »

  Scénario: EF-20 — La gestion de contrats lit les règles sans les configurer
    Quand « gestionnaire de contrats » effectue « la règle de répétition bloquante » du jeu « menus »
    Alors la réponse a le statut 403

  Scénario: EF-20 — Le même dîner deux jours de suite viole la règle de répétition, avec ses facteurs
    Étant donné « conseillère en alimentation » a effectué « la règle de répétition bloquante » du jeu « menus »
    Et « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Et « conseillère en alimentation » a effectué « le même dîner au jour 2 » du jeu « menus »
    Quand « conseillère en alimentation » effectue « les contrôles du cycle » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.estBloquant » vaut « true »
    Et le champ « $.regles[0].statut » vaut « NON_CONFORME »
    Et le champ « $.regles[0].violations[0].jour » vaut « 2 »

  Scénario: EF-20 — Un cycle qui viole une règle bloquante ne peut pas être soumis
    Étant donné « conseillère en alimentation » a effectué « la règle de répétition bloquante » du jeu « menus »
    Et « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Et « conseillère en alimentation » a effectué « le même dîner au jour 2 » du jeu « menus »
    Quand « conseillère en alimentation » effectue « la soumission après deux dîners » du jeu « menus »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « menu.cycle.non-conforme »

  Scénario: EF-20 — Un mets est classé par familles d'aliments, avec sa version
    Étant donné « pilote » a effectué « les familles d'aliments désignées » du jeu « menus »
    Quand « conseillère en alimentation » effectue « le classement du poulet à la crème » du jeu « menus »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »

  Scénario: EF-20 — Une famille choisie deux fois pour un mets est refusée, jamais fusionnée
    Étant donné « pilote » a effectué « les familles d'aliments désignées » du jeu « menus »
    Quand « conseillère en alimentation » effectue « le classement du poulet à la crème dans la même famille deux fois » du jeu « menus »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « familles » avec le code « menu.mets.famille-en-double »
```

## Validation par la gestion de contrats (EF-18)

```gherkin
  Scénario: EF-18 — La gestion de contrats approuve le cycle soumis
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Quand « gestionnaire de contrats » effectue « l'approbation du cycle soumis » du jeu « menus »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "3" »

  Scénario: EF-18 — Le cycle retourné porte le commentaire de la gestion de contrats
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Et « gestionnaire de contrats » a effectué « le retour du cycle soumis » du jeu « menus »
    Quand « conseillère en alimentation » effectue « la lecture du cycle » du jeu « menus »
    Alors le champ « $.etat » vaut « RETOURNE »
    Et le champ « $.validation.commentaire » vaut « Varier le dîner du jour 1. »

  Scénario: EF-18 — Un retour sans commentaire est refusé sur son champ
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Quand « gestionnaire de contrats » effectue « le retour sans commentaire » du jeu « menus »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « commentaire » avec le code « menu.cycle.commentaire-invalide »

  Scénario: EF-18 — Un cycle vide ne peut pas être soumis
    Quand « conseillère en alimentation » effectue « la soumission du cycle vide » du jeu « menus »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « menu.cycle.vide »

  Scénario: EF-18 — La conseillère ne valide pas les cycles
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Quand « conseillère en alimentation » effectue « l'approbation du cycle soumis » du jeu « menus »
    Alors la réponse a le statut 403
```

## Coût prévisionnel (EF-11)

```gherkin
  Scénario: EF-11 — Le coût du cycle par convive suit le prix du fournisseur du site
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Quand « gestionnaire de contrats » effectue « le coût prévisionnel du cycle » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.cout » vaut « 0.75 »
    Et le champ « $.estPartiel » vaut « false »
    Et le champ « $.regle » vaut « parts-egales »

  Scénario: EF-11 — Le coût prévisionnel exige la permission de lire les coûts
    Quand « pilote » effectue « le coût prévisionnel du cycle » du jeu « menus »
    Alors la réponse a le statut 403
```
