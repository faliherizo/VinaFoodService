# 21 — Catalogue des denrées

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-29 (catalogue centralisé : codes produit, unités, allergènes, articles des fournisseurs), EF-30 (valeurs nutritives, base nord-américaine), ENF-05 (édition concurrente), ENF-24 (isolement) — [VF-02](../../../docs/stories/VF-02.md) | [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La conseillère en alimentation tient un catalogue unique des denrées du donneur d'ordre : un code
produit unique, un nom, une catégorie et une unité principale tirées des catalogues que le tenant a désignés, les allergènes
(présents ou en traces), les valeurs nutritives du tableau de la valeur nutritive avec le pourcentage de la valeur quotidienne,
les conversions vers l'unité principale et les articles de chaque fournisseur (son code produit, son format, son unité de
commande). Elle retrouve une denrée par son nom, son code ou le code d'un fournisseur, et filtre par allergène. Une denrée retirée
n'est plus proposée mais reste lisible. Deux personnes qui modifient la même fiche ne s'écrasent pas.

**Préparation.** Tenant neuf par scénario ; la pilote crée et désigne les catalogues des catégories, des unités et des allergènes,
puis inscrit le fournisseur Distribution Nord ; la conseillère crée la poitrine de poulet (PRO-0001, au kilogramme).

```gherkin
# language: fr
Fonctionnalité: Catalogue des denrées

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le fournisseur Distribution Nord » du jeu « catalogue »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
```

## Fiche, codes et catalogues désignés (EF-29)

```gherkin
  Scénario: EF-29 — Les listes de choix viennent des catalogues désignés et des seuls fournisseurs
    Quand « conseillère en alimentation » effectue « les listes de choix » du jeu « catalogue »
    Alors la réponse a le statut 200
    Et le champ « $.categories[0].id » vaut « ${viandes} »
    Et le champ « $.allergenes[0].id » vaut « ${lait} »
    Et le champ « $.fournisseurs[0].id » vaut « ${fournisseur} »

  Scénario: EF-29 — La denrée créée porte un code en majuscules, son unité principale et sa version
    Quand « gestionnaire de contrats » effectue « la lecture de la poitrine de poulet » du jeu « catalogue »
    Alors la réponse a le statut 200
    Et le champ « $.code » vaut « PRO-0001 »
    Et le champ « $.unitePrincipaleId » vaut « ${kg} »
    Et l'en-tête « ETag » vaut « "0" »

  Scénario: EF-29 — Un code produit déjà utilisé dans le tenant est refusé
    Quand « conseillère en alimentation » effectue « la poitrine de poulet » du jeu « catalogue »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « catalogue.denree.code-deja-utilise »

  Scénario: EF-29 — Une denrée sans catégorie ni unité est refusée, en nommant les champs
    Quand « conseillère en alimentation » effectue « une denrée sans catégorie ni unité » du jeu « catalogue »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « categorieId » avec le code « catalogue.denree.categorie-inconnue »
    Et l'erreur nomme le champ « unitePrincipaleId » avec le code « catalogue.denree.unite-inconnue »

  Scénario: EF-29 — Les allergènes déclarés filtrent la liste
    Étant donné « conseillère en alimentation » a effectué « la déclaration du lait en traces » du jeu « catalogue »
    Quand « conseillère en alimentation » effectue « la liste filtrée sur le lait » du jeu « catalogue »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].code » vaut « PRO-0001 »
    Et le champ « $.elements[0].allergenes[0].presence » vaut « TRACES »

  Scénario: EF-29 — La recherche ignore la casse
    Quand « conseillère en alimentation » effectue « la recherche du mot poulet » du jeu « catalogue »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
```

## Articles des fournisseurs et conversions (EF-29)

```gherkin
  Scénario: EF-29 — L'article du fournisseur se retrouve par son code produit
    Étant donné « conseillère en alimentation » a effectué « l'article DN-44120 du fournisseur » du jeu « catalogue »
    Quand « conseillère en alimentation » effectue « la recherche par code fournisseur » du jeu « catalogue »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].nombreFournisseurs » vaut « 1 »

  Scénario: EF-29 — L'article retiré reste lisible, inactif
    Étant donné « conseillère en alimentation » a effectué « l'article DN-44120 du fournisseur » du jeu « catalogue »
    Et « conseillère en alimentation » a effectué « le retrait de l'article » du jeu « catalogue »
    Quand « conseillère en alimentation » effectue « la lecture de la poitrine de poulet » du jeu « catalogue »
    Alors le champ « $.articles[0].codeProduit » vaut « DN-44120 »
    Et le champ « $.articles[0].estActif » vaut « false »

  Scénario: EF-29 — La caisse se convertit en kilogrammes
    Étant donné « conseillère en alimentation » a effectué « la conversion de la caisse » du jeu « catalogue »
    Quand « conseillère en alimentation » effectue « la lecture de la poitrine de poulet » du jeu « catalogue »
    Alors le champ « $.conversions[0].uniteId » vaut « ${caisse} »
    Et le champ « $.conversions[0].facteur » vaut « 18 »

  Scénario: EF-29 — L'unité principale ne se convertit pas en elle-même
    Quand « conseillère en alimentation » effectue « la conversion du kilogramme en lui-même » du jeu « catalogue »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « conversions » avec le code « catalogue.conversion.unite-principale »
```

## Valeurs nutritives (EF-30)

```gherkin
  Scénario: EF-30 — Les nutriments portent le pourcentage de la valeur quotidienne de la norme nommée
    Étant donné « conseillère en alimentation » a effectué « les valeurs nutritives par 100 g » du jeu « catalogue »
    Quand « conseillère en alimentation » effectue « la lecture de la poitrine de poulet » du jeu « catalogue »
    Alors le champ « $.valeursNutritives.reference » vaut « SANTE_CANADA »
    Et le champ « $.valeursNutritives.nutriments[1].nutriment » vaut « LIPIDES »
    Et le champ « $.valeursNutritives.nutriments[1].pourcentageValeurQuotidienne » vaut « 2 »
    Et le champ « $.valeursNutritives.nutriments[2].pourcentageValeurQuotidienne » vaut « 50 »

  Scénario: EF-30 — Des valeurs par portion exigent la portion
    Quand « conseillère en alimentation » effectue « des valeurs par portion sans portion » du jeu « catalogue »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « portion » avec le code « catalogue.nutrition.portion-requise »
```

## Retrait, édition concurrente, refus et isolement (EF-29, ENF-05, ENF-24)

```gherkin
  Scénario: EF-29 — La denrée retirée quitte la liste mais reste lisible
    Étant donné « conseillère en alimentation » a effectué « le retrait de la poitrine de poulet » du jeu « catalogue »
    Quand « conseillère en alimentation » effectue « la liste des denrées, retirées comprises » du jeu « catalogue »
    Alors le champ « $.elements[0].estActive » vaut « false »

  Scénario: ENF-05 — Une seconde écriture partie de la même version est refusée
    Étant donné « conseillère en alimentation » a effectué « la déclaration du lait en traces » du jeu « catalogue »
    Quand « conseillère en alimentation » effectue « la déclaration du lait en traces » du jeu « catalogue »
    Alors la réponse a le statut 409

  Scénario: ENF-05 — Une écriture sans version lue est refusée
    Quand « conseillère en alimentation » effectue « la déclaration du lait sans version lue » du jeu « catalogue »
    Alors la réponse a le statut 428

  Scénario: ENF-24 — La denrée d'un tenant est introuvable depuis un autre
    Quand « conseillère en alimentation » d'un autre tenant effectue « la lecture de la poitrine de poulet » du jeu « catalogue »
    Alors la réponse a le statut 404

  Scénario: EF-29 — La gestion de contrats lit le catalogue mais ne l'écrit pas
    Quand « gestionnaire de contrats » effectue « la poitrine de poulet » du jeu « catalogue »
    Alors la réponse a le statut 403

  Scénario: Sans la permission du catalogue, la liste est refusée
    Quand « lectrice des référentiels » effectue « la liste des denrées » du jeu « catalogue »
    Alors la réponse a le statut 403
```
