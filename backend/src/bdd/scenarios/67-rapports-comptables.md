# 67 — Rapports comptables : achats, valeur d'inventaire et coût par convive

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-13 (rapports par période et consolidation), EF-14 (comparaison entre périodes), EF-16 (export), ENF-11 (droits par source) — [VF-51](../../../docs/stories/VF-51.md), [ADR 0179](../../../docs/adr/0179-rapports-comptables-par-registre-et-presences-prevues.md) | [`pilotage.json`](../resources/donnees/pilotage.json), [`inventaire.json`](../resources/donnees/inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesInventaire`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Au-delà des portions servies et des pertes, le gestionnaire produit, avec les mêmes périodes,
consolidations, comparaisons et exports, le montant des achats reçus (par site, fournisseur ou famille d'aliments), la valeur
théorique de l'inventaire à la fin de chaque période et le coût des denrées consommées par convive. Faute de présences réelles, un
jour compte les présences prévues par les cédules des contingents, et le rapport dit combien de jours sont ainsi estimés. Chaque
rapport exige, en plus de la lecture des rapports et des coûts, la lecture de sa source (inventaire ou approvisionnement).

**Préparation.** Tenant neuf par scénario ; le camp ; la poitrine de poulet ; une réception de 36 kg à 5,00 $ le kg (valeur
180,00 $) inscrite à l'inventaire il y a une heure ; un dîner désigné pour la prévision ; une équipe de dix personnes présente au
camp chaque jour depuis quarante jours ; huit présences réelles au dîner d'hier.

```gherkin
# language: fr
Fonctionnalité: Rapports comptables

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « conseillère en alimentation » a effectué « la conversion de la caisse » du jeu « catalogue »
    Et la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Et « pilote » a effectué « les repas de la prévision désignés » du jeu « pilotage »
    Et « conseillère en alimentation » a effectué « l'équipe de dix au camp » du jeu « pilotage »
    Et « chef de cuisine » a effectué « le réel de 8 au dîner d'hier au camp » du jeu « pilotage »
```

## Références et axes applicables (EF-13)

```gherkin
  Scénario: EF-13 — Les références nomment les axes admis par chaque rapport
    Quand « chef de cuisine » effectue « les références des rapports » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.rapports » compte 5 éléments
    Et le champ « $.axesParRapport.ACHATS » compte 6 éléments
    Et le champ « $.axesParRapport.VALEUR_INVENTAIRE » compte 3 éléments

  Scénario: EF-13 — Un axe que le rapport n'admet pas est refusé et nommé
    Quand « chef de cuisine » effectue « les achats du mois par menu » du jeu « pilotage »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « axe » avec le code « pilotage.rapport.axe-inapplicable »
```

## Valeur d'inventaire (EF-13, EF-14, EF-16)

```gherkin
  Scénario: EF-13 — La valeur théorique de l'inventaire est donnée par site, au coût moyen pondéré
    Quand « chef de cuisine » effectue « la valeur d'inventaire du mois par site » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.rapport » vaut « VALEUR_INVENTAIRE »
    Et le champ « $.lignes.elements » compte 1 élément
    Et le champ « $.lignes.elements[0].libelle » vaut « Camp Nord »
    Et le champ « $.lignes.elements[0].montantA » vaut « 180.00 »

  Scénario: EF-14 — Comparée au mois précédent, la valeur montre sa variation
    Quand « chef de cuisine » effectue « la valeur d'inventaire du mois précédent comparée à ce mois » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.total.montantA » vaut « 0 »
    Et le champ « $.total.montantB » vaut « 180.00 »
    Et le champ « $.total.ecart » vaut « 180.00 »

  Scénario: EF-16 — La valeur d'inventaire s'exporte en CSV
    Quand « chef de cuisine » effectue « l'export CSV de la valeur d'inventaire » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et l'en-tête « Content-Type » vaut « text/csv;charset=UTF-8 »

  Scénario: ENF-11 — Sans la lecture de l'inventaire, le rapport ne retient aucun site
    Quand « gestionnaire de contrats » effectue « la valeur d'inventaire du mois par site » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements » compte 0 élément
```

## Coût par convive (EF-13, EF-14, ADR 0104)

```gherkin
  Scénario: EF-14 — Le jour sans présence réelle compte les présences prévues, et le rapport le dit
    Quand « chef de cuisine » effectue « le coût par convive d'hier comparé à avant-hier » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.rapport » vaut « COUT_CONVIVE »
    Et le champ « $.lignes.elements[0].quantiteA » vaut « 8 »
    Et le champ « $.lignes.elements[0].quantiteB » vaut « 10 »
    Et le champ « $.lignes.elements[0].partielA » vaut « false »
    Et le champ « $.lignes.elements[0].partielB » vaut « true »
    Et le champ « $.explication.joursPresencesPrevues » vaut « 1 »
```

## Achats (EF-13)

```gherkin
  Scénario: EF-13 — Les achats se consolident par fournisseur et par famille d'aliments
    Quand « chef de cuisine » effectue « les achats du mois par fournisseur » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.rapport » vaut « ACHATS »
    Et le champ « $.axe » vaut « FOURNISSEUR »
    Quand « chef de cuisine » effectue « les achats du mois par famille d'aliments » du jeu « pilotage »
    Alors la réponse a le statut 200
    Et le champ « $.axe » vaut « FAMILLE »
```

Les montants des achats reçus sont vérifiés sur PostgreSQL par `AchatsPilotageAdaptateurTest` (réception attestée, constat le plus
récent, prix de substitution) : la réception d'une commande demande ici tout le parcours du scénario 37, sans rien ajouter au
contrat du rapport.
