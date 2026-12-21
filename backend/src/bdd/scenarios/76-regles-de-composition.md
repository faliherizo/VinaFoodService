# 76 — Règles de composition des menus et recommandations, exercées

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-20 (pas deux plats d'un même repas sur la même base), EF-21 (accords entre les mets d'un repas), EF-22 (pas deux plats « plus cher » au même repas), EF-24 (menus composés selon la popularité), EF-26 (choix de menus recommandés selon la période), EF-49 (ingrédients communs favorisés) — [VF-62](../../../docs/stories/VF-62.md), [ADR 0104](../../../docs/adr/0104-recommandations-explicables-par-strategies.md) | [`composition.json`](../resources/donnees/composition.json), [`menus.json`](../resources/donnees/menus.json), [`production.json`](../resources/donnees/production.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Un même dîner n'offre ni deux plats de la même base, ni deux plats qui ne s'accordent pas, ni deux
plats parmi les plus chers ; un plat délaissé des résidents est signalé quand il est offert. Le système propose de lui-même un mets
plus apprécié à cette période, ou un mets qui réutilise les denrées déjà achetées. Chaque constat nomme les mets et les chiffres en
cause, et chaque règle se tait quand le menu la respecte.

**Préparation.** Le contexte du [scénario 31](31-menus-regles-validation.md) avec les types de repas de la production, puis un
second mets actif, le poulet rôti (2 kg de poulet pour 10 portions, plus cher que le poulet à la crème).

```gherkin
# language: fr
Fonctionnalité: Règles de composition des menus et recommandations, exercées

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
    Et « conseillère en alimentation » a effectué « le poulet rôti » du jeu « composition »
    Et « pilote » a effectué « les référentiels de la production désignés » du jeu « production »
    Et « pilote » a effectué « les types de repas de la production désignés pour le menu » du jeu « recommandations »
    Et « conseillère en alimentation » a effectué « le cycle d'une semaine au camp » du jeu « menus »
```

## Non-redondance dans un repas (EF-20)

```gherkin
  Scénario: EF-20 — Deux plats de poulet au même dîner violent la règle, et le cycle ne peut pas être soumis
    Étant donné « pilote » a effectué « les familles d'aliments désignées » du jeu « menus »
    Et « conseillère en alimentation » a effectué « les deux mets classés dans la famille du poulet » du jeu « composition »
    Et « conseillère en alimentation » a effectué « la règle de non-redondance sur le poulet » du jeu « composition »
    Et « conseillère en alimentation » a effectué « les deux mets au même dîner » du jeu « composition »
    Quand « conseillère en alimentation » effectue « les contrôles du cycle » du jeu « composition »
    Alors la réponse a le statut 200
    Et le champ « $.regles[0].statut » vaut « NON_CONFORME »
    Et le champ « $.regles[0].violations[0].jour » vaut « 1 »
    Et le champ « $.regles[0].violations[0].mets » compte 2 éléments
    Et le champ « $.regles[0].violations[0].facteurs[0].valeur » vaut « ${poulet} »
    Quand « conseillère en alimentation » effectue « la soumission du cycle » du jeu « composition »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « menu.cycle.non-conforme »

  Scénario: EF-20 — Les mêmes plats à deux dîners différents respectent la règle
    Étant donné « pilote » a effectué « les familles d'aliments désignées » du jeu « menus »
    Et « conseillère en alimentation » a effectué « les deux mets classés dans la famille du poulet » du jeu « composition »
    Et « conseillère en alimentation » a effectué « la règle de non-redondance sur le poulet » du jeu « composition »
    Et « conseillère en alimentation » a effectué « les deux mets à deux dîners différents » du jeu « composition »
    Quand « conseillère en alimentation » effectue « les contrôles du cycle » du jeu « composition »
    Alors la réponse a le statut 200
    Et le champ « $.regles[0].statut » vaut « CONFORME »
```

## Harmonie d'un repas (EF-21)

```gherkin
  Scénario: EF-21 — Deux familles qui ne s'accordent pas au même dîner sont signalées par leur nom
    Étant donné « pilote » a effectué « les familles d'aliments désignées » du jeu « menus »
    Et « pilote » a effectué « la famille des féculents » du jeu « composition »
    Et « conseillère en alimentation » a effectué « les deux mets classés dans deux familles » du jeu « composition »
    Et « conseillère en alimentation » a effectué « la règle d'harmonie entre les deux familles » du jeu « composition »
    Et « conseillère en alimentation » a effectué « les deux mets au même dîner » du jeu « composition »
    Quand « conseillère en alimentation » effectue « les contrôles du cycle » du jeu « composition »
    Alors la réponse a le statut 200
    Et le champ « $.estBloquant » vaut « true »
    Et le champ « $.regles[0].statut » vaut « NON_CONFORME »
    Et le champ « $.regles[0].violations[0].facteurs[0].valeur » vaut « ${poulet} »
    Et le champ « $.regles[0].violations[0].facteurs[1].valeur » vaut « ${feculent} »

  Scénario: EF-21 — Les deux familles servies à des dîners différents s'accordent
    Étant donné « pilote » a effectué « les familles d'aliments désignées » du jeu « menus »
    Et « pilote » a effectué « la famille des féculents » du jeu « composition »
    Et « conseillère en alimentation » a effectué « les deux mets classés dans deux familles » du jeu « composition »
    Et « conseillère en alimentation » a effectué « la règle d'harmonie entre les deux familles » du jeu « composition »
    Et « conseillère en alimentation » a effectué « les deux mets à deux dîners différents » du jeu « composition »
    Quand « conseillère en alimentation » effectue « les contrôles du cycle » du jeu « composition »
    Alors la réponse a le statut 200
    Et le champ « $.regles[0].statut » vaut « CONFORME »
```

## Équilibre de coût d'un repas (EF-22)

```gherkin
  Scénario: EF-22 — Deux plats « plus cher » au même dîner dépassent la limite d'un seul
    Étant donné « conseillère en alimentation » a effectué « les bornes qui rendent la casserole chère » du jeu « composition »
    Et « conseillère en alimentation » a effectué « la règle d'un seul mets plus cher par repas » du jeu « composition »
    Et « conseillère en alimentation » a effectué « les deux mets au même dîner » du jeu « composition »
    Quand « conseillère en alimentation » effectue « les contrôles du cycle » du jeu « composition »
    Alors la réponse a le statut 200
    Et le champ « $.regles[0].statut » vaut « NON_CONFORME »
    Et le champ « $.regles[0].violations[0].facteurs[?(@.code == 'plusChers')].valeur » vaut « ["2"] »
    Et le champ « $.regles[0].violations[0].facteurs[?(@.code == 'nonClasses')].valeur » vaut « ["0"] »

  Scénario: EF-22 — Un plat « plus cher » par dîner respecte la limite
    Étant donné « conseillère en alimentation » a effectué « les bornes qui rendent la casserole chère » du jeu « composition »
    Et « conseillère en alimentation » a effectué « la règle d'un seul mets plus cher par repas » du jeu « composition »
    Et « conseillère en alimentation » a effectué « les deux mets à deux dîners différents » du jeu « composition »
    Quand « conseillère en alimentation » effectue « les contrôles du cycle » du jeu « composition »
    Alors la réponse a le statut 200
    Et le champ « $.regles[0].statut » vaut « CONFORME »
```

## Menus composés selon la popularité (EF-24)

```gherkin
  Scénario: EF-24 — Un plat délaissé, offert avec un plat apprécié, est signalé avec sa popularité observée
    Étant donné « pilote » a effectué « le type de plat Grillade » du jeu « composition »
    Et « conseillère en alimentation » a effectué « le poulet grillé, d'un autre type de plat » du jeu « composition »
    Et « chef de cuisine » a effectué « cinq dîners où le grillé est délaissé » du jeu « composition »
    Et « conseillère en alimentation » a effectué « la règle de popularité d'au moins 20 % » du jeu « composition »
    Et « conseillère en alimentation » a effectué « la crème et le grillé au même dîner » du jeu « composition »
    Quand « conseillère en alimentation » effectue « les contrôles du cycle » du jeu « composition »
    Alors la réponse a le statut 200
    Et le champ « $.regles[0].statut » vaut « NON_CONFORME »
    Et le champ « $.regles[0].violations » compte 1 élément
    Et le champ « $.regles[0].violations[0].mets[0] » vaut « ${grille} »
    Et le champ « $.regles[0].violations[0].facteurs[?(@.code == 'observations')].valeur » vaut « ["5"] »

  Scénario: EF-24 — Sans assez de services observés, la règle ne juge pas le repas et le dit
    Étant donné « conseillère en alimentation » a effectué « la règle de popularité d'au moins 20 % » du jeu « composition »
    Et « conseillère en alimentation » a effectué « les deux mets au même dîner » du jeu « composition »
    Quand « conseillère en alimentation » effectue « les contrôles du cycle » du jeu « composition »
    Alors la réponse a le statut 200
    Et le champ « $.regles[0].statut » vaut « CONFORME »
    Et le champ « $.regles[0].facteurs[?(@.code == 'repasNonEstimes')].valeur » vaut « ["1"] »
```

## Recommandations (EF-26, EF-49)

```gherkin
  Scénario: EF-26 — Un mets plus apprécié à cette période est proposé à la place du mets délaissé, avec ses indices
    Étant donné « chef de cuisine » a effectué « trois dîners où le rôti est délaissé » du jeu « composition »
    Et « conseillère en alimentation » a effectué « le poulet rôti au dîner de demain » du jeu « composition »
    Quand « conseillère en alimentation » effectue « les propositions de mets appréciés » du jeu « composition »
    Alors la réponse a le statut 200
    Et le champ « $.propositions » compte 1 élément
    Et le champ « $.propositions[0].jour » vaut « 2 »
    Et le champ « $.propositions[0].remplace.recetteId » vaut « ${roti} »
    Et le champ « $.propositions[0].propose.recetteId » vaut « ${recette} »
    Et le champ « $.propositions[0].facteurs[?(@.code == 'indiceRemplace')].valeur » vaut « ["0.20"] »
    Et le champ « $.propositions[0].facteurs[?(@.code == 'indicePropose')].valeur » vaut « ["1.80"] »

  Scénario: EF-49 — Un mets qui réutilise les denrées du cycle est proposé à la place de celui qui en ajoute une
    Étant donné « conseillère en alimentation » a effectué « le riz au poulet, qui demande une denrée de plus » du jeu « composition »
    Et « conseillère en alimentation » a effectué « la crème aujourd'hui, le riz au poulet demain » du jeu « composition »
    Quand « conseillère en alimentation » effectue « les propositions d'ingrédients communs » du jeu « composition »
    Alors la réponse a le statut 200
    Et le champ « $.propositions[0].remplace.recetteId » vaut « ${rizPoulet} »
    Et le champ « $.propositions[0].facteurs[?(@.code == 'denreesAvant')].valeur » vaut « ["2"] »
    Et le champ « $.propositions[0].facteurs[?(@.code == 'denreesApres')].valeur » vaut « ["1"] »
```
