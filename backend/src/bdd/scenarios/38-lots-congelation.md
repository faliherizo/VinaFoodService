# 38 — Lots et péremption, registre de congélation

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-34 (péremption des articles en stock, par site), EF-44 (registre de congélation : date, durée, quantités, emplacement, date limite calculée, traçabilité) — [VF-12](../../../docs/stories/VF-12.md) | [`lots-congelation.json`](../resources/donnees/lots-congelation.json), [`inventaire.json`](../resources/donnees/inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesLots`, `EtapesInventaire`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le chef de cuisine sait quels articles de son site périment bientôt et les utilise en premier. Une
denrée reçue avec sa date de péremption forme un lot ; une sortie consomme d'abord le lot qui périme le premier (ADR 0132). Ce qui
part au congélateur est inscrit au registre avec la date, la durée de conservation choisie dans le référentiel du tenant,
la quantité et l'emplacement ; la date limite d'utilisation est **calculée**, jamais saisie (ADR 0133). Le lot ne porte aucune
valeur propre : l'inventaire reste valorisé au coût moyen pondéré (ADR 0124).

**Préparation.** Tenant neuf par scénario ; le camp ; la poitrine de poulet (unité principale kg, caisse de 18 kg) ; motif
« Bris » désigné ; durées de conservation « 14 jours » (`P14D`) et « 3 mois » (`P3M`) désignées ; un congélateur au camp. Les
lots reçus passent par le point d'entrée applicatif que la réception (VF-10) appellera avec la péremption et le numéro du lot.

```gherkin
# language: fr
Fonctionnalité: Lots et registre de congélation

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

## Lots et péremption (EF-34)

```gherkin
  Scénario: EF-34 — Une réception qui porte une péremption crée un lot du site, avec son échéance
    Étant donné la réception en lot « L-4471 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Quand « chef de cuisine » effectue « les lots du camp » du jeu « lots-congelation »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].numero » vaut « L-4471 »
    Et le champ « $.elements[0].peremption » vaut « ${aujourdhui+2} »
    Et le champ « $.elements[0].quantiteRestante » vaut « 10.0 »
    Et le champ « $.elements[0].echeance » vaut « PROCHE »

  Scénario: EF-34 — Une sortie consomme d'abord le lot qui périme le premier
    Étant donné la réception en lot « L-TARD » de « 10 kg de poulet » au « camp », périmant dans « 30 » jours
    Et la réception en lot « L-TOT » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et « chef de cuisine » a effectué « l'ajustement pour bris d'une demi-caisse » du jeu « inventaire »
    Quand « chef de cuisine » effectue « les lots du camp » du jeu « lots-congelation »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].numero » vaut « L-TOT »
    Et le champ « $.elements[0].quantiteRestante » vaut « 1.0 »
    Et le champ « $.elements[1].numero » vaut « L-TARD »
    Et le champ « $.elements[1].quantiteRestante » vaut « 10.0 »

  Scénario: EF-34 — Le délai d'échéance est un paramètre du tenant
    Étant donné la réception en lot « L-4471 » de « 10 kg de poulet » au « camp », périmant dans « 10 » jours
    Et « pilote » a effectué « le délai d'échéance à 15 jours » du jeu « lots-congelation »
    Quand « chef de cuisine » effectue « les lots à échéance du camp » du jeu « lots-congelation »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].echeance » vaut « PROCHE »

  Scénario: EF-34 — Un lot loin de sa péremption n'est pas à échéance au délai par défaut
    Étant donné la réception en lot « L-4471 » de « 10 kg de poulet » au « camp », périmant dans « 10 » jours
    Quand « chef de cuisine » effectue « les lots à échéance du camp » du jeu « lots-congelation »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 0 »

  Scénario: EF-34 — Un délai d'échéance hors bornes est refusé
    Quand « pilote » effectue « le délai d'échéance à 120 jours » du jeu « lots-congelation »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « delaiEcheanceJours » avec le code « inventaire.delai-echeance.invalide »

  Scénario: EF-34 — Le stock déjà présent hors lot s'inscrit en lot sans nouveau mouvement
    Étant donné la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Et « chef de cuisine » a effectué « l'inscription en lot de 6 kg de poulet » du jeu « lots-congelation »
    Quand « chef de cuisine » effectue « les lots du camp » du jeu « lots-congelation »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].numero » vaut « B-12 »
    Et le champ « $.elements[0].quantiteRestante » vaut « 6.0 »
    Et le champ « $.elements[0].lieu.nom » vaut « Congélateur 1 »

  Scénario: EF-34 — Une inscription en lot sans péremption est refusée
    Étant donné la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Quand « chef de cuisine » effectue « l'inscription en lot sans péremption » du jeu « lots-congelation »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « peremption » avec le code « inventaire.lot.peremption-requise »

  Scénario: EF-34 — On n'inscrit pas en lot plus que le stock hors lot
    Étant donné la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Quand « chef de cuisine » effectue « l'inscription en lot de 40 kg de poulet » du jeu « lots-congelation »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « quantite » avec le code « inventaire.lot.quantite-hors-lot-insuffisante »

  Scénario: EF-34 — Les lots d'un autre tenant restent invisibles
    Quand « chef de cuisine » d'un autre tenant effectue « les lots du camp » du jeu « lots-congelation »
    Alors la réponse a le statut 404
```

## Registre de congélation (EF-44)

```gherkin
  Scénario: EF-44 — Les durées offertes sont celles du référentiel du tenant
    Quand « chef de cuisine » effectue « les références de congélation du camp » du jeu « lots-congelation »
    Alors la réponse a le statut 200
    Et le champ « $.lieux[0].nom » vaut « Congélateur 1 »
    Et le champ « $.durees.length() » vaut « 2 »

  Scénario: EF-44 — Une denrée congelée est inscrite au registre avec sa date limite calculée
    Étant donné la réception en lot « L-4471 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et « chef de cuisine » a effectué « le premier lot du camp retenu » du jeu « lots-congelation »
    Et « chef de cuisine » a effectué « la congélation de 4 kg du lot » du jeu « lots-congelation »
    Quand « chef de cuisine » effectue « le registre de congélation du camp » du jeu « lots-congelation »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].produit.type » vaut « DENREE »
    Et le champ « $.elements[0].quantite » vaut « 4.0 »
    Et le champ « $.elements[0].congeleLe » vaut « ${aujourdhui} »
    Et le champ « $.elements[0].duree.code » vaut « P14D »
    Et le champ « $.elements[0].emplacement.nomLieu » vaut « Congélateur 1 »
    Et le champ « $.elements[0].emplacement.precision » vaut « Tablette 3 »
    Et le champ « $.elements[0].utiliserAuPlusTard » vaut « ${aujourdhui+14} »

  Scénario: EF-44 — La congélation sépare un lot congelé du lot frais
    Étant donné la réception en lot « L-4471 » de « 10 kg de poulet » au « camp », périmant dans « 2 » jours
    Et « chef de cuisine » a effectué « le premier lot du camp retenu » du jeu « lots-congelation »
    Et « chef de cuisine » a effectué « la congélation de 4 kg du lot » du jeu « lots-congelation »
    Quand « chef de cuisine » effectue « les lots du camp » du jeu « lots-congelation »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 2 »
    Et le champ « $.elements[0].quantiteRestante » vaut « 6.0 »
    Et le champ « $.elements[1].congeleLe » vaut « ${aujourdhui} »
    Et le champ « $.elements[1].quantiteRestante » vaut « 4.0 »

  Scénario: EF-44 — On ne congèle pas plus que ce qui est en stock
    Étant donné la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Quand « chef de cuisine » effectue « la congélation de 40 kg de poulet » du jeu « lots-congelation »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « quantite » avec le code « inventaire.congelation.quantite-depassee »

  Scénario: EF-44 — Une denrée congelée sort par les mouvements de l'inventaire, pas par un retrait du registre
    Étant donné la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Et « chef de cuisine » a effectué « la congélation de 4 kg de poulet » du jeu « lots-congelation »
    Quand « chef de cuisine » effectue « le retrait d'un kilo de la congélation » du jeu « lots-congelation »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « inventaire.congelation.retrait-par-inventaire »

  Scénario: EF-44 — Congeler exige la permission d'écrire à l'inventaire
    Étant donné la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
    Quand « pilote » effectue « la congélation de 4 kg de poulet » du jeu « lots-congelation »
    Alors la réponse a le statut 403

  Scénario: EF-44 — Le registre d'un autre tenant reste invisible
    Quand « chef de cuisine » d'un autre tenant effectue « le registre de congélation du camp » du jeu « lots-congelation »
    Alors la réponse a le statut 404
```

Le surplus de production congelé (choix explicite du chef, `SURPLUS ||--o| CONGELATION`) et le retrait de ses portions sont
prouvés par `CongelationsControllerTest` : aucune route publique ne pose un surplus sans passer par une production planifiée.
