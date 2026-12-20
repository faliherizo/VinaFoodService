# 64 — Imputation des services de traiteur servis au budget du site

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-57 (le service de traiteur est une sortie prise en compte), EF-51 (consommation du budget du site), ENF-11 (moindre privilège) — [VF-48](../../../docs/stories/VF-48.md), [ADR 0176](../../../docs/adr/0176-imputation-interne-des-services-de-traiteur-servis.md) | [`traiteur.json`](../resources/donnees/traiteur.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend (hypothèse de travail).** Un service de traiteur servi pèse sur le budget du site qui l'a produit : la
valeur des denrées sorties de l'inventaire, plus un forfait par personne que l'organisation fixe pour chaque type de service. Le
coût est imputé une seule fois, au réalisé du site par défaut ; l'organisation peut aussi choisir l'engagé, ou aucune imputation.
Le chef voit sur la demande servie son coût de revient et la référence de l'imputation ; les montants ne sont montrés qu'à qui lit
les coûts. Aucune facture n'est adressée au résident.

**Préparation.** Tenant neuf par scénario ; le contexte du scénario 44 (poulet à la crème actif, types de service désignés). Aucun
stock n'est entré au camp : les sorties d'inventaire valent 0 $, le coût de revient est le forfait × personnes.

```gherkin
# language: fr
Fonctionnalité: Imputation des services de traiteur servis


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
    Et « pilote » a effectué « les types de service de traiteur désignés » du jeu « traiteur »
```


## Paramètres d'imputation du tenant

```gherkin
  Scénario: EF-51 — Sans paramètres, le coût est porté au réalisé du site, sans forfait
    Quand « pilote » effectue « les paramètres d'imputation du traiteur » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.categorie » vaut « CONSOMMATION »
    Et le champ « $.forfaits » compte 0 élément
    Et le champ « $.version » vaut « 0 »

  Scénario: ENF-35 — L'administration fixe le forfait par personne d'un type de service sur la version lue
    Étant donné « pilote » a effectué « l'imputation au budget avec un forfait de 12,50 $ par personne sur la version lue » du jeu « traiteur »
    Quand « chef de cuisine » effectue « les paramètres d'imputation du traiteur » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.forfaits[0].typeTraiteurId » vaut « ${buffet} »
    Et le champ « $.forfaits[0].montantParPersonne » vaut « 12.5 »
    Et le champ « $.version » vaut « 1 »

  Scénario: ENF-35 — Une catégorie inconnue et un forfait négatif sont refusés, chacun sur son champ
    Quand « pilote » effectue « l'imputation à une catégorie inconnue avec un forfait négatif » du jeu « traiteur »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « categorie » avec le code « traiteur.imputation.categorie-invalide »
    Et l'erreur nomme le champ « forfaits[0].montantParPersonne » avec le code « traiteur.imputation.forfait-invalide »

  Scénario: ENF-11 — Le chef de cuisine ne modifie pas les paramètres d'imputation
    Quand « chef de cuisine » effectue « l'imputation sans imputation au budget sur la version lue » du jeu « traiteur »
    Alors la réponse a le statut 403
```

## Service servi, coût de revient et imputation

```gherkin
  Scénario: EF-57 — Le service servi porte son coût de revient et la référence de son imputation
    Étant donné « pilote » a effectué « l'imputation au budget avec un forfait de 12,50 $ par personne sur la version lue » du jeu « traiteur »
    Et « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Et « chef de cuisine » a effectué « l'acceptation avec 20 portions de poulet à la crème » du jeu « traiteur »
    Et « chef de cuisine » a effectué « le service » du jeu « traiteur »
    Quand « chef de cuisine » effectue « la demande » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.coutService.categorie » vaut « CONSOMMATION »
    Et le champ « $.coutService.personnes » vaut « 20 »
    Et le champ « $.coutService.forfaitParPersonne » vaut « 12.5 »
    Et le champ « $.coutService.montant » vaut « 250 »

  Scénario: EF-51 — Le coût du service paraît au journal budgétaire du site, source « traiteur »
    Étant donné « pilote » a effectué « l'imputation au budget avec un forfait de 12,50 $ par personne sur la version lue » du jeu « traiteur »
    Et « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Et « chef de cuisine » a effectué « l'acceptation avec 20 portions de poulet à la crème » du jeu « traiteur »
    Et « chef de cuisine » a effectué « le service » du jeu « traiteur »
    Quand « conseiller budgétaire » effectue « le journal budgétaire de l'exercice en cours » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].source » vaut « TRAITEUR »
    Et le champ « $.elements[0].nature » vaut « CHARGE_INTERNE »
    Et le champ « $.elements[0].siteId » vaut « ${camp} »
    Et le champ « $.elements[0].montant » vaut « 250 »

  Scénario: ENF-11 — Sans la lecture des coûts, la référence est visible mais pas les montants
    Étant donné « pilote » a effectué « l'imputation au budget avec un forfait de 12,50 $ par personne sur la version lue » du jeu « traiteur »
    Et « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Et « chef de cuisine » a effectué « l'acceptation avec 20 portions de poulet à la crème » du jeu « traiteur »
    Et « chef de cuisine » a effectué « le service » du jeu « traiteur »
    Quand « pilote » effectue « la demande » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.coutService.categorie » vaut « CONSOMMATION »
    Et le champ « $.coutService.montant » vaut « null »

  Scénario: EF-51 — Le tenant qui n'impute pas garde le coût sur la demande, sans écriture au journal
    Étant donné « pilote » a effectué « l'imputation sans imputation au budget sur la version lue » du jeu « traiteur »
    Et « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Et « chef de cuisine » a effectué « l'acceptation avec 20 portions de poulet à la crème » du jeu « traiteur »
    Et « chef de cuisine » a effectué « le service » du jeu « traiteur »
    Quand « conseiller budgétaire » effectue « le journal budgétaire de l'exercice en cours » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément
    Quand « chef de cuisine » effectue « la demande » du jeu « traiteur »
    Et le champ « $.coutService.categorie » vaut « AUCUNE »
    Et le champ « $.coutService.montant » vaut « 250 »
```
