# 42 — Tableaux de bord par profil : terrain, gestionnaire, direction, organisation

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-60 (tableaux de bord par profil) — [VF-25](../../../docs/stories/VF-25.md) | [`tableaux-de-bord.json`](../resources/donnees/tableaux-de-bord.json), [`production.json`](../resources/donnees/production.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Chacun ouvre un tableau de bord à son horizon : le terrain voit son site aujourd'hui, le
gestionnaire sa semaine, la direction le mois comparé au précédent, l'organisation le tenant entier. Seuls s'affichent les
indicateurs retenus par l'organisation **et** que la personne peut lire sur le site ; chacun publie sa période. Une personne
sans aucune lecture reçoit un tableau vide, pas un refus (ADR 0141).

**Préparation.** Tenant neuf par scénario, sans composition enregistrée (les neuf indicateurs, dans l'ordre du code, dont les alertes de VF-14) ; le
contexte du scénario 36 jusqu'au dîner d'hier inscrit au camp.

```gherkin
# language: fr
Fonctionnalité: Tableaux de bord par profil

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

## Profils et indicateurs permis (EF-60)

```gherkin
  Scénario: EF-60 — Le chef ouvre le terrain de son site, avec les seuls indicateurs qu'il lit
    Quand « chef de cuisine » effectue « le tableau de bord du terrain au camp » du jeu « tableaux-de-bord »
    Alors la réponse a le statut 200
    Et le champ « $.profil » vaut « TERRAIN »
    Et le champ « $.siteId » vaut « ${camp} »
    Et le champ « $.indicateurs » compte 8 éléments
    Et le champ « $.indicateurs[0].code » vaut « COUTS_SERVIS »

  Scénario: EF-60 — Sans profil demandé, le serveur propose le plus proche du terrain
    Quand « chef de cuisine » effectue « le tableau de bord proposé » du jeu « tableaux-de-bord »
    Alors la réponse a le statut 200
    Et le champ « $.profil » vaut « TERRAIN »
    Et le champ « $.profils[0] » vaut « TERRAIN »

  Scénario: EF-60 — La direction voit le mois, comparé au précédent, sans les indicateurs qu'elle ne lit pas
    Quand « gestionnaire de contrats » effectue « le tableau de bord de la direction » du jeu « tableaux-de-bord »
    Alors la réponse a le statut 200
    Et le champ « $.profil » vaut « DIRECTION »
    Et le champ « $.indicateurs » compte 3 éléments
    Et le champ « $.indicateurs[0].horizon » vaut « PERIODE »
    Et le champ « $.indicateurs[2].code » vaut « CYCLES_EN_VALIDATION »

  Scénario: EF-60 — Sans aucune lecture, le tableau est vide et non refusé
    Quand « commis de cuisine » effectue « le tableau de bord proposé » du jeu « tableaux-de-bord »
    Alors la réponse a le statut 200
    Et le champ « $.profils » compte 0 élément
    Et le champ « $.indicateurs » compte 0 élément
```

## Demandes invalides (EF-60)

```gherkin
  Scénario: EF-60 — Un profil inconnu est nommé
    Quand « chef de cuisine » effectue « le tableau de bord d'un profil inconnu » du jeu « tableaux-de-bord »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « profil » avec le code « pilotage.tableau.profil-invalide »

  Scénario: EF-60 — La vue de l'organisation ne se restreint pas à un site
    Quand « gestionnaire de contrats » effectue « le tableau de bord de l'organisation pour le camp » du jeu « tableaux-de-bord »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « siteId » avec le code « pilotage.tableau.site-hors-profil »

  Scénario: EF-60 — Un site hors de la portée n'existe pas
    Quand « chef de cuisine » effectue « le tableau de bord du terrain d'un site inconnu » du jeu « tableaux-de-bord »
    Alors la réponse a le statut 404
```
