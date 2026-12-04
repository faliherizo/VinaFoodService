# 18 — Contingents, cédules et cycles de menus

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-17 (contingents, cédules et cycle par site calé sur leurs horaires, EM-8), EF-19 (journées d'exception), ENF-24 (isolement) — [VF-07](../../../docs/stories/VF-07.md) | [`planification.json`](../resources/donnees/planification.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La conseillère en alimentation décrit les contingents de travailleurs, leur effectif et leur cédule
(jours présents, jours absents) sur chaque site. Elle bâtit pour chaque site un cycle de menus dont la durée couvre au moins le plus
long séjour des cédules, pour qu'aucun travailleur ne revoie le même menu pendant son séjour. Elle y place des journées d'exception
(bar à pâtes, barbecue) tirées du catalogue que le tenant a désigné, et voit, date par date, le jour du cycle et les contingents
présents.

**Préparation.** Tenant neuf par scénario ; la pilote crée le camp ; la conseillère crée l'équipe A et sa cédule 14-7 au camp.

```gherkin
# language: fr
Fonctionnalité: Contingents, cédules et cycles de menus

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le camp » du jeu « planification »
    Et « conseillère en alimentation » a effectué « l'équipe A » du jeu « planification »
    Et « conseillère en alimentation » a effectué « la cédule 14-7 de l'équipe A au camp » du jeu « planification »
```

## Contingents et cédules (EF-17)

```gherkin
  Scénario: EF-17 — Le contingent présente son effectif et sa cédule sur le site
    Quand « conseillère en alimentation » effectue « la liste des contingents » du jeu « planification »
    Alors la réponse a le statut 200
    Et le champ « $[0].effectif » vaut « 120 »
    Et le champ « $[0].cedules[0].siteId » vaut « ${camp} »
    Et le champ « $[0].cedules[0].joursPresents » vaut « 14 »
    Et le champ « $[0].cedules[0].joursAbsents » vaut « 7 »

  Scénario: EF-17 — Une cédule déjà définie pour cette première arrivée est refusée
    Quand « conseillère en alimentation » effectue « la cédule 14-7 de l'équipe A au camp » du jeu « planification »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « prevision.cedule.deja-definie »

  Scénario: EF-17 — Un effectif nul est refusé, en nommant le champ
    Quand « conseillère en alimentation » effectue « l'équipe sans effectif » du jeu « planification »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « effectif » avec le code « prevision.contingent.effectif-invalide »
```

## Cycle calé sur les cédules (EF-17)

```gherkin
  Scénario: EF-17 — La durée proposée couvre le plus long séjour et s'explique par les cédules
    Quand « conseillère en alimentation » effectue « la durée proposée pour le camp au 2 novembre » du jeu « planification »
    Alors la réponse a le statut 200
    Et le champ « $.sejourLePlusLong » vaut « 14 »
    Et le champ « $.dureeProposee » vaut « 14 »
    Et le champ « $.rotations[0].nom » vaut « Équipe A »

  Scénario: EF-17 — Un cycle plus court que le plus long séjour est refusé
    Quand « conseillère en alimentation » effectue « le cycle de 7 jours du camp » du jeu « planification »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « dureeJours » avec le code « menu.cycle.duree-inferieure-au-sejour »

  Scénario: EF-17 — Le cycle calé naît en brouillon
    Étant donné « conseillère en alimentation » a effectué « le cycle de 14 jours du camp » du jeu « planification »
    Quand « conseillère en alimentation » effectue « la lecture du cycle » du jeu « planification »
    Alors la réponse a le statut 200
    Et le champ « $.dureeJours » vaut « 14 »
    Et le champ « $.etat » vaut « BROUILLON »
```

## Journées d'exception et calendrier (EF-19)

```gherkin
  Scénario: EF-19 — La journée d'exception apparaît au calendrier avec les contingents présents
    Étant donné « pilote » a effectué « les journées thématiques désignées » du jeu « planification »
    Et « conseillère en alimentation » a effectué « le cycle de 14 jours du camp » du jeu « planification »
    Et « conseillère en alimentation » a effectué « le bar à pâtes au jour 5 » du jeu « planification »
    Quand « conseillère en alimentation » effectue « le calendrier du 6 novembre » du jeu « planification »
    Alors la réponse a le statut 200
    Et le champ « $.jours[0].jourCycle » vaut « 5 »
    Et le champ « $.jours[0].journeeThematiqueId » vaut « ${pates} »
    Et le champ « $.jours[0].effectifPrevu » vaut « 120 »

  Scénario: EF-19 — La journée d'exception retirée disparaît du cycle
    Étant donné « pilote » a effectué « les journées thématiques désignées » du jeu « planification »
    Et « conseillère en alimentation » a effectué « le cycle de 14 jours du camp » du jeu « planification »
    Et « conseillère en alimentation » a effectué « le bar à pâtes au jour 5 » du jeu « planification »
    Et « conseillère en alimentation » a effectué « le retrait du jour 5 » du jeu « planification »
    Quand « conseillère en alimentation » effectue « la lecture du cycle » du jeu « planification »
    Alors le champ « $.exceptions » compte 0 élément

  Scénario: EF-19 — Un jour hors de la durée du cycle est refusé, en nommant le champ
    Étant donné « pilote » a effectué « les journées thématiques désignées » du jeu « planification »
    Et « conseillère en alimentation » a effectué « le cycle de 14 jours du camp » du jeu « planification »
    Quand « conseillère en alimentation » effectue « le bar à pâtes au jour 15 » du jeu « planification »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « jour » avec le code « menu.exception.jour-hors-cycle »
```

## Refus et isolement (ENF-24)

```gherkin
  Scénario: ENF-24 — Les contingents d'un tenant sont invisibles depuis un autre
    Quand « conseillère en alimentation » d'un autre tenant effectue « la liste des contingents » du jeu « planification »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 0 élément

  Scénario: ENF-24 — Le cycle d'un tenant est introuvable depuis un autre
    Étant donné « conseillère en alimentation » a effectué « le cycle de 14 jours du camp » du jeu « planification »
    Quand « conseillère en alimentation » d'un autre tenant effectue « la lecture du cycle » du jeu « planification »
    Alors la réponse a le statut 404

  Scénario: Sans la permission des menus, la liste des cycles est refusée
    Quand « lectrice des référentiels » effectue « la liste des cycles » du jeu « planification »
    Alors la réponse a le statut 403
```
