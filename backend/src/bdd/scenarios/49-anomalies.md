# 49 — Anomalies de saisie et journal d'audit des saisies : corrections répétées, traitement en ajout seul, seuils du tenant

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-62 (traçabilité des actions, modifications et validations), EF-63 (contrôles de cohérence, signalement des anomalies qui faussent analyses et recommandations) — [VF-31](../../../docs/stories/VF-31.md) ; export CSV des anomalies, conservation du journal des saisies (EF-63, EF-62, ENF-05) — [VF-83](../../../docs/stories/VF-83.md) | [`anomalies.json`](../resources/donnees/anomalies.json) | `EtapesRequetes`, `EtapesCommunes`, `EtapesJournalSaisies`, `EtapesAvisAlertes` (purge) |

**Ce que le client attend.** Une donnée de terrain saisie puis corrigée à répétition, hors de son historique, contradictoire ou
modifiée tard fausse la prévision, les quantités recommandées et les rapports. La conseillère en alimentation voit, pour les sites
de sa portée, chaque anomalie avec ses **facteurs** (nombre de corrections, valeurs successives, rôle des auteurs, jamais leur
nom), les analyses qu'elle peut fausser et l'écran où corriger (ADR 0104). Les anomalies sont **calculées à la lecture** par un
registre de détecteurs qui ne lisent que les ports publiés (ADR 0155) ; une décision (prise en charge, justifiée ou exclue des
calculs, ces deux dernières motivées) s'ajoute sans rien effacer. Chaque saisie de terrain est consignée au **journal des
saisies** dans la transaction qui l'enregistre (ADR 0156) : l'auteur n'est nommé qu'à qui peut l'identifier. Seuils, fenêtres et
activation de chaque détecteur sont des **données du tenant**, versionnées (ADR 0005).

**Préparation.** Tenant neuf par scénario, paramètres par défaut (version 0) ; le camp ; le dîner désigné pour la prévision et la
production ; la présence réelle d'hier saisie à 143 par le chef, puis corrigée à 310, 145 et 310 (trois corrections en quelques
secondes, seuil par défaut : trois corrections en 24 heures).

```gherkin
# language: fr
Fonctionnalité: Anomalies de saisie et journal d'audit des saisies

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le camp » du jeu « anomalies »
    Et « pilote » a effectué « le catalogue des types de repas » du jeu « anomalies »
    Et « pilote » a effectué « le dîner » du jeu « anomalies »
    Et « pilote » a effectué « la désignation des types de repas de la prévision » du jeu « anomalies »
    Et « pilote » a effectué « la désignation des types de repas de la production » du jeu « anomalies »
    Et « chef de cuisine » a effectué « la présence réelle de 143 au dîner d'hier » du jeu « anomalies »
    Et « chef de cuisine » a effectué « la correction à 310 du dîner d'hier » du jeu « anomalies »
    Et « chef de cuisine » a effectué « la correction à 145 du dîner d'hier » du jeu « anomalies »
    Et « chef de cuisine » a effectué « la nouvelle correction à 310 du dîner d'hier » du jeu « anomalies »
```

## Anomalies détectées et expliquées (EF-63)

```gherkin
  Scénario: EF-63 — Une présence corrigée trois fois est signalée, avec ses facteurs, ce qu'elle fausse et l'écran où corriger
    Quand « conseillère en alimentation » effectue « les anomalies du camp » du jeu « anomalies »
    Alors la réponse a le statut 200
    Et le champ « $.anomalies.total » vaut « 1 »
    Et le champ « $.aExaminer » vaut « 1 »
    Et le champ « $.anomalies.elements[0].type » vaut « CORRECTIONS_REPETEES »
    Et le champ « $.anomalies.elements[0].etat » vaut « A_EXAMINER »
    Et le champ « $.anomalies.elements[0].jour » vaut « ${aujourdhui-1} »
    Et le champ « $.anomalies.elements[0].facteurs[0].code » vaut « CORRECTIONS »
    Et le champ « $.anomalies.elements[0].facteurs[0].valeur » vaut « 3 »
    Et le champ « $.anomalies.elements[0].facteurs[5].code » vaut « VALEURS »
    Et le champ « $.anomalies.elements[0].facteurs[7].code » vaut « ROLES_AUTEURS »
    Et le champ « $.anomalies.elements[0].faussees » compte 3 éléments
    Et le champ « $.anomalies.elements[0].faussees[0] » vaut « BESOINS_COMMANDES »
    Et le champ « $.anomalies.elements[0].faussees[1] » vaut « PREVISION_PRESENCES »
    Et le champ « $.anomalies.elements[0].faussees[2] » vaut « QUANTITES_RECOMMANDEES »
    Et le champ « $.anomalies.elements[0].lien.ecran » vaut « PRESENCES »
    Et le champ « $.indisponibles » compte 0 élément

  Scénario: EF-63 — Un type d'anomalie inconnu est refusé
    Quand « conseillère en alimentation » effectue « les anomalies d'un type inconnu » du jeu « anomalies »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « type » avec le code « pilotage.anomalies.type-invalide »

  Scénario: EF-63 — Un site hors de la portée n'existe pas
    Quand « conseillère en alimentation » effectue « les anomalies d'un site inconnu » du jeu « anomalies »
    Alors la réponse a le statut 404

  Scénario: EF-63 — Le chef saisit les présences mais ne lit pas les anomalies
    Quand « chef de cuisine » effectue « les anomalies du camp » du jeu « anomalies »
    Alors la réponse a le statut 403
```

## Traitement en ajout seul (EF-63)

```gherkin
  Scénario: EF-63 — Justifier une anomalie exige un motif
    Étant donné « conseillère en alimentation » a effectué « les anomalies du camp » du jeu « anomalies »
    Quand « conseillère en alimentation » effectue « la justification de l'anomalie sans motif » du jeu « anomalies »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « pilotage.anomalie.motif-requis »

  Scénario: EF-63 — Une anomalie exclue des calculs avec un motif quitte la liste courante, sans rien effacer
    Étant donné « conseillère en alimentation » a effectué « les anomalies du camp » du jeu « anomalies »
    Et « conseillère en alimentation » a effectué « l'exclusion motivée de l'anomalie » du jeu « anomalies »
    Quand « conseillère en alimentation » effectue « les anomalies exclues du camp » du jeu « anomalies »
    Alors la réponse a le statut 200
    Et le champ « $.anomalies.total » vaut « 1 »
    Et le champ « $.anomalies.elements[0].etat » vaut « EXCLUE »
    Et le champ « $.aExaminer » vaut « 0 »
```

## Journal d'audit des saisies (EF-62)

```gherkin
  Scénario: EF-62 — Chaque saisie est tracée ; l'auteur est réduit à ses rôles pour qui ne peut l'identifier
    Quand « conseillère en alimentation » effectue « le journal des saisies des présences » du jeu « anomalies »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 4 »
    Et le champ « $.elements[0].valeur » vaut « 310 »
    Et le champ « $.elements[0].jour » vaut « ${aujourdhui-1} »
    Et le champ « $.elements[0].auteur.roles » compte 1 élément

  Scénario: EF-62 — L'administration qui peut identifier les auteurs les voit nommés
    Quand « pilote » effectue « le journal des saisies des présences » du jeu « anomalies »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 4 »
    Et le champ « $.elements[0].auteur.roles » compte 0 élément
```

## Seuils du tenant (EF-63)

```gherkin
  Scénario: EF-63 — L'administration lit les paramètres par défaut, à la version 0
    Quand « pilote » effectue « les paramètres des anomalies » du jeu « anomalies »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "0" »
    Et le champ « $.reglages » compte 10 éléments
    Et le champ « $.reglages[0].seuil.parDefaut » vaut « 3 »

  Scénario: EF-63 — Un détecteur désactivé par l'administration ne signale plus rien
    Étant donné « pilote » a effectué « la désactivation des corrections répétées » du jeu « anomalies »
    Quand « conseillère en alimentation » effectue « les anomalies du camp » du jeu « anomalies »
    Alors la réponse a le statut 200
    Et le champ « $.anomalies.total » vaut « 0 »

  Scénario: EF-63 — Un seuil hors de ses bornes est refusé, champ par champ
    Quand « pilote » effectue « un seuil de corrections hors bornes » du jeu « anomalies »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « reglages[0].seuil » avec le code « pilotage.anomalies.seuil-invalide »

  Scénario: EF-63 — Aucun remplacement aveugle des paramètres
    Quand « pilote » effectue « un remplacement des paramètres sans version » du jeu « anomalies »
    Alors la réponse a le statut 428

  Scénario: EF-63 — La conseillère lit les anomalies mais ne règle pas les seuils
    Quand « conseillère en alimentation » effectue « les paramètres des anomalies » du jeu « anomalies »
    Alors la réponse a le statut 403
```

## Export des anomalies (EF-63, VF-83)

La liste filtrée se remet en CSV : mêmes filtres et même portée qu'à l'écran, toutes les pages, une ligne par anomalie avec ses
facteurs (l'auteur réduit à ses rôles) et ce qu'elle peut fausser.

```gherkin
  Scénario: EF-63 — Les anomalies du camp s'exportent en CSV, facteurs compris
    Quand « conseillère en alimentation » effectue « l'export des anomalies du camp » du jeu « anomalies »
    Alors la réponse a le statut 200
    Et l'en-tête « Content-Type » vaut « text/csv;charset=UTF-8 »
    Et la réponse contient « Site;Camp du lac »
    Et la réponse contient « Corrections répétées;À examiner;Camp du lac;Présence réelle;Dîner;${aujourdhui-1} »
    Et la réponse contient « Valeurs successives : 143 → 310 → 145 → 310 »

  Scénario: EF-63 — Sans la lecture des anomalies, l'export est refusé
    Quand « commis de cuisine » effectue « l'export des anomalies du camp » du jeu « anomalies »
    Alors la réponse a le statut 403
```

## Conservation du journal des saisies (EF-62, ENF-05, VF-83)

Le journal des saisies nomme l'auteur de chaque saisie par son sujet : il ne grossit pas sans fin. Tant que le tenant n'a pas fixé
sa durée, une trace est conservée deux ans (de un à dix ans au choix du tenant), puis détruite par la purge planifiée de la
rétention. La purge, tâche planifiée coupée en essai, est appelée pour le tenant du scénario ; l'âge d'une trace n'est publié par
aucune route : l'étape « les saisies tracées du tenant ont été faites il y a … jours » recule leur instant.

```gherkin
  Scénario: ENF-05 — Sans durée fixée, une saisie tracée depuis plus de deux ans est détruite par la purge
    Étant donné les saisies tracées du tenant ont été faites il y a « 731 » jours
    Quand le passage de la purge de conservation a lieu
    Et « pilote » effectue « le journal des saisies des présences » du jeu « anomalies »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 0 »

  Scénario: EF-62 — Une saisie tracée récente reste au journal après la purge
    Quand le passage de la purge de conservation a lieu
    Et « pilote » effectue « le journal des saisies des présences » du jeu « anomalies »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 4 »

  Scénario: ENF-05 — La durée fixée par le tenant prévaut sur les deux ans
    Étant donné « pilote » a effectué « la conservation du journal des saisies pendant trois ans » du jeu « anomalies »
    Et les saisies tracées du tenant ont été faites il y a « 731 » jours
    Quand le passage de la purge de conservation a lieu
    Et « pilote » effectue « le journal des saisies des présences » du jeu « anomalies »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 4 »

  Scénario: ENF-05 — Une durée de moins d'un an est refusée sur son champ
    Quand « pilote » effectue « la conservation du journal des saisies pendant six mois » du jeu « anomalies »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « durees.JOURNAL_SAISIES » avec le code « retention.duree-hors-bornes »
```
