# 29 — Coût de revient des recettes au site

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-08 (coût de revient par recette et par portion), EF-10 (coût selon le fournisseur et le site), EF-12 (intervalles de coût) — [VF-06](../../../docs/stories/VF-06.md) | [`cout-de-revient.json`](../resources/donnees/cout-de-revient.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`recettes.json`](../resources/donnees/recettes.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le coût d'un plat dépend du site où il est servi : le fournisseur qui dessert ce site fixe le prix
des ingrédients. La conseillère en alimentation voit, au site, le coût de chaque recette et de chaque portion, et le classe
« moins cher », « neutre » ou « plus cher » selon les bornes qu'elle fixe par type de plat. Un ingrédient sans prix au site n'est
jamais compté à 0 $ : le coût est alors partiel et n'entre dans aucun intervalle.

**Préparation.** Tenant neuf par scénario ; le camp est desservi par le contrat CA-2026-014 de Distribution Nord, dont la première
liste (il y a 30 jours) vaut 89,50 $ la caisse de 18 kg de poitrine de poulet ; le poulet à la crème (1,5 kg de poulet pour 10
portions) est actif. Coût attendu : 1,5 × 89,50 ÷ 18 = 7,4583 $, soit **7,46 $** et **0,75 $** la portion (un seul arrondi).

```gherkin
# language: fr
Fonctionnalité: Coût de revient des recettes au site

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
```

## Coût selon le fournisseur du site (EF-08, EF-10)

```gherkin
  Scénario: EF-10 — Les fournisseurs du site sont ceux des contrats qui le desservent
    Quand « chef de cuisine » effectue « les fournisseurs du camp » du jeu « cout-de-revient »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 1 élément
    Et le champ « $[0].nom » vaut « Distribution Nord »

  Scénario: EF-08 — Le coût de la recette et de la portion suit le prix du fournisseur du site
    Quand « chef de cuisine » effectue « le coût des recettes au camp » du jeu « cout-de-revient »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].nom » vaut « Poulet à la crème »
    Et le champ « $.elements[0].cout » vaut « 7.46 »
    Et le champ « $.elements[0].coutParPortion » vaut « 0.75 »
    Et le champ « $.elements[0].estPartiel » vaut « false »
    Et le champ « $.elements[0].lignes[0].offre.codeProduit » vaut « DN-44120 »
    Et le champ « $.elements[0].lignes[0].offre.fournisseur » vaut « Distribution Nord »

  Scénario: EF-10 — Au site qu'aucun contrat ne dessert, l'ingrédient est sans prix et le coût partiel
    Étant donné « pilote » a effectué « le chantier » du jeu « cout-de-revient »
    Quand « chef de cuisine » effectue « le coût des recettes au chantier » du jeu « cout-de-revient »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].estPartiel » vaut « true »
    Et le champ « $.elements[0].cout » vaut « 0.0 »
    Et le champ « $.elements[0].lignes[0].cause » vaut « SANS_PRIX »
    Et le champ « $.elements[0].intervalle » vaut « null »

  Scénario: EF-10 — Un site qu'aucun contrat ne dessert n'a aucun fournisseur
    Étant donné « pilote » a effectué « le chantier » du jeu « cout-de-revient »
    Quand « chef de cuisine » effectue « les fournisseurs du chantier » du jeu « cout-de-revient »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 0 élément

  Scénario: EF-10 — Avant le début du contrat, le prix n'est pas encore en vigueur au site
    Quand « chef de cuisine » effectue « le coût des recettes au camp avant tout contrat » du jeu « cout-de-revient »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].estPartiel » vaut « true »

  Scénario: EF-08 — Le site est exigé
    Quand « chef de cuisine » effectue « le coût des recettes sans site » du jeu « cout-de-revient »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « siteId » avec le code « cout.site.requis »

  Scénario: EF-08 — Le site d'un autre tenant est introuvable
    Quand « chef de cuisine » d'un autre tenant effectue « le coût des recettes au camp » du jeu « cout-de-revient »
    Alors la réponse a le statut 404
```

## Intervalles de coût (EF-12)

```gherkin
  Scénario: EF-12 — Entre les bornes de son type de plat, le coût par portion est neutre
    Étant donné « conseillère en alimentation » a effectué « les bornes de la casserole » du jeu « cout-de-revient »
    Quand « chef de cuisine » effectue « le coût des recettes au camp » du jeu « cout-de-revient »
    Alors le champ « $.elements[0].intervalle » vaut « NEUTRE »

  Scénario: EF-12 — Au-dessus de la borne haute, le plat est classé plus cher
    Étant donné « conseillère en alimentation » a effectué « les bornes de la casserole » du jeu « cout-de-revient »
    Et « conseillère en alimentation » a effectué « les bornes qui rendent la casserole chère » du jeu « cout-de-revient »
    Quand « chef de cuisine » effectue « le coût des recettes au camp » du jeu « cout-de-revient »
    Alors le champ « $.elements[0].intervalle » vaut « PLUS_CHER »

  Scénario: EF-12 — Les bornes enregistrées sont versionnées
    Quand « conseillère en alimentation » effectue « les bornes de la casserole » du jeu « cout-de-revient »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »

  Scénario: EF-12 — Les bornes se lisent avec leur version
    Étant donné « conseillère en alimentation » a effectué « les bornes de la casserole » du jeu « cout-de-revient »
    Quand « chef de cuisine » effectue « la liste des bornes » du jeu « cout-de-revient »
    Alors la réponse a le statut 200
    Et le champ « $[0].borneBasse » vaut « 0.7 »
    Et le champ « $[0].version » vaut « 1 »

  Scénario: EF-12 — Une borne haute sous la borne basse est refusée sur son champ
    Quand « conseillère en alimentation » effectue « les bornes inversées » du jeu « cout-de-revient »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « borneHaute » avec le code « cout.bornes.ordre »

  Scénario: EF-12 — Des bornes écrites sur une version dépassée sont refusées
    Étant donné « conseillère en alimentation » a effectué « les bornes de la casserole » du jeu « cout-de-revient »
    Quand « conseillère en alimentation » effectue « les bornes sur une version dépassée » du jeu « cout-de-revient »
    Alors la réponse a le statut 409

  Scénario: EF-12 — Des bornes sans version lue sont refusées
    Quand « conseillère en alimentation » effectue « les bornes sans version lue » du jeu « cout-de-revient »
    Alors la réponse a le statut 428

  Scénario: EF-12 — Le chef de cuisine lit les coûts sans fixer les bornes
    Quand « chef de cuisine » effectue « les bornes de la casserole » du jeu « cout-de-revient »
    Alors la réponse a le statut 403
```
