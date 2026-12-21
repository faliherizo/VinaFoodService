# 36 — Rapports de coûts : périodes, consolidation, comparaison, évolution et export

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-13 (rapports par période), EF-14 (consolidation par recette, menu ou site), EF-15 (comparaison entre périodes), EF-16 (évolution dans le temps, attribution des variations et export) — [VF-24](../../../docs/stories/VF-24.md) | [`pilotage.json`](../resources/donnees/pilotage.json), [`production.json`](../resources/donnees/production.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le gestionnaire produit, pour une période choisie (jour, semaine, mois, trimestre, année), le coût
des portions servies ou la valeur des pertes, consolidé par recette, par menu, par site, par prestataire ou pour l'organisation
entière ; il compare deux périodes et voit la part de l'écart due aux prix, aux ingrédients et aux recettes ; il suit l'évolution
sur plusieurs périodes et exporte le rapport. Chacun ne voit que les sites où il lit les rapports **et** les coûts.

**Préparation.** Tenant neuf par scénario ; le contexte du scénario 34 jusqu'au dîner d'hier inscrit au camp (50 portions du
poulet à la crème servies).

```gherkin
# language: fr
Fonctionnalité: Rapports de coûts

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
    Et « chef de cuisine » a effectué « la production du dîner d'hier » du jeu « production »
```

## Périodes et consolidation (EF-13, EF-14)

```gherkin
  Scénario: EF-13 — Le rapport du mois, consolidé par recette, nomme sa méthode
    Quand « gestionnaire de contrats » effectue « le rapport du mois par recette » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.rapport » vaut « SERVI »
    Et le champ « $.lignes.elements » compte 1 élément
    Et le champ « $.lignes.elements[0].libelle » vaut « Poulet à la crème »
    Et le champ « $.explication.methode » vaut « SEQUENTIELLE »

  Scénario: EF-14 — Consolidé par menu, la ligne porte le type de repas désigné par le tenant
    Quand « gestionnaire de contrats » effectue « le rapport du mois par menu » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements[0].libelle » vaut « Dîner »

  Scénario: EF-13 — Les paramètres invalides sont tous nommés
    Quand « gestionnaire de contrats » effectue « un rapport mal paramétré » du jeu « pilotage »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « rapport » avec le code « pilotage.rapport.rapport-invalide »
    Et l'erreur nomme le champ « axe » avec le code « pilotage.rapport.axe-invalide »
```

## Comparaison, portée et évolution (EF-14, EF-15, EF-16)

```gherkin
  Scénario: EF-15 — Le mois se compare à une autre période, écart attribué
    Quand « gestionnaire de contrats » effectue « le rapport du mois par site comparé au mois précédent » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements » compte 1 élément
    Et le champ « $.lignes.elements[0].libelle » vaut « Camp Nord »
    Et le champ « $.lignes.elements[0].montantA » vaut « 37.5 »
    Et le champ « $.lignes.elements[0].montantB » vaut « 0 »
    Et le champ « $.lignes.elements[0].ecart » vaut « -37.5 »

  Scénario: EF-14 — Un rapport se restreint à un site de la portée
    Quand « chef de cuisine » effectue « le rapport du mois pour le camp » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements » compte 1 élément

  Scénario: EF-14 — Un site hors de la portée n'existe pas
    Quand « gestionnaire de contrats » effectue « le rapport d'un site inconnu » du jeu « pilotage »
    Alors la réponse a le statut 404

  Scénario: EF-16 — L'évolution rend six périodes, de la plus ancienne à la plus récente
    Quand « gestionnaire de contrats » effectue « l'évolution des six derniers mois » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.points » compte 6 éléments
```

## Export et refus (EF-16)

```gherkin
  Scénario: EF-16 — Le rapport s'exporte en CSV
    Quand « gestionnaire de contrats » effectue « l'export CSV du rapport » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et l'en-tête « Content-Type » vaut « text/csv;charset=UTF-8 »

  Scénario: EF-13 — Sans la lecture des rapports, l'accès est refusé
    Quand « commis de cuisine » effectue « le rapport du mois par recette » du jeu « pilotage »
    Alors la réponse a le statut 403

  Scénario: EF-13 — Les références ne proposent que les sites lisibles
    Quand « chef de cuisine » effectue « les références des rapports » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.sites » compte 1 élément
```
