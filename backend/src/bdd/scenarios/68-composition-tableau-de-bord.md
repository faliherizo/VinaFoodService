# 68 — Composition du tableau de bord par profil et indicateur budget

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-60 (tableau de bord de chaque profil), ENF-11 (moindre privilège), ENF-24 (version lue) — [VF-52](../../../docs/stories/VF-52.md) | [`profils-tableau-de-bord.json`](../resources/donnees/profils-tableau-de-bord.json), [`tableaux-de-bord.json`](../resources/donnees/tableaux-de-bord.json) et les jeux du scénario 42 | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le tenant compose un tableau de bord pour chacun de ses profils, qui sont des données rattachées à
ses rôles : la personne voit la composition du profil de son rôle, sinon celle du tenant. Un rôle ne relève que d'un profil. Le
budget qu'une personne ne lit pas est annoncé indisponible, pas caché ni chiffré (ADR 0180).

**Préparation.** Le contexte du scénario 42 ; le rôle du chef de cuisine retenu, puis rattaché par la pilote au profil
« Terrain » (présences prévues, budget).

```gherkin
# language: fr
Fonctionnalité: Composition du tableau de bord par profil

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
    Et le rôle de « chef de cuisine » est retenu sous « rôle du chef »
    Et « pilote » a effectué « le profil Terrain du rôle du chef » du jeu « profils-tableau-de-bord »
```

## Composition du profil (EF-60)

```gherkin
  Scénario: EF-60 — Le chef voit la composition du profil de son rôle, et le budget qu'il ne lit pas est annoncé
    Quand « chef de cuisine » effectue « le tableau de bord proposé » du jeu « tableaux-de-bord »
    Alors la réponse a le statut 200
    Et le champ « $.composition » vaut « Terrain »
    Et le champ « $.indicateurs » compte 2 éléments
    Et le champ « $.indicateurs[0].code » vaut « PRESENCES_PREVUES »
    Et le champ « $.indicateurs[1].code » vaut « BUDGET »
    Et le champ « $.indicateurs[1].etat » vaut « INDISPONIBLE »
    Et le champ « $.indicateurs[1].motif » vaut « pilotage.indicateur.non-permis »

  Scénario: EF-60 — Une fois le profil retiré, le chef retrouve la composition du tenant
    Étant donné « pilote » a effectué « le retrait du profil Terrain » du jeu « profils-tableau-de-bord »
    Quand « chef de cuisine » effectue « le tableau de bord du terrain au camp » du jeu « tableaux-de-bord »
    Alors la réponse a le statut 200
    Et le champ « $.indicateurs » compte 8 éléments
```

## Règles du profil (EF-60, ENF-11, ENF-24)

```gherkin
  Scénario: EF-60 — Un rôle ne relève que d'un profil
    Quand « pilote » effectue « un second profil du même rôle » du jeu « profils-tableau-de-bord »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « roles[0] » avec le code « configuration.tableau.role-deja-rattache »

  Scénario: ENF-24 — La modification exige la version lue
    Quand « pilote » effectue « la modification du profil sans version lue » du jeu « profils-tableau-de-bord »
    Alors la réponse a le statut 428
    Quand « pilote » effectue « la modification du profil sur une version dépassée » du jeu « profils-tableau-de-bord »
    Alors la réponse a le statut 409
    Quand « pilote » effectue « la modification du profil sur la version lue » du jeu « profils-tableau-de-bord »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »

  Scénario: ENF-11 — Seule l'administration de la configuration compose les profils
    Quand « chef de cuisine » effectue « un second profil du même rôle » du jeu « profils-tableau-de-bord »
    Alors la réponse a le statut 403
```
