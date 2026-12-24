# 90 — Coûts des menus : variante servie chiffrée, coût par plat, coût par convive selon la stratégie du tenant

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-11 (coût prévisionnel de ce qui est servi, par plat et par convive), EF-02 (variante d'un gabarit servie sans créer de recette), EF-18 et EF-27 (repas composé avec sa variante, tracé) — [VF-89](../../../docs/stories/VF-89.md) | [`menus.json`](../resources/donnees/menus.json), [`cout-de-revient.json`](../resources/donnees/cout-de-revient.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Quand le poulet manque, la conseillère sert le poulet à la crème au tofu : elle choisit la variante
du gabarit dans le repas du cycle, sans créer de recette. Le coût prévisionnel est celui du tofu, plat par plat ; un substitut
qu'aucun fournisseur du site ne vend rend le coût partiel, jamais compté à 0 $. L'organisation choisit comment le coût d'un repas se
partage entre ses choix : à parts égales, ou selon la popularité observée ; sans popularité estimée, le repas revient aux parts
égales, et la réponse le dit.

**Préparation.** Tenant neuf par scénario ; le contexte du scénario 31 (camp desservi par Distribution Nord, poulet à la crème
actif), puis le tofu ferme (sans prix au camp) déclaré substitut du poulet dans la version 2, activée ; types de repas désignés et
cycle d'une semaine au camp.

```gherkin
# language: fr
Fonctionnalité: Coûts des menus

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
    Et « conseillère en alimentation » a effectué « le tofu ferme » du jeu « cout-de-revient »
    Et « conseillère en alimentation » a effectué « l'ouverture de la version 2 » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « le gabarit de la protéine en version 2 » du jeu « cout-de-revient »
    Et « conseillère en alimentation » a effectué « l'activation du gabarit en version 2 » du jeu « menus »
    Et « pilote » a effectué « les types de repas désignés » du jeu « menus »
    Et « conseillère en alimentation » a effectué « le cycle d'une semaine au camp » du jeu « menus »
```

## Variante servie (EF-02, EF-18, EF-27)

```gherkin
  Scénario: EF-02 — Le menu lit les composantes substituables du gabarit actif
    Quand « conseillère en alimentation » effectue « les variantes du poulet à la crème » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $[0].recetteId » vaut « ${recette} »
    Et le champ « $[0].composantes[0].rang » vaut « 1 »
    Et le champ « $[0].composantes[0].prevue.id » vaut « ${poulet} »
    Et le champ « $[0].composantes[0].substituts[0].id » vaut « ${tofu} »
    Et le champ « $[0].composantes[0].substituts[0].nom » vaut « Tofu ferme »

  Scénario: EF-18 — Le dîner servi au tofu est enregistré avec le repas, sans créer de recette
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 servi au tofu » du jeu « menus »
    Quand « conseillère en alimentation » effectue « la lecture du cycle » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.repas[0].choix[0].id » vaut « ${recette} »
    Et le champ « $.repas[0].variantes[0].substitutions[0].rang » vaut « 1 »
    Et le champ « $.repas[0].variantes[0].substitutions[0].denreeId » vaut « ${tofu} »

  Scénario: EF-27 — La variante servie est tracée dans l'historique du repas
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 servi au tofu » du jeu « menus »
    Quand « gestionnaire de contrats » effectue « l'historique du cycle » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].variantesAvant » compte 0 élément
    Et le champ « $.elements[0].variantesApres[0].substitutions[0].denreeId » vaut « ${tofu} »

  Scénario: EF-18 — Une substitution que la version active ne prévoit pas est refusée sur son champ
    Quand « conseillère en alimentation » effectue « le dîner du jour 1 avec une substitution non prévue » du jeu « menus »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « variantes[0].substitutions » avec le code « menu.variante.non-prevue »
```

## Coût de ce qui est servi, plat par plat (EF-11)

```gherkin
  Scénario: EF-11 — Le dîner servi au tofu est chiffré au tofu : sans prix au camp, il est partiel
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 servi au tofu » du jeu « menus »
    Quand « gestionnaire de contrats » effectue « le coût prévisionnel du cycle » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.estPartiel » vaut « true »
    Et le champ « $.metsIncomplets[0] » vaut « ${recette} »
    Et le champ « $.jours[0].repas[0].choix[0].recetteId » vaut « ${recette} »
    Et le champ « $.jours[0].repas[0].choix[0].substitutions[0].denreeId » vaut « ${tofu} »
    Et le champ « $.jours[0].repas[0].choix[0].estPartiel » vaut « true »
    Et le champ « $.jours[0].repas[0].choix[0].part » vaut « 1 »

  Scénario: EF-11 — Le dîner tel que prévu est chiffré plat par plat au prix du poulet
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Quand « gestionnaire de contrats » effectue « le coût prévisionnel du cycle » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.cout » vaut « 0.75 »
    Et le champ « $.jours[0].repas[0].choix[0].substitutions » compte 0 élément
    Et le champ « $.jours[0].repas[0].choix[0].estPartiel » vaut « false »
```

## Coût par convive selon la stratégie du tenant (EF-11, EF-23)

```gherkin
  Scénario: EF-11 — Sans choix du tenant, le coût par convive se partage à parts égales
    Quand « conseillère en alimentation » effectue « les paramètres du coût par convive » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.strategie » vaut « parts-egales »
    Et le champ « $.version » vaut « 0 »
    Et le champ « $.strategies » compte 2 éléments

  Scénario: EF-11 — Selon la popularité observée, un repas sans popularité estimée revient aux parts égales, et la réponse le dit
    Étant donné « conseillère en alimentation » a effectué « le dîner du jour 1 » du jeu « menus »
    Et « conseillère en alimentation » a effectué « la popularité observée retenue pour le coût par convive » du jeu « menus »
    Quand « gestionnaire de contrats » effectue « le coût prévisionnel du cycle » du jeu « menus »
    Alors la réponse a le statut 200
    Et le champ « $.regle » vaut « popularite-observee »
    Et le champ « $.facteurs.strategie » vaut « popularite-observee »
    Et le champ « $.facteurs.repasParPopularite » vaut « 0 »
    Et le champ « $.facteurs.repasPartsEgales » vaut « 1 »
    Et le champ « $.jours[0].repas[0].ponderation » vaut « PARTS_EGALES »
    Et le champ « $.cout » vaut « 0.75 »

  Scénario: EF-11 — Une stratégie que le logiciel n'offre pas est refusée sur son champ
    Quand « conseillère en alimentation » effectue « une stratégie du coût par convive inconnue » du jeu « menus »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « strategie » avec le code « menu.parametres-cout.strategie-inconnue »

  Scénario: EF-11 — La stratégie se remplace sur la version lue
    Quand « conseillère en alimentation » effectue « la stratégie du coût par convive sans version lue » du jeu « menus »
    Alors la réponse a le statut 428

  Scénario: EF-11 — La gestion de contrats lit la stratégie sans la choisir
    Quand « gestionnaire de contrats » effectue « la popularité observée retenue pour le coût par convive » du jeu « menus »
    Alors la réponse a le statut 403
```
