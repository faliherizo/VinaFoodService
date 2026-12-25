# 91 — Versions d'un cycle approuvé, retour commenté par cellule, portée et règles figées

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-18 (un cycle approuvé se révise par une nouvelle version), EF-27 (révision, retour et décision tracés, auteurs nommés), EF-20 (portée d'une règle par type de site ; contrôle d'un cycle approuvé selon les règles figées à son approbation) — [VF-90](../../../docs/stories/VF-90.md) | [`menus.json`](../resources/donnees/menus.json), [`cout-de-revient.json`](../resources/donnees/cout-de-revient.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Un menu approuvé reste servi pendant qu'on le révise : la conseillère en crée une nouvelle version, liée à
la précédente, qu'elle compose et soumet à nouveau ; quand la gestion de contrats l'approuve, la précédente est « remplacée ». La
gestion de contrats retourne un cycle avec un commentaire dans la cellule du repas à corriger, et l'écran nomme les personnes. Un
cycle approuvé reste conforme aux règles qui l'ont validé, même si une règle change ensuite.

**Préparation.** Tenant neuf par scénario ; le contexte du scénario 31 (camp desservi par Distribution Nord, poulet à la crème
actif, types de repas désignés, cycle d'une semaine au camp).

```gherkin
# language: fr
Fonctionnalité: Versions et retours des cycles de menus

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

## Nouvelle version d'un cycle approuvé (EF-18, EF-27)

```gherkin
  Scénario: EF-18 — La nouvelle version d'un cycle approuvé reprend ses repas et porte sa lignée
    Étant donné « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Et « gestionnaire de contrats » a effectué « l'approbation du cycle soumis » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la nouvelle version du cycle approuvé » du jeu « menus »
    Quand « conseillère en alimentation » effectue « la lecture de la nouvelle version » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.etat » vaut « BROUILLON »
    Et le champ « $.lignee.numero » vaut « 2 »
    Et le champ « $.lignee.precedenteId » vaut « ${cycle} »
    Et le champ « $.repas[0].choix[0].id » vaut « ${recette} »

  Scénario: EF-18 — Le cycle approuvé reste approuvé et nomme sa nouvelle version
    Étant donné « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Et « gestionnaire de contrats » a effectué « l'approbation du cycle soumis » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la nouvelle version du cycle approuvé » du jeu « menus »
    Quand « conseillère en alimentation » effectue « la lecture du cycle » du jeu « menus »
    Alors le champ « $.etat » vaut « APPROUVE »
    Et le champ « $.lignee.suivanteId » vaut « ${nouvelle} »

  Scénario: EF-18 — Un cycle n'a qu'une nouvelle version
    Étant donné « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Et « gestionnaire de contrats » a effectué « l'approbation du cycle soumis » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la nouvelle version du cycle approuvé » du jeu « menus »
    Quand « conseillère en alimentation » effectue « une seconde nouvelle version du cycle approuvé » du jeu « menus »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « menu.cycle.nouvelle-version-existante »

  Scénario: EF-18 — Un cycle encore en brouillon se modifie sans nouvelle version
    Quand « conseillère en alimentation » effectue « une nouvelle version du cycle encore en brouillon » du jeu « menus »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « menu.cycle.transition-invalide »

  Scénario: EF-18 — La gestion de contrats ne crée pas de nouvelle version
    Étant donné « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Et « gestionnaire de contrats » a effectué « l'approbation du cycle soumis » du jeu « menus »
    Quand « gestionnaire de contrats » effectue « la nouvelle version du cycle approuvé » du jeu « menus »
    Alors la réponse a le statut 403

  Scénario: EF-18 — L'approbation de la nouvelle version remplace la précédente
    Étant donné « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Et « gestionnaire de contrats » a effectué « l'approbation du cycle soumis » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la nouvelle version du cycle approuvé » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la soumission de la nouvelle version » du jeu « menus »
    Et « gestionnaire de contrats » a effectué « l'approbation de la nouvelle version » du jeu « menus »
    Quand « conseillère en alimentation » effectue « la lecture du cycle » du jeu « menus »
    Alors le champ « $.etat » vaut « REMPLACE »

  Scénario: EF-18 — Le cycle d'un autre tenant n'a pas de nouvelle version
    Quand « conseillère en alimentation » d'un autre tenant effectue « la nouvelle version du cycle approuvé » du jeu « menus »
    Alors la réponse a le statut 404
```

## Retour commenté par cellule (EF-27)

```gherkin
  Scénario: EF-27 — Le retour porte le commentaire de la cellule et le nom de la personne qui a décidé
    Étant donné « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Et « gestionnaire de contrats » se nomme « Martine Gagnon » dans l'organisme
    Et « gestionnaire de contrats » a effectué « le retour commenté sur le dîner du jour 1 » du jeu « menus »
    Quand « conseillère en alimentation » effectue « la lecture du cycle » du jeu « menus »
    Alors le champ « $.etat » vaut « RETOURNE »
    Et le champ « $.validation.commentaires » compte 1 élément
    Et le champ « $.validation.commentaires[0].jour » vaut « 1 »
    Et le champ « $.validation.commentaires[0].commentaire » vaut « Remplacer la crème par un bouillon. »
    Et le champ « $.validation.decideParNom » vaut « Martine Gagnon »

  Scénario: EF-27 — Un commentaire sur un jour hors du cycle est refusé sur son champ
    Étant donné « conseillère en alimentation » a effectué « la soumission du cycle composé » du jeu « menus »
    Quand « gestionnaire de contrats » effectue « le retour commenté sur un jour hors du cycle » du jeu « menus »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « commentaires[0].jour » avec le code « menu.retour.cellule-hors-cycle »
```

## Portée et règles figées (EF-20)

```gherkin
  Scénario: EF-20 — Une règle qui vise un type de site inconnu du tenant est refusée sur son champ
    Quand « conseillère en alimentation » effectue « la règle de répétition visant un type de site inconnu » du jeu « menus »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « typeSiteId » avec le code « menu.regle.reference-inconnue »

  Scénario: EF-20 — Une règle créée après l'approbation ne rend pas non conforme le cycle approuvé
    Étant donné « conseillère en alimentation » a effectué « le même dîner au jour 2 » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la soumission après deux dîners » du jeu « menus »
    Et « gestionnaire de contrats » a effectué « l'approbation après deux dîners » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la règle de répétition bloquante » du jeu « menus »
    Quand « conseillère en alimentation » effectue « les contrôles du cycle » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.estBloquant » vaut « false »
    Et le champ « $.regles » compte 0 élément
```
