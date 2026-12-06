# 41 — Quantités recommandées par mets, expliquées ; paramètres du tenant

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-25 (quantités recommandées par mets selon les présences prévues, la popularité et l'historique des portions servies), EF-64 (recommandation expliquée par ses facteurs), ENF-35 (aucune référence statique), ENF-11 (moindre privilège) — [VF-18](../../../docs/stories/VF-18.md), [ADR 0138](../../../docs/adr/0138-quantites-recommandees-par-mets.md), [ADR 0104](../../../docs/adr/0104-recommandations-explicables-par-strategies.md) | [`quantites.json`](../resources/donnees/quantites.json), [`popularite.json`](../resources/donnees/popularite.json), [`production.json`](../resources/donnees/production.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le chef cuisinier sait combien de portions produire de chaque mets d'un repas, et pourquoi :
combien de personnes sont prévues, quelle part du repas le mets représente, combien de portions chaque convive a réellement
consommées les jours précédents, et quels surplus du site restent utilisables. Les portions sont entières ; chaque effet est
publié et leur somme est la quantité. Le tenant choisit la stratégie, la fenêtre d'historique, le minimum de services et la
déduction des surplus.

**Préparation.** Le contexte du scénario 35 (poulet à la crème actif au camp, dîners servis les cinq derniers jours : 250
portions) ; les types de repas de la production sont aussi désignés pour la prévision ; l'équipe de forage (40 personnes) est
présente chaque jour et le chef a saisi 40 présences réelles à ces cinq dîners.

```gherkin
# language: fr
Fonctionnalité: Quantités recommandées par mets et leurs paramètres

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
    Et « pilote » a effectué « la désignation des types de repas pour la prévision » du jeu « quantites »
    Et « conseillère en alimentation » a effectué « l'équipe de 40 » du jeu « quantites »
    Et « conseillère en alimentation » a effectué « la cédule continue de l'équipe au camp » du jeu « quantites »
    Et « chef de cuisine » a effectué « le dîner servi il y a 1 jour » du jeu « popularite »
    Et « chef de cuisine » a effectué « le dîner servi il y a 2 jours » du jeu « popularite »
    Et « chef de cuisine » a effectué « le dîner servi il y a 3 jours » du jeu « popularite »
    Et « chef de cuisine » a effectué « le dîner servi il y a 4 jours » du jeu « popularite »
    Et « chef de cuisine » a effectué « le dîner servi il y a 5 jours » du jeu « popularite »
    Et « chef de cuisine » a effectué « le réel de 40 au dîner d'il y a 1 jour » du jeu « quantites »
    Et « chef de cuisine » a effectué « le réel de 40 au dîner d'il y a 2 jours » du jeu « quantites »
    Et « chef de cuisine » a effectué « le réel de 40 au dîner d'il y a 3 jours » du jeu « quantites »
    Et « chef de cuisine » a effectué « le réel de 40 au dîner d'il y a 4 jours » du jeu « quantites »
    Et « chef de cuisine » a effectué « le réel de 40 au dîner d'il y a 5 jours » du jeu « quantites »
```

## Quantités expliquées (EF-25, EF-64, ADR 0104)

```gherkin
  Scénario: EF-25 — La quantité d'un mets suit les présences prévues, sa part et les portions servies par convive
    Quand « chef de cuisine » effectue « les quantités du dîner de demain pour le poulet » du jeu « quantites »
    Alors la réponse a le statut 200
    Et le champ « $.strategie » vaut « consommation-observee »
    Et le champ « $.frequentation.prevision » vaut « 40 »
    Et le champ « $.mets[0].recetteId » vaut « ${recette} »
    Et le champ « $.mets[0].auMenu » vaut « false »
    Et le champ « $.mets[0].quantite.portions » vaut « 50 »
    Et le champ « $.mets[0].quantite.repli » vaut « false »

  Scénario: EF-64 — Chaque quantité publie ses facteurs, dont les effets s'additionnent en la quantité
    Quand « chef de cuisine » effectue « les quantités du dîner de demain pour le poulet » du jeu « quantites »
    Alors la réponse a le statut 200
    Et le champ « $.mets[0].quantite.facteurs[0].source » vaut « FREQUENTATION »
    Et le champ « $.mets[0].quantite.facteurs[0].effet » vaut « 40 »
    Et le champ « $.mets[0].quantite.facteurs[1].source » vaut « POPULARITE »
    Et le champ « $.mets[0].quantite.facteurs[1].effet » vaut « 0 »
    Et le champ « $.mets[0].quantite.facteurs[2].source » vaut « CONSOMMATION »
    Et le champ « $.mets[0].quantite.facteurs[2].observations » vaut « 5 »
    Et le champ « $.mets[0].quantite.facteurs[2].effet » vaut « 10 »
    Et le champ « $.mets[0].quantite.facteurs[3].source » vaut « SURPLUS »

  Scénario: EF-64 — Un surplus utilisable est signalé dans la quantité sans être déduit, tant que le tenant ne le demande pas
    Étant donné « pilote » a effectué « la chambre froide du camp » du jeu « production »
    Et « chef de cuisine » a effectué « le surplus de poulet à la chambre froide » du jeu « production »
    Quand « chef de cuisine » effectue « les quantités du dîner de demain pour le poulet » du jeu « quantites »
    Alors la réponse a le statut 200
    Et le champ « $.deduireSurplus » vaut « false »
    Et le champ « $.mets[0].quantite.portions » vaut « 50 »
    Et le champ « $.mets[0].quantite.facteurs[3].retenu » vaut « false »
    Et le champ « $.mets[0].quantite.facteurs[3].effet » vaut « 0 »

  Scénario: EF-25 — Les surplus utilisables sont déduits des quantités quand le tenant le demande
    Étant donné « pilote » a effectué « la chambre froide du camp » du jeu « production »
    Et « chef de cuisine » a effectué « le surplus de poulet à la chambre froide » du jeu « production »
    Et « conseillère en alimentation » a effectué « la déduction des surplus sur la version lue » du jeu « quantites »
    Quand « chef de cuisine » effectue « les quantités du dîner de demain pour le poulet » du jeu « quantites »
    Alors la réponse a le statut 200
    Et le champ « $.version » vaut « 1 »
    Et le champ « $.mets[0].quantite.portions » vaut « 38 »
    Et le champ « $.mets[0].quantite.facteurs[3].retenu » vaut « true »
    Et le champ « $.mets[0].quantite.facteurs[3].effet » vaut « -12 »

  Scénario: EF-25 — Avec la stratégie des parts prévues, la quantité compte une portion par convive
    Étant donné « conseillère en alimentation » a effectué « les parts prévues sur la version lue » du jeu « quantites »
    Quand « chef de cuisine » effectue « les quantités du dîner de demain pour le poulet » du jeu « quantites »
    Alors la réponse a le statut 200
    Et le champ « $.strategie » vaut « parts-prevues »
    Et le champ « $.mets[0].quantite.portions » vaut « 40 »
    Et le champ « $.mets[0].quantite.facteurs[2].retenu » vaut « false »

  Scénario: EF-25 — Plus de trente mets demandés ensemble pour les quantités sont refusés sur leur champ
    Quand « chef de cuisine » effectue « les quantités de trente et un mets » du jeu « quantites »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « recettes » avec le code « prevision.quantites.mets-trop-nombreux »

  Scénario: ENF-24 — Les quantités d'un site inconnu sont introuvables
    Quand « chef de cuisine » effectue « les quantités d'un site inconnu » du jeu « quantites »
    Alors la réponse a le statut 404
```

## Paramètres du tenant (ENF-35, ADR 0040)

```gherkin
  Scénario: ENF-35 — Les paramètres des quantités par défaut sont lus à la version 0
    Quand « chef de cuisine » effectue « les paramètres des quantités » du jeu « quantites »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "0" »
    Et le champ « $.strategie » vaut « consommation-observee »
    Et le champ « $.fenetreJours » vaut « 56 »
    Et le champ « $.deduireSurplus » vaut « false »

  Scénario: ENF-35 — Les paramètres des quantités écrits sur une version dépassée sont refusés
    Étant donné « conseillère en alimentation » a effectué « les parts prévues sur la version lue » du jeu « quantites »
    Quand « conseillère en alimentation » effectue « la déduction des surplus sur la version lue » du jeu « quantites »
    Alors la réponse a le statut 409

  Scénario: ENF-35 — Les réglages invalides des quantités sont refusés ensemble, par champ
    Quand « conseillère en alimentation » effectue « une stratégie inconnue, une fenêtre trop courte et une déduction absente » du jeu « quantites »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « strategie » avec le code « prevision.quantites.parametres.strategie-inconnue »
    Et l'erreur nomme le champ « fenetreJours » avec le code « prevision.quantites.parametres.fenetre-invalide »
    Et l'erreur nomme le champ « deduireSurplus » avec le code « prevision.quantites.parametres.deduction-absente »

  Scénario: ENF-11 — Le chef de cuisine lit les quantités mais n'en paramètre pas la stratégie
    Quand « chef de cuisine » effectue « les parts prévues sur la version lue » du jeu « quantites »
    Alors la réponse a le statut 403
```
