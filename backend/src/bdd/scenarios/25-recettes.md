# 25 — Bottin de recettes

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-01 (une seule recette active par mets), EF-03 (recette complète, allergènes calculés), EF-04 (portions de base et rendement), EF-05 (mise à l'échelle avec conversion d'unités), EF-06 (ustensiles de service), ENF-05 (édition concurrente), ENF-11 (moindre privilège), ENF-24 (isolement) — [VF-04](../../../docs/stories/VF-04.md) | [`recettes.json`](../resources/donnees/recettes.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La conseillère en alimentation tient un bottin de recettes standardisées : une seule recette par
mets, quelle que soit l'écriture de son nom, et une seule version active à la fois. Une recette se rédige en brouillon : portions de
base, portion servie, pertes à la préparation et à la cuisson (d'où le rendement), mode et temps de cuisson, consignes de maintien de
la qualité, ingrédients tirés du catalogue, étapes et ustensiles de service. Les allergènes ne se saisissent pas : ils viennent des
denrées. Une version activée ne change plus ; la modifier, c'est ouvrir une nouvelle version, qui remplace l'ancienne à son
activation. Le chef de cuisine propose des modifications ; seule une personne qui approuve active une version. La recette se lit
pour le nombre de portions à produire, quantités converties.

**Préparation.** Tenant neuf par scénario ; la pilote crée et désigne les catalogues du catalogue (catégories, unités, allergènes)
et ceux de la recette (types de plats, modes de cuisson, ustensiles) ; la conseillère crée la poitrine de poulet, au kilogramme,
puis le poulet à la crème, pour 10 portions, dont la première version est un brouillon.

```gherkin
# language: fr
Fonctionnalité: Bottin de recettes

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « les catalogues de la recette désignés » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « conseillère en alimentation » a effectué « le poulet à la crème » du jeu « recettes »
```

## Un mets, une recette, une version active (EF-01)

```gherkin
  Scénario: EF-01 — La recette créée commence par un brouillon, sans version active
    Quand « chef de cuisine » effectue « la lecture de la recette » du jeu « recettes »
    Alors la réponse a le statut 200
    Et le champ « $.etat » vaut « BROUILLON »
    Et le champ « $.versionBrouillon » vaut « 1 »
    Et l'en-tête « ETag » vaut « "0" »

  Scénario: EF-01 — Un second mets du même nom, à la casse et aux espaces près, est refusé
    Quand « conseillère en alimentation » effectue « le même mets écrit autrement » du jeu « recettes »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « recette.mets.deja-existant »

  Scénario: EF-01 — Une recette n'a qu'un brouillon à la fois
    Quand « conseillère en alimentation » effectue « l'ouverture d'un second brouillon » du jeu « recettes »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « recette.brouillon.deja-ouvert »

  Scénario: EF-01 — La nouvelle version activée remplace l'ancienne, qui reste lisible
    Étant donné « conseillère en alimentation » a effectué « le brouillon complet » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « l'activation de la version 1 » du jeu « recettes »
    Et « chef de cuisine » a effectué « l'ouverture de la version 2 » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « l'activation de la version 2 » du jeu « recettes »
    Quand « chef de cuisine » effectue « la lecture de la recette » du jeu « recettes »
    Alors la réponse a le statut 200
    Et le champ « $.versionActive » vaut « 2 »
    Et le champ « $.versions[0].etat » vaut « REMPLACEE »
    Et le champ « $.versions[1].etat » vaut « ACTIVE »

  Scénario: EF-01 — Le bottin se filtre sur les recettes actives
    Étant donné « conseillère en alimentation » a effectué « le brouillon complet » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « l'activation de la version 1 » du jeu « recettes »
    Quand « chef de cuisine » effectue « les recettes actives » du jeu « recettes »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].nom » vaut « Poulet à la crème »

  Scénario: EF-01 — Le bottin se cherche sans égard à la casse
    Quand « chef de cuisine » effectue « la recherche en majuscules » du jeu « recettes »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
```

## Contenu de la recette, rendement et ustensiles (EF-03, EF-04, EF-06)

```gherkin
  Scénario: EF-03 — Les listes de choix viennent des catalogues désignés par le tenant
    Quand « chef de cuisine » effectue « les listes de choix de la recette » du jeu « recettes »
    Alors la réponse a le statut 200
    Et le champ « $.typesPlat[0].id » vaut « ${casserole} »
    Et le champ « $.modesCuisson[0].code » vaut « FOUR »

  Scénario: EF-04 — Le brouillon complet porte le rendement tiré des pertes, le maintien et les ustensiles
    Étant donné « conseillère en alimentation » a effectué « le brouillon complet » du jeu « recettes »
    Quand « chef de cuisine » effectue « la lecture de la version 1 » du jeu « recettes »
    Alors la réponse a le statut 200
    Et le champ « $.rendement » vaut « 85.5 »
    Et le champ « $.temperatureMaintien » vaut « 60 »
    Et le champ « $.ingredients[0].precision » vaut « en cubes »
    Et le champ « $.etapes » compte 2 éléments
    Et le champ « $.ustensiles[0].ustensileId » vaut « ${louche} »

  Scénario: EF-03 — Les allergènes de la recette viennent de ses denrées
    Étant donné « conseillère en alimentation » a effectué « la déclaration du lait en traces » du jeu « catalogue »
    Et « conseillère en alimentation » a effectué « le brouillon complet » du jeu « recettes »
    Quand « chef de cuisine » effectue « la lecture de la version 1 » du jeu « recettes »
    Alors le champ « $.allergenes[0].allergeneId » vaut « ${lait} »
    Et le champ « $.allergenes[0].presence » vaut « TRACES »

  Scénario: EF-03 — Un brouillon fautif est refusé en nommant chaque champ
    Quand « conseillère en alimentation » effectue « un brouillon fautif » du jeu « recettes »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « portionsBase » avec le code « recette.portions.invalides »
    Et l'erreur nomme le champ « pertePreparation » avec le code « recette.perte.invalide »
    Et l'erreur nomme le champ « temperatureCuisson » avec le code « recette.temperature.invalide »

  Scénario: EF-03 — Un brouillon sans ingrédient ni étape ne s'active pas
    Quand « conseillère en alimentation » effectue « l'activation du brouillon vide » du jeu « recettes »
    Alors la réponse a le statut 422
    Et la réponse est refusée avec le code « recette.version.incomplete »
```

## Mise à l'échelle (EF-05)

```gherkin
  Scénario: EF-05 — La recette se lit pour le nombre de portions à produire
    Étant donné « conseillère en alimentation » a effectué « le brouillon complet » du jeu « recettes »
    Quand « chef de cuisine » effectue « la version 1 pour 148 portions » du jeu « recettes »
    Alors la réponse a le statut 200
    Et le champ « $.echelle.portions » vaut « 148 »
    Et le champ « $.echelle.facteur » vaut « 14.8 »
    Et le champ « $.ingredients[0].quantiteAProduire » vaut « 22.2 »
```

## Droits, édition concurrente et isolement (ENF-11, ENF-05, ENF-24)

```gherkin
  Scénario: ENF-11 — Le chef de cuisine propose, mais n'active pas
    Étant donné « chef de cuisine » a effectué « le brouillon complet » du jeu « recettes »
    Quand « chef de cuisine » effectue « l'activation de la version 1 » du jeu « recettes »
    Alors la réponse a le statut 403

  Scénario: ENF-05 — La fiche ne se modifie qu'avec la version lue, et jamais avec une version dépassée
    Étant donné « conseillère en alimentation » a effectué « le renommage de la fiche » du jeu « recettes »
    Quand « conseillère en alimentation » effectue « le renommage de la fiche » du jeu « recettes »
    Alors la réponse a le statut 409

  Scénario: ENF-05 — Une modification sans version lue est refusée
    Quand « conseillère en alimentation » effectue « le renommage sans version lue » du jeu « recettes »
    Alors la réponse a le statut 428

  Scénario: ENF-24 — La recette d'un autre tenant est introuvable
    Quand « chef de cuisine » d'un autre tenant effectue « la lecture de la recette » du jeu « recettes »
    Alors la réponse a le statut 404
    Et la réponse est refusée avec le code « recette.recette.introuvable »

  Scénario: EF-01 — Une version inexistante est introuvable
    Quand « chef de cuisine » effectue « la lecture de la version 9 » du jeu « recettes »
    Alors la réponse a le statut 404
    Et la réponse est refusée avec le code « recette.version.introuvable »
```
