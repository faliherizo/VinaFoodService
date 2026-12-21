# 35 — Popularité relative des plats, expliquée ; paramètres du tenant

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-23 (popularité relative d'un choix selon les autres choix, le contingent, la saison et le site), EF-24 (menus composés selon la popularité : la règle `popularite-minimale` est éprouvée par le [scénario 76](76-regles-de-composition.md)), ENF-35 (aucune référence statique), ENF-11 (moindre privilège) — [VF-17](../../../docs/stories/VF-17.md), [ADR 0126](../../../docs/adr/0126-popularite-relative-parts-observees-et-composition-par-popularite.md), [ADR 0104](../../../docs/adr/0104-recommandations-explicables-par-strategies.md) | [`popularite.json`](../resources/donnees/popularite.json), [`production.json`](../resources/donnees/production.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La conseillère en alimentation connaît la part de chaque type de plat parmi les choix d'un repas,
observée sur les portions servies du site, et pourquoi : quels autres choix étaient offerts, quelle saison, quels contingents,
quelle fenêtre et combien de services. Sans assez d'observations, la popularité le dit au lieu d'inventer un chiffre. Le tenant
règle la stratégie, la fenêtre, la saison et le minimum.

**Préparation.** Le contexte du scénario 34 (poulet à la crème actif, de type « plat mijoté », au camp ; référentiels de la
production désignés) ; le chef de cuisine inscrit les portions servies des dîners des derniers jours.

```gherkin
# language: fr
Fonctionnalité: Popularité relative des plats et ses paramètres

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
    Et « chef de cuisine » a effectué « le dîner servi il y a 1 jour » du jeu « popularite »
    Et « chef de cuisine » a effectué « le dîner servi il y a 2 jours » du jeu « popularite »
    Et « chef de cuisine » a effectué « le dîner servi il y a 3 jours » du jeu « popularite »
```

## Popularité expliquée (EF-23, ADR 0104)

```gherkin
  Scénario: EF-23 — Assez de services observés : la part de chaque type offert est estimée et expliquée
    Étant donné « chef de cuisine » a effectué « le dîner servi il y a 4 jours » du jeu « popularite »
    Et « chef de cuisine » a effectué « le dîner servi il y a 5 jours » du jeu « popularite »
    Quand « conseillère en alimentation » effectue « la popularité du dîner » du jeu « popularite »
    Alors la réponse a le statut 200
    Et le champ « $.strategie » vaut « parts-observees »
    Et le champ « $.configurations[0].observations » vaut « 5 »
    Et le champ « $.popularite.estimee » vaut « true »
    Et le champ « $.popularite.repli » vaut « false »
    Et le champ « $.popularite.parts[0].typePlatId » vaut « ${casserole} »
    Et le champ « $.popularite.parts[0].pourcentage » vaut « 100.0 »
    Et le champ « $.popularite.facteurs[0].source » vaut « AUTRES_CHOIX »
    Et le champ « $.popularite.facteurs[6].source » vaut « OBSERVATIONS »

  Scénario: EF-23 — Moins de services que le minimum : la popularité est dite non estimée, sans chiffre inventé
    Quand « conseillère en alimentation » effectue « la popularité du dîner » du jeu « popularite »
    Alors la réponse a le statut 200
    Et le champ « $.popularite.estimee » vaut « false »
    Et le champ « $.popularite.repli » vaut « true »
    Et le champ « $.popularite.observations » vaut « 3 »
    Et le champ « $.popularite.parts » compte 0 élément

  Scénario: EF-23 — Pour un jour à venir, l'historique s'arrête hier
    Étant donné « chef de cuisine » a effectué « le dîner servi il y a 4 jours » du jeu « popularite »
    Et « chef de cuisine » a effectué « le dîner servi il y a 5 jours » du jeu « popularite »
    Quand « conseillère en alimentation » effectue « la popularité du dîner de demain » du jeu « popularite »
    Alors la réponse a le statut 200
    Et le champ « $.popularite.estimee » vaut « true »
    Et le champ « $.popularite.facteurs[5].valeurs[1] » vaut « ${aujourdhui-1} »

  Scénario: EF-23 — Plus de huit types de plat offerts ensemble sont refusés sur leur champ
    Quand « conseillère en alimentation » effectue « la popularité de neuf types offerts ensemble » du jeu « popularite »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « typesPlat » avec le code « prevision.popularite.types-trop-nombreux »

  Scénario: ENF-24 — Un site inconnu est introuvable
    Quand « conseillère en alimentation » effectue « la popularité d'un site inconnu » du jeu « popularite »
    Alors la réponse a le statut 404
```

## Paramètres du tenant (ENF-35, ADR 0040)

```gherkin
  Scénario: ENF-35 — Le minimum d'observations est une donnée du tenant
    Étant donné « conseillère en alimentation » a effectué « un minimum de 3 services sur la version lue » du jeu « popularite »
    Quand « conseillère en alimentation » effectue « la popularité du dîner » du jeu « popularite »
    Alors la réponse a le statut 200
    Et le champ « $.version » vaut « 1 »
    Et le champ « $.popularite.estimee » vaut « true »

  Scénario: ENF-35 — Les paramètres par défaut sont lus à la version 0
    Quand « chef de cuisine » effectue « les paramètres de la popularité » du jeu « popularite »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "0" »
    Et le champ « $.fenetreJours » vaut « 365 »
    Et le champ « $.minimumObservations » vaut « 5 »

  Scénario: ENF-35 — Les paramètres écrits sur une version dépassée sont refusés
    Étant donné « conseillère en alimentation » a effectué « un minimum de 3 services sur la version lue » du jeu « popularite »
    Quand « conseillère en alimentation » effectue « un minimum de 3 services sur la version lue » du jeu « popularite »
    Alors la réponse a le statut 409

  Scénario: ENF-35 — Les réglages invalides sont refusés ensemble, par champ
    Quand « conseillère en alimentation » effectue « une stratégie inconnue et une fenêtre trop courte » du jeu « popularite »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « strategie » avec le code « prevision.popularite.parametres.strategie-inconnue »
    Et l'erreur nomme le champ « fenetreJours » avec le code « prevision.popularite.parametres.fenetre-invalide »

  Scénario: ENF-11 — Le chef de cuisine lit la popularité mais ne la paramètre pas
    Quand « chef de cuisine » effectue « un minimum de 3 services sur la version lue » du jeu « popularite »
    Alors la réponse a le statut 403
```
