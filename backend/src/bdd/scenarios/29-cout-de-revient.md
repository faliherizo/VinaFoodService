# 29 — Coût de revient des recettes au site

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-08 (coût de revient par recette et par portion), EF-10 (coût selon le fournisseur et le site), EF-12 (intervalles de coût) — [VF-06](../../../docs/stories/VF-06.md) ; EF-02 (coût de la variante d'un gabarit), EF-05 (coût du lot), EF-08 (coût au bottin) — [VF-88](../../../docs/stories/VF-88.md) | [`cout-de-revient.json`](../resources/donnees/cout-de-revient.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`recettes.json`](../resources/donnees/recettes.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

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

## Coût d'une version, de sa variante et de son lot ; coût d'une page du bottin (EF-02, EF-05, EF-08 — VF-88)

**Ce que le client attend.** La fiche d'une recette dit son coût, et le coût du lot qu'on met à l'échelle. Pour un gabarit, la
variante choisie recalcule le coût sans créer de recette, comme elle recalcule les allergènes et la valeur nutritive : un substitut
qu'aucun fournisseur du site ne vend rend le coût partiel, jamais compté à 0 $. Le bottin montre le coût de chaque recette de la page
en une seule lecture.

```gherkin
  Scénario: EF-05 — Le coût du lot de 20 portions est le double du coût de la recette de 10 portions, arrondi une fois
    Quand « chef de cuisine » effectue « le coût de la version 1 au camp pour 20 portions » du jeu « cout-de-revient »
    Alors la réponse a le statut 200
    Et le champ « $.cout.cout » vaut « 7.46 »
    Et le champ « $.cout.devise » vaut « CAD »
    Et le champ « $.lot.portions » vaut « 20 »
    Et le champ « $.lot.cout » vaut « 14.92 »

  Scénario: EF-02 — Le gabarit tel que prévu est chiffré au prix du poulet
    Étant donné « conseillère en alimentation » a effectué « le tofu ferme » du jeu « cout-de-revient »
    Et « conseillère en alimentation » a effectué « l'ouverture de la version 2 » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « le gabarit de la protéine en version 2 » du jeu « cout-de-revient »
    Quand « chef de cuisine » effectue « le coût du gabarit tel que prévu au camp » du jeu « cout-de-revient »
    Alors la réponse a le statut 200
    Et le champ « $.cout.version » vaut « 2 »
    Et le champ « $.cout.cout » vaut « 7.46 »
    Et le champ « $.cout.estPartiel » vaut « false »

  Scénario: EF-02 — La variante au tofu recalcule le coût sans créer de recette : sans prix au camp, il est partiel
    Étant donné « conseillère en alimentation » a effectué « le tofu ferme » du jeu « cout-de-revient »
    Et « conseillère en alimentation » a effectué « l'ouverture de la version 2 » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « le gabarit de la protéine en version 2 » du jeu « cout-de-revient »
    Quand « chef de cuisine » effectue « le coût de la variante au tofu au camp » du jeu « cout-de-revient »
    Alors la réponse a le statut 200
    Et le champ « $.cout.estPartiel » vaut « true »
    Et le champ « $.cout.lignes[0].denreeId » vaut « ${tofu} »
    Et le champ « $.cout.lignes[0].quantite » vaut « 1.2 »
    Et le champ « $.cout.lignes[0].cause » vaut « SANS_PRIX »
    Et le champ « $.cout.intervalle » vaut « null »

  Scénario: EF-02 — Une denrée qui n'est pas un substitut déclaré ne fait pas de variante
    Quand « chef de cuisine » effectue « le coût de la version 1 avec un substitut non prévu » du jeu « cout-de-revient »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « substitution » avec le code « recette.substitution.non-prevue »

  Scénario: EF-05 — Des portions à produire hors bornes sont refusées
    Quand « chef de cuisine » effectue « le coût de la version 1 pour 0 portion » du jeu « cout-de-revient »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « portions » avec le code « cout.portions.invalides »

  Scénario: EF-08 — Le coût d'une version inconnue est introuvable
    Quand « chef de cuisine » effectue « le coût de la version 9 au camp » du jeu « cout-de-revient »
    Alors la réponse a le statut 404

  Scénario: EF-08 — Le bottin lit le coût de sa page en une lecture ; une recette inconnue en est absente
    Quand « chef de cuisine » effectue « le coût des recettes de la page du bottin au camp » du jeu « cout-de-revient »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 1 élément
    Et le champ « $[0].coutParPortion » vaut « 0.75 »
    Et le champ « $[0].devise » vaut « CAD »

  Scénario: EF-08 — Une page du bottin sans recette est refusée
    Quand « chef de cuisine » effectue « le coût de la page du bottin sans recette » du jeu « cout-de-revient »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « recetteId » avec le code « cout.recettes.selection-invalide »

  Scénario: EF-08 — Le fournisseur ne lit pas le coût d'une recette
    Quand « fournisseur du portail » effectue « le coût de la version 1 au camp pour 20 portions » du jeu « cout-de-revient »
    Alors la réponse a le statut 403
```
