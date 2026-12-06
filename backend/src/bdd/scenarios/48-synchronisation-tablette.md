# 48 — Tablette hors ligne : données du site, rejeu idempotent des saisies, conflits

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-38 (saisie du chef sur tablette, hors ligne), EF-58 (iOS et Android, par le navigateur), ENF-15 (fonctionnement hors ligne, synchronisation sans perte ni doublon) — [VF-15](../../../docs/stories/VF-15.md) | [`synchronisation.json`](../resources/donnees/synchronisation.json), [`receptions.json`](../resources/donnees/receptions.json), [`commandes.json`](../resources/donnees/commandes.json), [`inventaire.json`](../resources/donnees/inventaire.json), [`menus.json`](../resources/donnees/menus.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`recettes.json`](../resources/donnees/recettes.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesInventaire`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Avant de quitter le réseau, le chef télécharge les données de son site : les réceptions en cours,
les motifs de retour et la prise d'inventaire en cours, valides pendant la durée fixée par son organisation. Hors ligne, il
constate les articles reçus et compte son inventaire sur la tablette. Au retour du réseau, ses saisies sont rejouées dans l'ordre.
Une saisie déjà reçue n'est jamais appliquée deux fois. Une donnée modifiée entre-temps par une autre personne est signalée comme
un conflit, jamais écrasée. Une saisie trop ancienne est refusée avec son motif.

**Préparation.** Le contexte du scénario 37 : le camp, la commande d'une caisse de poulet chez Distribution Nord, validée et
envoyée, puis les motifs de retour désignés. Le chef commence la réception (bon BL-88412). Les catalogues de l'inventaire sont
désignés, et 36 kg de poulet sont entrés au camp. Aucune durée hors ligne n'est fixée : 72 h par défaut.

```gherkin
# language: fr
Fonctionnalité: Tablette hors ligne et synchronisation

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
    Et « pilote » a effectué « les types de repas désignés » du jeu « menus »
    Et « pilote » a effectué « la désignation des types de repas pour la prévision » du jeu « commandes »
    Et « conseillère en alimentation » a effectué « l'équipe de 120 au camp » du jeu « commandes »
    Et « conseillère en alimentation » a effectué « la stratégie des contingents » du jeu « commandes »
    Et « conseillère en alimentation » a effectué « le cycle approuvé qui sert le poulet à la crème demain au dîner » du jeu « commandes »
    Et « gestionnaire de contrats » a effectué « l'approbation du cycle » du jeu « commandes »
    Et « chef de cuisine » a effectué « la commande de demain chez Distribution Nord » du jeu « commandes »
    Et « chef de cuisine » a effectué « la soumission de la commande » du jeu « commandes »
    Et « conseiller aux achats » a effectué « la validation de la commande » du jeu « commandes »
    Et « pilote » a effectué « les motifs de retour désignés » du jeu « receptions »
    Et « pilote » a effectué « les catalogues de l'inventaire désignés » du jeu « inventaire »
    Et « chef de cuisine » a effectué « le commencement de la réception » du jeu « receptions »
```

## Données du site téléchargées (EF-38)

```gherkin
  Scénario: EF-38 — Le chef voit le camp parmi les sites qu'il peut synchroniser
    Quand « chef de cuisine » effectue « les sites synchronisables » du jeu « synchronisation »
    Alors la réponse a le statut 200
    Et le champ « $[0].id » vaut « ${camp} »

  Scénario: EF-38 — Les données du camp portent la réception en cours et leur validité
    Quand « chef de cuisine » effectue « les données du camp » du jeu « synchronisation »
    Alors la réponse a le statut 200
    Et le champ « $.validite.dureeHeures » vaut « 72 »
    Et le champ « $.receptions » compte 1 élément
    Et le champ « $.receptions[0].numeroBonLivraison » vaut « BL-88412 »
    Et le champ « $.receptions[0].version » vaut « 0 »
    Et le champ « $.motifsRetour » compte 1 élément

  Scénario: EF-38 — Sans la permission de synchroniser, rien n'est téléchargé
    Quand « conseiller aux achats » effectue « les données du camp » du jeu « synchronisation »
    Alors la réponse a le statut 403

  Scénario: EF-38 — Le site d'un autre tenant est introuvable
    Quand « chef de cuisine » d'un autre tenant effectue « les données du camp » du jeu « synchronisation »
    Alors la réponse a le statut 404
```

## Rejeu idempotent (ENF-15)

```gherkin
  Scénario: ENF-15 — Le constat saisi hors ligne est appliqué au retour du réseau
    Quand « chef de cuisine » effectue « le constat hors ligne du poulet livré conforme » du jeu « synchronisation »
    Alors la réponse a le statut 200
    Et le champ « $.resultats[0].statut » vaut « APPLIQUEE »
    Et le champ « $.resultats[0].version » vaut « 1 »

  Scénario: ENF-15 — Le même constat rejoué n'est pas appliqué deux fois
    Étant donné « chef de cuisine » a effectué « le constat hors ligne du poulet livré conforme » du jeu « synchronisation »
    Quand « chef de cuisine » effectue « le constat hors ligne du poulet livré conforme » du jeu « synchronisation »
    Alors la réponse a le statut 200
    Et le champ « $.resultats[0].statut » vaut « DOUBLON »
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.version » vaut « 1 »

  Scénario: EF-38 — Le compte d'inventaire saisi hors ligne est appliqué
    Étant donné la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Et « chef de cuisine » a effectué « une prise hebdomadaire au camp » du jeu « inventaire »
    Quand « chef de cuisine » effectue « le compte hors ligne de 18 kg de poulet » du jeu « synchronisation »
    Alors la réponse a le statut 200
    Et le champ « $.resultats[0].statut » vaut « APPLIQUEE »

  Scénario: ENF-15 — Un lot vide est refusé en nommant le champ
    Quand « chef de cuisine » effectue « un lot vide » du jeu « synchronisation »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « operations » avec le code « synchronisation.lot.vide »
```

## Conflits et refus, jamais d'écrasement (ENF-15)

```gherkin
  Scénario: ENF-15 — Un constat fait sur une version dépassée est un conflit
    Étant donné « chef de cuisine » a effectué « le poulet livré conforme » du jeu « receptions »
    Quand « chef de cuisine » effectue « le constat hors ligne sur la version lue avant un autre constat » du jeu « synchronisation »
    Alors la réponse a le statut 200
    Et le champ « $.resultats[0].statut » vaut « CONFLIT »
    Et le champ « $.resultats[0].code » vaut « commun.conflit.modification-concurrente »

  Scénario: ENF-15 — Un constat sur une réception déjà attestée est un conflit
    Étant donné « chef de cuisine » a effectué « le poulet livré conforme » du jeu « receptions »
    Et « chef de cuisine » a effectué « l'attestation de la réception » du jeu « receptions »
    Quand « chef de cuisine » effectue « le constat hors ligne après l'attestation » du jeu « synchronisation »
    Alors la réponse a le statut 200
    Et le champ « $.resultats[0].statut » vaut « CONFLIT »
    Et le champ « $.resultats[0].code » vaut « approvisionnement.reception.attestee »

  Scénario: ENF-15 — Une saisie plus ancienne que la fenêtre hors ligne est refusée
    Quand « chef de cuisine » effectue « le constat saisi il y a cinq jours » du jeu « synchronisation »
    Alors la réponse a le statut 200
    Et le champ « $.resultats[0].statut » vaut « REFUSEE »
    Et le champ « $.resultats[0].code » vaut « synchronisation.operation.expiree »
```
