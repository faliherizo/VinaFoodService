# 23 — Prévision des présences expliquée ; présences réelles ; facteurs ; paramètres

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-55 (prévoir les présences par site et par repas : contingents, historique des écarts, travaux, événements), ENF-35 (aucune référence statique), ENF-24 (isolement), ENF-11 (moindre privilège) — [VF-16](../../../docs/stories/VF-16.md), [ADR 0104](../../../docs/adr/0104-recommandations-explicables-par-strategies.md) | [`prevision-presences.json`](../resources/donnees/prevision-presences.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La conseillère en alimentation sait combien de personnes mangeront à chaque repas d'un site, et
pourquoi : la prévision part de l'effectif des contingents présents, se corrige de l'écart observé entre prévu et réel les jours
précédents, puis applique les travaux et événements déclarés. Le chef saisit le réel de chaque repas, et peut le corriger.
Chaque chiffre publie ses facteurs.

**Préparation.** Tenant neuf par scénario ; la pilote crée le camp et désigne les catalogues des types de repas (dîner) et de
travaux (arrêt planifié) ; la conseillère crée l'équipe A (120 personnes), présente au camp chaque jour.

```gherkin
# language: fr
Fonctionnalité: Prévision des présences expliquée, présences réelles et facteurs

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le camp » du jeu « prevision-presences »
    Et « pilote » a effectué « le catalogue des types de repas » du jeu « prevision-presences »
    Et « pilote » a effectué « le dîner » du jeu « prevision-presences »
    Et « pilote » a effectué « la désignation des types de repas » du jeu « prevision-presences »
    Et « pilote » a effectué « le catalogue des types de travaux » du jeu « prevision-presences »
    Et « pilote » a effectué « l'arrêt planifié » du jeu « prevision-presences »
    Et « pilote » a effectué « la désignation des types de travaux » du jeu « prevision-presences »
    Et « conseillère en alimentation » a effectué « l'équipe A » du jeu « prevision-presences »
    Et « conseillère en alimentation » a effectué « la cédule continue de l'équipe A au camp » du jeu « prevision-presences »
```

## Prévision expliquée (EF-55, ADR 0104)

```gherkin
  Scénario: EF-55 — Avec la stratégie des contingents, la prévision vaut l'effectif présent, expliqué par les cédules
    Étant donné « conseillère en alimentation » a effectué « la stratégie des contingents sur la version lue » du jeu « prevision-presences »
    Quand « conseillère en alimentation » effectue « la prévision de demain » du jeu « prevision-presences »
    Alors la réponse a le statut 200
    Et le champ « $.strategie » vaut « contingents »
    Et le champ « $.lignes[0].typeRepasId » vaut « ${diner} »
    Et le champ « $.lignes[0].prevu » vaut « 120 »
    Et le champ « $.lignes[0].prevision » vaut « 120 »
    Et le champ « $.lignes[0].facteurs[0].source » vaut « CEDULES »

  Scénario: EF-55 — La prévision se corrige de l'écart observé entre prévu et réel les jours précédents
    Étant donné « chef de cuisine » a effectué « le réel de 96 au dîner d'il y a 1 jour » du jeu « prevision-presences »
    Et « chef de cuisine » a effectué « le réel de 96 au dîner d'il y a 2 jours » du jeu « prevision-presences »
    Et « chef de cuisine » a effectué « le réel de 96 au dîner d'il y a 3 jours » du jeu « prevision-presences »
    Et « chef de cuisine » a effectué « le réel de 96 au dîner d'il y a 4 jours » du jeu « prevision-presences »
    Et « chef de cuisine » a effectué « le réel de 96 au dîner d'il y a 5 jours » du jeu « prevision-presences »
    Quand « conseillère en alimentation » effectue « la prévision de demain » du jeu « prevision-presences »
    Alors la réponse a le statut 200
    Et le champ « $.strategie » vaut « correction-ecarts »
    Et le champ « $.lignes[0].prevu » vaut « 120 »
    Et le champ « $.lignes[0].prevision » vaut « 96 »
    Et le champ « $.lignes[0].repli » vaut « false »
    Et le champ « $.lignes[0].facteurs[1].source » vaut « HISTORIQUE »

  Scénario: EF-55 — Faute d'historique suffisant, la prévision se replie sur les contingents et le dit
    Quand « conseillère en alimentation » effectue « la prévision de demain » du jeu « prevision-presences »
    Alors la réponse a le statut 200
    Et le champ « $.lignes[0].prevision » vaut « 120 »
    Et le champ « $.lignes[0].repli » vaut « true »
    Et le champ « $.lignes[0].strategie » vaut « contingents »

  Scénario: EF-55 — Un arrêt planifié déclaré réduit la prévision et publie son effet en personnes
    Étant donné « conseillère en alimentation » a effectué « la stratégie des contingents sur la version lue » du jeu « prevision-presences »
    Et « conseillère en alimentation » a effectué « l'arrêt planifié de demain à dans 3 jours » du jeu « prevision-presences »
    Quand « conseillère en alimentation » effectue « la prévision de demain » du jeu « prevision-presences »
    Alors la réponse a le statut 200
    Et le champ « $.lignes[0].prevision » vaut « 72 »
    Et le champ « $.lignes[0].facteurs[1].source » vaut « TRAVAUX »
    Et le champ « $.lignes[0].facteurs[1].effet » vaut « -48 »

  Scénario: EF-55 — Un facteur retiré ne s'applique plus
    Étant donné « conseillère en alimentation » a effectué « la stratégie des contingents sur la version lue » du jeu « prevision-presences »
    Et « conseillère en alimentation » a effectué « l'arrêt planifié de demain à dans 3 jours » du jeu « prevision-presences »
    Et « conseillère en alimentation » a effectué « le retrait de l'arrêt planifié » du jeu « prevision-presences »
    Quand « conseillère en alimentation » effectue « la prévision de demain » du jeu « prevision-presences »
    Alors le champ « $.lignes[0].prevision » vaut « 120 »
    Et le champ « $.lignes[0].facteurs » compte 1 élément

  Scénario: ENF-35 — Les types de repas et de travaux sont ceux que le tenant a désignés
    Quand « chef de cuisine » effectue « les types de prévision » du jeu « prevision-presences »
    Alors la réponse a le statut 200
    Et le champ « $.repas[0].code » vaut « DINER »
    Et le champ « $.travaux[0].code » vaut « ARRET_PLANIFIE »
    Et le champ « $.evenements » compte 0 éléments
```

## Présences réelles (EF-55)

```gherkin
  Scénario: EF-55 — Le chef corrige le réel d'un repas ; la prévision en rend le dernier et l'écart
    Étant donné « chef de cuisine » a effectué « le réel de 96 au dîner d'il y a 1 jour » du jeu « prevision-presences »
    Et « chef de cuisine » a effectué « le réel de 100 au dîner d'hier » du jeu « prevision-presences »
    Et « conseillère en alimentation » a effectué « la stratégie des contingents sur la version lue » du jeu « prevision-presences »
    Quand « conseillère en alimentation » effectue « la prévision d'hier » du jeu « prevision-presences »
    Alors la réponse a le statut 200
    Et le champ « $.lignes[0].reel » vaut « 100 »
    Et le champ « $.lignes[0].ecart » vaut « -20 »

  Scénario: Le réel ne se saisit pas pour un jour à venir
    Quand « chef de cuisine » effectue « le réel de demain » du jeu « prevision-presences »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « jour » avec le code « prevision.presence.jour-futur »
```

## Paramètres versionnés (ADR 0040)

```gherkin
  Scénario: Les paramètres par défaut se lisent à la version 0
    Quand « chef de cuisine » effectue « la lecture des paramètres » du jeu « prevision-presences »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "0" »
    Et le champ « $.strategie » vaut « correction-ecarts »

  Scénario: Le second remplacement sur la même version est refusé, et rien n'est écrit
    Étant donné « conseillère en alimentation » a effectué « la stratégie des contingents sur la version lue » du jeu « prevision-presences »
    Quand « conseillère en alimentation » effectue « la correction des écarts sur la version lue » du jeu « prevision-presences »
    Alors la réponse a le statut 409
    Et le champ « $.code » vaut « commun.conflit.modification-concurrente »
    Et « chef de cuisine » effectue « la lecture des paramètres » du jeu « prevision-presences »
    Et le champ « $.strategie » vaut « contingents »
```

## Isolement et moindre privilège (ENF-24, ENF-11)

```gherkin
  Scénario: ENF-24 — Le facteur d'un tenant est introuvable depuis un autre
    Étant donné « conseillère en alimentation » a effectué « l'arrêt planifié de demain à dans 3 jours » du jeu « prevision-presences »
    Quand « conseillère en alimentation » d'un autre tenant effectue « le retrait de l'arrêt planifié » du jeu « prevision-presences »
    Alors la réponse a le statut 404

  Scénario: ENF-11 — Le chef saisit le réel mais ne change pas la stratégie
    Quand « chef de cuisine » effectue « la stratégie des contingents sur la version lue » du jeu « prevision-presences »
    Alors la réponse a le statut 403

  Scénario: ENF-11 — La gestionnaire de contrats ne saisit pas le réel
    Quand « gestionnaire de contrats » effectue « le réel de 100 au dîner d'hier » du jeu « prevision-presences »
    Alors la réponse a le statut 403
```
