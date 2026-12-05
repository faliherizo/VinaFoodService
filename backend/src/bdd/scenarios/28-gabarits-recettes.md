# 28 — Gabarits de recette et composantes substituables

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-02 (gabarit dont des catégories de produit se substituent sans créer de recette), EF-03 (allergènes recalculés pour la variante), EF-05 (mise à l'échelle de la variante) — [VF-05](../../../docs/stories/VF-05.md) | [`gabarits-recettes.json`](../resources/donnees/gabarits-recettes.json), [`recettes.json`](../resources/donnees/recettes.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Pour éviter de multiplier les recettes, la conseillère en alimentation conçoit un gabarit : une
ligne d'ingrédient, la protéine par exemple, se remplace par une autre denrée équivalente de la même catégorie, chacune avec sa
quantité. Le chef choisit la variante à produire : les quantités sont mises à l'échelle et les allergènes recalculés pour la
denrée retenue, sans qu'une nouvelle recette soit créée. Le coût de la variante relève de VF-06, sa valeur nutritive de VF-05b.

**Préparation.** Tenant neuf par scénario ; catalogues du catalogue et de la recette désignés ; poitrine de poulet, tofu ferme
(qui contient du soja) et dinde hachée dans la catégorie « Viandes et volailles » ; poulet à la crème pour 10 portions.

```gherkin
# language: fr
Fonctionnalité: Gabarits de recette et composantes substituables

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « les catalogues de la recette désignés » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « pilote » a effectué « l'allergène soja » du jeu « gabarits-recettes »
    Et « conseillère en alimentation » a effectué « le tofu ferme » du jeu « gabarits-recettes »
    Et « conseillère en alimentation » a effectué « la dinde hachée » du jeu « gabarits-recettes »
    Et « conseillère en alimentation » a effectué « le poulet à la crème » du jeu « recettes »
```

## Concevoir un gabarit (EF-02)

```gherkin
  Scénario: EF-02 — Le gabarit propose la denrée prévue puis ses substituts
    Étant donné « conseillère en alimentation » a effectué « le gabarit de la protéine » du jeu « gabarits-recettes »
    Quand « chef de cuisine » effectue « la lecture du gabarit » du jeu « gabarits-recettes »
    Alors la réponse a le statut 200
    Et le champ « $.estGabarit » vaut « true »
    Et le champ « $.ingredients[0].denreeId » vaut « ${poulet} »
    Et le champ « $.ingredients[0].categorieId » vaut « ${viandes} »
    Et le champ « $.ingredients[0].composantes » compte 3 éléments
    Et le champ « $.ingredients[0].composantes[1].nom » vaut « Tofu ferme »
    Et le champ « $.ingredients[0].composantes[1].quantite » vaut « 1.2 »
    Et le champ « $.ingredients[0].composantes[2].nom » vaut « Dinde hachée »

  Scénario: EF-02 — Un substitut d'une autre catégorie de produit est refusé
    Étant donné « pilote » a effectué « la catégorie des légumes » du jeu « gabarits-recettes »
    Et « conseillère en alimentation » a effectué « la carotte » du jeu « gabarits-recettes »
    Quand « conseillère en alimentation » effectue « le gabarit avec la carotte en substitut » du jeu « gabarits-recettes »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « ingredients » avec le code « recette.substitut.categorie-differente »
```

## Choisir une variante sans créer de recette (EF-02, EF-03, EF-05)

```gherkin
  Scénario: EF-02 — La variante au tofu remplace la protéine, à sa quantité, mise à l'échelle
    Étant donné « conseillère en alimentation » a effectué « le gabarit de la protéine » du jeu « gabarits-recettes »
    Quand « chef de cuisine » effectue « la variante au tofu pour 20 portions » du jeu « gabarits-recettes »
    Alors la réponse a le statut 200
    Et le champ « $.ingredients[0].denreeId » vaut « ${tofu} »
    Et le champ « $.ingredients[0].quantiteAProduire » vaut « 2.4 »
    Et le champ « $.ingredients[0].composantes[1].estRetenue » vaut « true »

  Scénario: EF-03 — Les allergènes de la variante sont recalculés pour la denrée retenue
    Étant donné « conseillère en alimentation » a effectué « le gabarit de la protéine » du jeu « gabarits-recettes »
    Quand « chef de cuisine » effectue « la variante au tofu pour 20 portions » du jeu « gabarits-recettes »
    Alors le champ « $.allergenes[0].allergeneId » vaut « ${soja} »
    Et le champ « $.allergenes[0].denrees[0] » vaut « Tofu ferme »

  Scénario: EF-02 — Lire une variante ne crée ni recette ni version
    Étant donné « conseillère en alimentation » a effectué « le gabarit de la protéine » du jeu « gabarits-recettes »
    Et « chef de cuisine » a effectué « la variante au tofu pour 20 portions » du jeu « gabarits-recettes »
    Quand « chef de cuisine » effectue « la lecture de la recette » du jeu « recettes »
    Alors la réponse a le statut 200
    Et le champ « $.versions » compte 1 éléments
    Et l'en-tête « ETag » vaut « "1" »

  Scénario: EF-02 — Une denrée qui n'est pas un choix de la composante est refusée
    Étant donné « pilote » a effectué « la catégorie des légumes » du jeu « gabarits-recettes »
    Et « conseillère en alimentation » a effectué « la carotte » du jeu « gabarits-recettes »
    Et « conseillère en alimentation » a effectué « le gabarit de la protéine » du jeu « gabarits-recettes »
    Quand « chef de cuisine » effectue « la variante à la carotte, non prévue » du jeu « gabarits-recettes »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « substitution » avec le code « recette.substitution.non-prevue »

  Scénario: EF-02 — Un choix mal formé est refusé
    Quand « chef de cuisine » effectue « la variante mal formée » du jeu « gabarits-recettes »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « substitution » avec le code « recette.substitution.invalide »
```

## Activer un gabarit (EF-01, EF-02)

```gherkin
  Scénario: EF-02 — Le gabarit s'active avec ses substituts
    Étant donné « conseillère en alimentation » a effectué « le gabarit de la protéine » du jeu « gabarits-recettes »
    Quand « conseillère en alimentation » effectue « l'activation du gabarit » du jeu « gabarits-recettes »
    Alors la réponse a le statut 204

  Scénario: EF-02 — Un gabarit dont un substitut a été retiré du catalogue ne s'active pas
    Étant donné « conseillère en alimentation » a effectué « le gabarit de la protéine » du jeu « gabarits-recettes »
    Et « conseillère en alimentation » a effectué « le retrait du tofu » du jeu « gabarits-recettes »
    Quand « conseillère en alimentation » effectue « l'activation du gabarit » du jeu « gabarits-recettes »
    Alors la réponse a le statut 422
    Et la réponse est refusée avec le code « recette.substitut.denree-retiree »
```
