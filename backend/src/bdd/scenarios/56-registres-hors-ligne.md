# 56 — Tablette hors ligne : lots et lieux dans les données du site, durée hors ligne du tenant

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-38 (saisie du chef sur tablette, hors ligne), EF-58 (durée hors ligne fixée par l'organisation), ENF-15 (synchronisation sans perte ni doublon) — [VF-40](../../../docs/stories/VF-40.md) | [`registres-hors-ligne.json`](../resources/donnees/registres-hors-ligne.json), [`lots-congelation.json`](../resources/donnees/lots-congelation.json), [`inventaire.json`](../resources/donnees/inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesInventaire`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Avant de quitter le réseau, le chef télécharge, avec les données de son site, les lieux de stockage,
les denrées qu'il peut inscrire en lot et le registre de congélation. Hors ligne, il inscrit sur la tablette le lot qu'il reçoit,
avec sa péremption et son numéro ; au retour du réseau, l'inscription est appliquée une seule fois, avec les mêmes règles qu'en
ligne. L'organisation fixe elle-même la durée pendant laquelle ces données restent utilisables hors ligne, sans écraser une
modification faite entre-temps par une autre personne. Les registres de production et la sortie du congélateur, avec leurs
conflits, sont éprouvés par les essais d'intégration de VF-40.

**Préparation.** Le contexte du scénario 38 : le camp, la poitrine de poulet, les catalogues de l'inventaire, les durées de
conservation « P14D » et « P3M » et le congélateur du camp. Aucune durée hors ligne n'est fixée : 72 h par défaut.

```gherkin
# language: fr
Fonctionnalité: Registres hors ligne et durée hors ligne

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « conseillère en alimentation » a effectué « la conversion de la caisse » du jeu « catalogue »
    Et « pilote » a effectué « les catalogues de l'inventaire désignés » du jeu « inventaire »
    Et « pilote » a effectué « les durées de conservation désignées » du jeu « lots-congelation »
    Et « pilote » a effectué « le congélateur du camp » du jeu « lots-congelation »
```

## Données du site téléchargées (EF-38)

```gherkin
  Scénario: EF-38 — Les données du camp portent les lieux, les denrées à inscrire en lot et le registre de congélation
    Étant donné la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Quand « chef de cuisine » effectue « les données du camp » du jeu « registres-hors-ligne »
    Alors la réponse a le statut 200
    Et le champ « $.lieux[0].nom » vaut « Congélateur 1 »
    Et le champ « $.denreesLot » compte 1 élément
    Et le champ « $.denreesLot[0].denreeId » vaut « ${poulet} »
    Et le champ « $.congelation.durees » compte 2 éléments
```

## Lot inscrit hors ligne (EF-38, ENF-15)

```gherkin
  Scénario: ENF-15 — Le lot inscrit hors ligne est appliqué au retour du réseau, une seule fois
    Étant donné la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Et « chef de cuisine » a effectué « l'inscription hors ligne d'un lot de 6 kg de poulet » du jeu « registres-hors-ligne »
    Quand « chef de cuisine » effectue « l'inscription hors ligne d'un lot de 6 kg de poulet » du jeu « registres-hors-ligne »
    Alors la réponse a le statut 200
    Et le champ « $.resultats[0].statut » vaut « DOUBLON »
    Quand « chef de cuisine » effectue « les lots du camp » du jeu « registres-hors-ligne »
    Alors le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].numero » vaut « B-77 »
    Et le champ « $.elements[0].peremption » vaut « ${aujourdhui+20} »

  Scénario: ENF-15 — Un lot hors ligne sans quantité est refusé par la règle de l'inventaire
    Étant donné la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Quand « chef de cuisine » effectue « l'inscription hors ligne d'un lot sans quantité » du jeu « registres-hors-ligne »
    Alors la réponse a le statut 200
    Et le champ « $.resultats[0].statut » vaut « REFUSEE »
    Et le champ « $.resultats[0].code » vaut « inventaire.quantite.invalide »

  Scénario: ENF-15 — Un lot hors ligne sans contenu est refusé en nommant le champ
    Quand « chef de cuisine » effectue « l'inscription hors ligne d'un lot sans contenu » du jeu « registres-hors-ligne »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « operations[0].lot » avec le code « synchronisation.operation.reference-requise »
```

## Durée hors ligne du tenant (EF-58)

```gherkin
  Scénario: EF-58 — L'organisation lit la durée hors ligne, 72 heures par défaut
    Quand « pilote » effectue « la durée hors ligne » du jeu « registres-hors-ligne »
    Alors la réponse a le statut 200
    Et le champ « $.dureeHorsLigneHeures » vaut « 72 »
    Et le champ « $.dureeMaximumHeures » vaut « 720 »

  Scénario: EF-58 — L'organisation fixe la durée hors ligne, appliquée au prochain téléchargement
    Étant donné « pilote » a effectué « la durée hors ligne à 48 heures » du jeu « registres-hors-ligne »
    Quand « chef de cuisine » effectue « les données du camp » du jeu « registres-hors-ligne »
    Alors la réponse a le statut 200
    Et le champ « $.validite.dureeHeures » vaut « 48 »

  Scénario: EF-58 — Une durée hors bornes est refusée en nommant le champ
    Quand « pilote » effectue « la durée hors ligne à 1000 heures » du jeu « registres-hors-ligne »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « dureeHorsLigneHeures » avec le code « synchronisation.parametres.duree-invalide »

  Scénario: EF-58 — Une durée envoyée sans la version lue est refusée
    Quand « pilote » effectue « la durée hors ligne sans version lue » du jeu « registres-hors-ligne »
    Alors la réponse a le statut 428

  Scénario: EF-58 — Une durée remplacée sur une version dépassée est un conflit
    Étant donné « pilote » a effectué « la durée hors ligne à 48 heures » du jeu « registres-hors-ligne »
    Quand « pilote » effectue « la durée hors ligne à 48 heures » du jeu « registres-hors-ligne »
    Alors la réponse a le statut 409

  Scénario: EF-58 — Le chef qui synchronise ne fixe pas la durée hors ligne
    Quand « chef de cuisine » effectue « la durée hors ligne » du jeu « registres-hors-ligne »
    Alors la réponse a le statut 403
```
