# 30 — Valeur nutritive de la recette et de sa variante

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-30 (valeur nutritive), EF-02 (la variante recalcule la valeur nutritive sans créer de recette) — [VF-05b](../../../docs/stories/VF-05b.md), [ADR 0118](../../../docs/adr/0118-valeur-nutritive-de-la-recette-unite-gramme-designee-arrondis-d-etiquetage.md) | [`valeur-nutritive.json`](../resources/donnees/valeur-nutritive.json), [`gabarits-recettes.json`](../resources/donnees/gabarits-recettes.json), [`recettes.json`](../resources/donnees/recettes.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La conseillère en alimentation lit sur la fiche d'une recette sa valeur nutritive par portion,
arrondie comme sur une étiquette. Quand le chef choisit le tofu au lieu du poulet, la valeur suit la variante. Une denrée sans
valeurs n'est jamais comptée à 0 : la réponse dit ce qui manque. Pour peser les ingrédients, le tenant désigne une fois l'unité de
ses catalogues qui vaut un gramme.

**Préparation.** Tenant neuf par scénario ; catalogues du catalogue et de la recette désignés, plus l'unité « g » ; poitrine de
poulet, tofu ferme et dinde hachée pesables en grammes ; valeurs pour 100 g du poulet et du tofu, aucune pour la dinde ; gabarit
du poulet à la crème pour 10 portions (1,5 kg de poulet, remplaçable par 1,2 kg de tofu ou 1,5 kg de dinde).

```gherkin
# language: fr
Fonctionnalité: Valeur nutritive de la recette et de sa variante

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « l'unité gramme » du jeu « valeur-nutritive »
    Et « pilote » a effectué « les catalogues de la recette désignés » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « pilote » a effectué « l'allergène soja » du jeu « gabarits-recettes »
    Et « conseillère en alimentation » a effectué « le tofu ferme » du jeu « gabarits-recettes »
    Et « conseillère en alimentation » a effectué « la dinde hachée » du jeu « gabarits-recettes »
    Et « conseillère en alimentation » a effectué « la pesée et les valeurs du poulet » du jeu « valeur-nutritive »
    Et « conseillère en alimentation » a effectué « la pesée et les valeurs du tofu » du jeu « valeur-nutritive »
    Et « conseillère en alimentation » a effectué « la pesée de la dinde » du jeu « valeur-nutritive »
    Et « conseillère en alimentation » a effectué « le poulet à la crème » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « le gabarit de la protéine » du jeu « gabarits-recettes »
```

## Désigner l'unité « gramme » (EF-30)

```gherkin
  Scénario: EF-30 — Sans unité « gramme », la valeur nutritive le dit et ne compte rien
    Quand « chef de cuisine » effectue « la valeur nutritive du gabarit » du jeu « valeur-nutritive »
    Alors la réponse a le statut 200
    Et le champ « $.uniteMasseDesignee » vaut « false »
    Et le champ « $.nutriments » compte 0 éléments
    Et le champ « $.arrondi » vaut « SANTE_CANADA »

  Scénario: EF-30 — La conseillère désigne l'unité « gramme » pour tout le tenant, sous verrou de version
    Quand « conseillère en alimentation » effectue « la désignation du gramme » du jeu « valeur-nutritive »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »
    Quand « chef de cuisine » effectue « la lecture des paramètres de nutrition » du jeu « valeur-nutritive »
    Alors la réponse a le statut 200
    Et le champ « $.uniteMasseId » vaut « ${gramme} »
    Et l'en-tête « ETag » vaut « "1" »

  Scénario: EF-30 — Une désignation sur une version dépassée est refusée
    Étant donné « conseillère en alimentation » a effectué « la désignation du gramme » du jeu « valeur-nutritive »
    Quand « conseillère en alimentation » effectue « la désignation du gramme » du jeu « valeur-nutritive »
    Alors la réponse a le statut 409

  Scénario: EF-30 — Une désignation sans version lue est refusée
    Quand « conseillère en alimentation » effectue « la désignation du gramme sans version lue » du jeu « valeur-nutritive »
    Alors la réponse a le statut 428

  Scénario: EF-30 — Seule une valeur en vigueur du catalogue des unités se désigne
    Quand « conseillère en alimentation » effectue « la désignation d'une catégorie comme unité » du jeu « valeur-nutritive »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « uniteMasseId » avec le code « recette.nutrition.unite-inconnue »

  Scénario: EF-30 — Le chef de cuisine ne désigne pas l'unité du tenant
    Quand « chef de cuisine » effectue « la désignation du gramme » du jeu « valeur-nutritive »
    Alors la réponse a le statut 403
```

## Lire la valeur nutritive par portion (EF-30, EF-02)

```gherkin
  Scénario: EF-30 — La valeur par portion somme les ingrédients pesés, arrondie pour l'étiquette
    Étant donné « conseillère en alimentation » a effectué « la désignation du gramme » du jeu « valeur-nutritive »
    Quand « chef de cuisine » effectue « la valeur nutritive du gabarit » du jeu « valeur-nutritive »
    Alors la réponse a le statut 200
    Et le champ « $.uniteMasseDesignee » vaut « true »
    Et le champ « $.portionsBase » vaut « 10 »
    Et le champ « $.nutriments[0].nutriment » vaut « ENERGIE »
    Et le champ « $.nutriments[0].unite » vaut « KCAL »
    Et le champ « $.nutriments[0].parPortion » vaut « 180.0 »
    Et le champ « $.nutriments[0].estComplet » vaut « true »
    Et le champ « $.nutriments[1].nutriment » vaut « SODIUM »
    Et le champ « $.nutriments[1].arrondie » vaut « 105 »
    Et le champ « $.nutriments[2].parPortion » vaut « 33.75 »
    Et le champ « $.nutriments[2].arrondie » vaut « 34 »
    Et le champ « $.exclus » compte 0 éléments

  Scénario: EF-02 — La variante au tofu recalcule la valeur nutritive sans créer de recette
    Étant donné « conseillère en alimentation » a effectué « la désignation du gramme » du jeu « valeur-nutritive »
    Quand « chef de cuisine » effectue « la valeur nutritive de la variante au tofu » du jeu « valeur-nutritive »
    Alors la réponse a le statut 200
    Et le champ « $.nutriments » compte 1 élément
    Et le champ « $.nutriments[0].parPortion » vaut « 172.8 »
    Et le champ « $.nutriments[0].arrondie » vaut « 170 »
    Quand « chef de cuisine » effectue « la lecture de la recette » du jeu « recettes »
    Alors le champ « $.versions » compte 1 éléments

  Scénario: EF-30 — Une denrée sans valeurs est nommée, jamais comptée à 0
    Étant donné « conseillère en alimentation » a effectué « la désignation du gramme » du jeu « valeur-nutritive »
    Quand « chef de cuisine » effectue « la valeur nutritive de la variante à la dinde » du jeu « valeur-nutritive »
    Alors la réponse a le statut 200
    Et le champ « $.nutriments » compte 0 éléments
    Et le champ « $.exclus[0].rang » vaut « 1 »
    Et le champ « $.exclus[0].nom » vaut « Dinde hachée »
    Et le champ « $.exclus[0].cause » vaut « VALEURS_ABSENTES »

  Scénario: EF-30 — Une version inconnue rend 404
    Quand « chef de cuisine » effectue « la valeur nutritive de la version 9 » du jeu « valeur-nutritive »
    Alors la réponse est refusée avec le code « recette.version.introuvable »

  Scénario: EF-30 — Un autre tenant ne lit pas la valeur nutritive de la recette
    Quand « chef de cuisine » d'un autre tenant effectue « la valeur nutritive du gabarit » du jeu « valeur-nutritive »
    Alors la réponse a le statut 404

  Scénario: EF-30 — Lire la valeur nutritive exige la lecture du bottin
    Quand « gestionnaire de contrats » effectue « la valeur nutritive du gabarit » du jeu « valeur-nutritive »
    Alors la réponse a le statut 403
```
