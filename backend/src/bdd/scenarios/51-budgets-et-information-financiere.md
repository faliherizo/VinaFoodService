# 51 — Budgets par site et par prestataire ; engagements, comptes à payer, débours ; vue du prestataire

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-51 (budgets, engagements, comptes à payer et débours), EF-52 (budget et prévisionnel hebdomadaire du prestataire), EF-53 (information par site et consolidée, fréquences) — [VF-22](../../../docs/stories/VF-22.md) | [`budgets.json`](../resources/donnees/budgets.json), [`portee-organisation.json`](../resources/donnees/portee-organisation.json), [`profils.json`](../resources/donnees/profils.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le conseiller du donneur d'ordre saisit le budget annuel de chaque site, mois par mois, servi par le
prestataire qui le dessert ; une autre personne l'approuve. Une révision n'efface rien : la dernière révision approuvée continue de
mesurer la consommation jusqu'à l'approbation de la suivante. La consommation se lit par site et consolidée, à la fréquence choisie,
avec un statut fixé par les seuils d'alerte du tenant. Le gérant du prestataire voit le budget de ses seuls sites et y corrige,
semaine par semaine, le prévisionnel calculé de ses menus et de ses présences. Les engagements, comptes à payer et débours naissent
des commandes, réceptions, factures et paiements ; leur parcours complet est éprouvé par l'essai d'intégration de la story
(`BudgetsControllerTest`), le scénario vérifie ici le journal et les refus.

**Préparation.** Le camp et la cafétéria ; Cuisine du lac dessert le camp depuis hier, la cafétéria n'a pas de prestataire. Le
budget porte sur l'exercice 2099, pour que le prestataire affecté depuis hier le desserve au 1er janvier de l'exercice ; la semaine
du prévisionnel est la semaine ISO du jour (`${semaine}`). Le gérant du prestataire, inscrit par sa première requête, est rattaché à Cuisine du lac.

```gherkin
# language: fr
Fonctionnalité: Budgets et information financière

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le camp et la cafétéria » du jeu « portee-organisation »
    Et « pilote » a effectué « le prestataire qui dessert le camp » du jeu « portee-organisation »
```

## Budgets, révisions et approbation (EF-51, EF-52)

```gherkin
  Scénario: EF-51 — Le conseiller saisit le budget d'un site, une autre personne l'approuve
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du camp » du jeu « budgets »
    Et « approbatrice des budgets » a effectué « l'approbation du budget » du jeu « budgets »
    Quand « approbatrice des budgets » effectue « la lecture du budget » du jeu « budgets »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "1" »
    Et le champ « $.budget.etat » vaut « APPROUVE »
    Et le champ « $.budget.prestataireNom » vaut « Cuisine du lac »
    Et le champ « $.montantsApprouves » compte 12 éléments

  Scénario: EF-51 — L'auteur du budget ne l'approuve pas lui-même
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du camp » du jeu « budgets »
    Quand « conseiller budgétaire » effectue « l'approbation du budget » du jeu « budgets »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « finance.budget.approbation-par-l-auteur »

  Scénario: EF-51 — Une révision attend son approbation, la révision approuvée reste en vigueur
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du camp » du jeu « budgets »
    Et « approbatrice des budgets » a effectué « l'approbation du budget » du jeu « budgets »
    Et « conseiller budgétaire » a effectué « la révision du budget à 1 100 $ par mois » du jeu « budgets »
    Quand « approbatrice des budgets » effectue « les budgets 2099 en brouillon » du jeu « budgets »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].revision » vaut « 2 »
    Et le champ « $.elements[0].revisionApprouvee » vaut « 1 »

  Scénario: EF-51 — La révision approuvée devient celle qui mesure
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du camp » du jeu « budgets »
    Et « approbatrice des budgets » a effectué « l'approbation du budget » du jeu « budgets »
    Et « conseiller budgétaire » a effectué « la révision du budget à 1 100 $ par mois » du jeu « budgets »
    Quand « approbatrice des budgets » effectue « l'approbation de la révision » du jeu « budgets »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "3" »

  Scénario: ENF-05 — Une révision exige la version lue
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du camp » du jeu « budgets »
    Quand « conseiller budgétaire » effectue « la révision du budget sans version lue » du jeu « budgets »
    Alors la réponse a le statut 428

  Scénario: EF-51 — Un site n'a qu'un budget par exercice
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du camp » du jeu « budgets »
    Quand « conseiller budgétaire » effectue « le budget 2099 du camp » du jeu « budgets »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « finance.budget.deja-saisi »

  Scénario: EF-52 — Le budget nomme le prestataire qui dessert le site
    Quand « conseiller budgétaire » effectue « le budget 2099 de la cafétéria » du jeu « budgets »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « prestataireId » avec le code « finance.budget.prestataire-non-affecte »

  Scénario: EF-51 — Chaque champ invalide d'un budget est nommé
    Quand « conseiller budgétaire » effectue « un budget sans exercice valide ni douze montants » du jeu « budgets »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « exercice » avec le code « finance.budget.exercice-invalide »
    Et l'erreur nomme le champ « montants » avec le code « finance.budget.montants-invalides »
```

## Consommation, fréquences et seuils (EF-51, EF-53)

```gherkin
  Scénario: EF-53 — La consommation d'un site se lit par trimestre
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du camp » du jeu « budgets »
    Et « approbatrice des budgets » a effectué « l'approbation du budget » du jeu « budgets »
    Quand « approbatrice des budgets » effectue « la consommation 2099 du camp par trimestre » du jeu « budgets »
    Alors la réponse a le statut 200
    Et le champ « $.frequence » vaut « TRIMESTRIELLE »
    Et le champ « $.periodes » compte 4 éléments
    Et le champ « $.sites » compte 1 élément
    Et le champ « $.sites[0].etatBudget » vaut « APPROUVE »
    Et le champ « $.sites[0].prestataireNom » vaut « Cuisine du lac »
    Et le champ « $.sites[0].statut » vaut « CONFORME »

  Scénario: EF-53 — Une fréquence inconnue du domaine est refusée
    Quand « approbatrice des budgets » effectue « la consommation par quart » du jeu « budgets »
    Alors la réponse a le statut 400

  Scénario: EF-51 — Les seuils d'alerte du tenant se remplacent sur la version lue
    Étant donné « conseiller budgétaire » a effectué « les seuils d'alerte à 3 % et 8 % » du jeu « budgets »
    Quand « approbatrice des budgets » effectue « les références des budgets » du jeu « budgets »
    Alors la réponse a le statut 200
    Et le champ « $.parametres.version » vaut « 1 »
    Et le champ « $.porteeLimitee » vaut « false »

  Scénario: EF-51 — Le seuil critique n'est jamais sous l'avertissement
    Quand « conseiller budgétaire » effectue « un seuil critique sous l'avertissement » du jeu « budgets »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « seuilCritique » avec le code « finance.budget.seuil-invalide »
```

## Journal, comptes à payer et débours (EF-51)

```gherkin
  Scénario: EF-51 — Le journal d'un exercice sans fait est vide
    Quand « approbatrice des budgets » effectue « le journal 2099 » du jeu « budgets »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément

  Scénario: EF-51 — Les comptes à payer d'un exercice sans facture sont vides
    Quand « approbatrice des budgets » effectue « les comptes à payer 2099 » du jeu « budgets »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément

  Scénario: EF-51 — Un débours se saisit sur une facture connue
    Quand « conseiller budgétaire » effectue « le débours d'une facture inconnue » du jeu « budgets »
    Alors la réponse a le statut 404
    Et la réponse est refusée avec le code « finance.facture.introuvable »
```

## Vue du prestataire (EF-52) et refus

```gherkin
  Scénario: EF-52 — Le gérant du prestataire voit ses seuls sites
    Étant donné « gérant prestataire » a effectué « les références des budgets » du jeu « budgets »
    Et l'identifiant de « gérant prestataire » est retenu sous « gerant »
    Et « pilote » a effectué « le rattachement du gérant au prestataire » du jeu « budgets »
    Quand « gérant prestataire » effectue « les références des budgets » du jeu « budgets »
    Alors la réponse a le statut 200
    Et le champ « $.porteeLimitee » vaut « true »
    Et le champ « $.sites » compte 1 élément

  Scénario: EF-52 — Le gérant corrige le prévisionnel hebdomadaire de son site
    Étant donné « gérant prestataire » a effectué « les références des budgets » du jeu « budgets »
    Et l'identifiant de « gérant prestataire » est retenu sous « gerant »
    Et « pilote » a effectué « le rattachement du gérant au prestataire » du jeu « budgets »
    Et « gérant prestataire » a effectué « le prévisionnel de la semaine au camp à 6 400 $ » du jeu « budgets »
    Quand « gérant prestataire » effectue « le prévisionnel hebdomadaire du camp » du jeu « budgets »
    Alors la réponse a le statut 200
    Et le champ « $.estModifiable » vaut « true »
    Et le champ « $.semaines » compte 6 éléments
    Et le champ « $.semaines[5].semaine » vaut « ${semaine} »
    Et le champ « $.semaines[5].source » vaut « SAISI »

  Scénario: ENF-11 — Le gérant ne saisit pas le prévisionnel d'un site qu'il ne dessert pas
    Étant donné « gérant prestataire » a effectué « les références des budgets » du jeu « budgets »
    Et l'identifiant de « gérant prestataire » est retenu sous « gerant »
    Et « pilote » a effectué « le rattachement du gérant au prestataire » du jeu « budgets »
    Quand « gérant prestataire » effectue « le prévisionnel de la semaine à la cafétéria » du jeu « budgets »
    Alors la réponse a le statut 404

  Scénario: EF-52 — Un prévisionnel négatif est refusé
    Étant donné « gérant prestataire » a effectué « les références des budgets » du jeu « budgets »
    Et l'identifiant de « gérant prestataire » est retenu sous « gerant »
    Et « pilote » a effectué « le rattachement du gérant au prestataire » du jeu « budgets »
    Quand « gérant prestataire » effectue « le prévisionnel négatif au camp » du jeu « budgets »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « montant » avec le code « finance.previsionnel.montant-invalide »

  Scénario: ENF-11 — Les budgets sont fermés sans la permission de lecture
    Quand « chef de cuisine » effectue « les références des budgets » du jeu « budgets »
    Alors la réponse a le statut 403

  Scénario: ENF-24 — Le budget d'un autre tenant est introuvable
    Étant donné « conseiller budgétaire » a effectué « le budget 2099 du camp » du jeu « budgets »
    Quand « approbatrice des budgets » d'un autre tenant effectue « la lecture du budget » du jeu « budgets »
    Alors la réponse a le statut 404
```
