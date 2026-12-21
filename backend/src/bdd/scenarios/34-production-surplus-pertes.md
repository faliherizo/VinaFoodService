# 34 — Production planifiée, produite, servie ; surplus et pertes

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-45 (production planifiée, produite et servie, écart motivé ; registre des surplus et durée de conservation), EF-46 (registre des pertes par catégorie), EF-50 (causes des pertes), EF-63 (avertissement d'une perte qui dépasse la production) — [VF-13](../../../docs/stories/VF-13.md) | [`production.json`](../resources/donnees/production.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le chef de cuisine inscrit, pour chaque repas du site, les portions planifiées, produites puis
servies de chaque mets ; un écart entre le planifié et le produit qui dépasse le seuil fixé par le tenant exige un motif. Les
portions restantes sont inscrites comme surplus, rangées dans un lieu de stockage du site et utilisables jusqu'à la limite que fixe
la durée de conservation du tenant. Chaque perte est classée dans une catégorie et une cause que le tenant désigne, valorisée au
coût de revient du jour — valeur que seul voit qui lit les coûts —, jamais modifiée mais corrigée une seule fois, et une perte
qui dépasse la production inscrite doit être confirmée.

**Préparation.** Tenant neuf par scénario ; le contexte du scénario 31 jusqu'au poulet à la crème actif (0,75 $ la portion au
camp), puis la pilote désigne les types de repas, les catégories et les causes de pertes, et ajoute la chambre froide du camp.

```gherkin
# language: fr
Fonctionnalité: Production planifiée, produite, servie ; surplus et pertes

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
    Et « pilote » a effectué « les référentiels de la production désignés » du jeu « production »
    Et « pilote » a effectué « la chambre froide du camp » du jeu « production »
```

## Production du repas (EF-45)

```gherkin
  Scénario: EF-45 — La production du dîner est inscrite puis rendue dans la journée, avec son écart
    Étant donné « chef de cuisine » a effectué « la production du dîner d'hier » du jeu « production »
    Quand « chef de cuisine » effectue « la journée d'hier » du jeu « production »
    Alors la réponse a le statut 200
    Et le champ « $.productions » compte 1 élément
    Et le champ « $.productions[0].nomMets » vaut « Poulet à la crème »
    Et le champ « $.productions[0].ecartPourcentage » vaut « 3.3 »
    Et le champ « $.productions[0].etat » vaut « SERVI »

  Scénario: EF-45 — Un écart au-delà du seuil du tenant, sans motif, est refusé sur son champ
    Quand « chef de cuisine » effectue « une production d'hier très au-dessus du planifié, sans motif » du jeu « production »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « lignes[0].motifEcart » avec le code « production.production.motif-requis »

  Scénario: EF-45 — Un écart motivé est inscrit et son motif rendu
    Étant donné « chef de cuisine » a effectué « une production d'hier très au-dessus du planifié, motivée » du jeu « production »
    Quand « chef de cuisine » effectue « la journée d'hier » du jeu « production »
    Alors la réponse a le statut 200
    Et le champ « $.productions[0].motifEcart » vaut « Équipe de relève arrivée »

  Scénario: EF-45 — Le seuil d'écart est une donnée du tenant
    Étant donné « pilote » a effectué « le seuil d'écart à 50 % sur la version lue » du jeu « production »
    Quand « chef de cuisine » effectue « une production d'hier très au-dessus du planifié, sans motif » du jeu « production »
    Alors la réponse a le statut 204

  Scénario: EF-45 — Les paramètres se remplacent sur la version lue
    Étant donné « pilote » a effectué « le seuil d'écart à 50 % sur la version lue » du jeu « production »
    Quand « pilote » effectue « les paramètres de production » du jeu « production »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "1" »
    Et le champ « $.seuilEcartPourcentage » vaut « 50 »

  Scénario: EF-45 — Les paramètres écrits sur une version dépassée sont refusés
    Étant donné « pilote » a effectué « le seuil d'écart à 50 % sur la version lue » du jeu « production »
    Quand « pilote » effectue « le seuil d'écart à 50 % sur la version lue » du jeu « production »
    Alors la réponse a le statut 409

  Scénario: EF-45 — Le commis de cuisine inscrit la production mais ne fixe pas les paramètres
    Quand « commis de cuisine » effectue « le seuil d'écart à 50 % sur la version lue » du jeu « production »
    Alors la réponse a le statut 403

  Scénario: EF-45 — La journée d'un site d'un autre tenant est introuvable
    Quand « chef de cuisine » d'un autre tenant effectue « la journée d'hier » du jeu « production »
    Alors la réponse a le statut 404

  Scénario: EF-45 — La production sur le site d'un autre tenant est refusée sur son champ
    Quand « chef de cuisine » d'un autre tenant effectue « la production du dîner d'hier » du jeu « production »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « siteId » avec le code « production.production.site-inconnu »
```

## Surplus (EF-45)

```gherkin
  Scénario: EF-45 — Le surplus rangé est utilisable jusqu'à la limite de conservation, sans réemploi proposé
    Étant donné « chef de cuisine » a effectué « le surplus de poulet à la chambre froide » du jeu « production »
    Quand « chef de cuisine » effectue « les surplus utilisables hier » du jeu « production »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].nomLieu » vaut « Chambre froide »
    Et le champ « $.elements[0].utiliserAuPlusTard » vaut « ${aujourdhui+1} »
    Et le champ « $.elements[0].reemploi » vaut « AUCUN_PROPOSE »
```

## Pertes (EF-46, EF-50, EF-63)

```gherkin
  Scénario: EF-46, EF-50 — La perte classée est valorisée au coût de revient pour qui lit les coûts
    Étant donné « chef de cuisine » a effectué « la production du dîner d'hier » du jeu « production »
    Et « chef de cuisine » a effectué « la perte de 3 portions » du jeu « production »
    Quand « chef de cuisine » effectue « les pertes d'hier » du jeu « production »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].objet.nom » vaut « Poulet à la crème »
    Et le champ « $.elements[0].valeur » vaut « 2.25 »
    Et le champ « $.elements[0].valeurPartielle » vaut « false »

  Scénario: EF-50 — Le commis lit la perte sans sa valeur
    Étant donné « chef de cuisine » a effectué « la production du dîner d'hier » du jeu « production »
    Et « chef de cuisine » a effectué « la perte de 3 portions » du jeu « production »
    Quand « commis de cuisine » effectue « les pertes d'hier » du jeu « production »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].quantite » vaut « 3 »
    Et le champ « $.elements[0].valeur » vaut « null »

  Scénario: EF-46 — Une catégorie que le tenant n'a pas désignée est refusée sur son champ
    Étant donné « pilote » a effectué « une catégorie retirée » du jeu « production »
    Quand « chef de cuisine » effectue « la perte classée dans une catégorie retirée » du jeu « production »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « categorieId » avec le code « production.perte.categorie-inconnue »

  Scénario: EF-46 — La perte corrigée est remplacée dans le registre, jamais modifiée
    Étant donné « chef de cuisine » a effectué « la production du dîner d'hier » du jeu « production »
    Et « chef de cuisine » a effectué « la perte de 3 portions » du jeu « production »
    Et « chef de cuisine » a effectué « la correction de la perte à 2 portions » du jeu « production »
    Quand « chef de cuisine » effectue « les pertes d'hier » du jeu « production »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].quantite » vaut « 2 »
    Et le champ « $.elements[0].correction.perteId » vaut « ${perte} »

  Scénario: EF-50 — Une perte ne se corrige qu'une fois
    Étant donné « chef de cuisine » a effectué « la production du dîner d'hier » du jeu « production »
    Et « chef de cuisine » a effectué « la perte de 3 portions » du jeu « production »
    Et « chef de cuisine » a effectué « la correction de la perte à 2 portions » du jeu « production »
    Quand « chef de cuisine » effectue « la correction de la perte à 2 portions » du jeu « production »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « production.perte.deja-corrigee »

  Scénario: EF-63 — Une perte qui dépasse la production inscrite demande une confirmation
    Étant donné « chef de cuisine » a effectué « la production du dîner d'hier » du jeu « production »
    Quand « chef de cuisine » effectue « la perte de 70 portions » du jeu « production »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « quantite » avec le code « production.perte.depasse-production »

  Scénario: EF-63 — La perte confirmée malgré le dépassement est inscrite
    Étant donné « chef de cuisine » a effectué « la production du dîner d'hier » du jeu « production »
    Quand « chef de cuisine » effectue « la perte de 70 portions confirmée » du jeu « production »
    Alors la réponse a le statut 201
```
