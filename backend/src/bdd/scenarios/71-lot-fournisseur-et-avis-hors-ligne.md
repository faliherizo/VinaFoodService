# 71 — Lot du fournisseur conservé à la réception ; avis de livraison sur la tablette hors ligne

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-39 (qualité et conformité à la réception), EF-41 (exactitude du bon de livraison contre la commande), EF-34 (lots et péremption), EF-38 (saisie du chef sur tablette, hors ligne), ENF-15 (synchronisation sans perte ni doublon) — [VF-55](../../../docs/stories/VF-55.md) | [`receptions.json`](../resources/donnees/receptions.json), [`synchronisation.json`](../resources/donnees/synchronisation.json) et les jeux du [scénario 69](69-reception-pre-remplie-par-l-avis.md) | `EtapesRequetes`, `EtapesCommunes`, `EtapesAvisLivraison` |

**Ce que le client attend.** Le numéro de lot que le fournisseur inscrit sur ses caisses est noté au quai avec la date de
péremption. Il reste au constat de la réception, puis suit la denrée dans le lot d'inventaire créé à l'attestation : lors d'un
rappel de produits, le chef retrouve par ce numéro ce qui reste en stock. Sur la tablette hors ligne, ce que l'avis de livraison
annonce (quantité, lot, péremption) est proposé comme en ligne, et le lot saisi est rejoué avec le constat.

**Préparation.** Le contexte du scénario 69 (commande d'une caisse de poitrine de poulet DN-44120 envoyée à Distribution Nord),
réception commencée (bon BL-88412). L'avis reçu est posé par le dépôt du module integration (`EtapesAvisLivraison`).

```gherkin
# language: fr
Fonctionnalité: Lot du fournisseur conservé et avis de livraison hors ligne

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

## Lot du fournisseur conservé, puis cherché dans l'inventaire (EF-39, EF-34)

```gherkin
  Scénario: EF-39 — Le lot du fournisseur inscrit au constat est conservé
    Quand « chef de cuisine » effectue « le poulet livré conforme, lot du fournisseur L-2611 » du jeu « receptions »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.articles[0].constat.numeroLot » vaut « L-2611 »
    Et le champ « $.articles[0].constat.peremptionLe » vaut « ${aujourdhui+20} »

  Scénario: EF-39 — Un lot du fournisseur hors de sa forme est refusé
    Quand « chef de cuisine » effectue « le poulet livré avec un lot du fournisseur mal formé » du jeu « receptions »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « numeroLot » avec le code « approvisionnement.reception.lot-invalide »

  Scénario: EF-34 — À l'attestation, le lot d'inventaire porte le numéro du fournisseur et se retrouve par ce numéro
    Étant donné « chef de cuisine » a effectué « le poulet livré conforme, lot du fournisseur L-2611 » du jeu « receptions »
    Et « chef de cuisine » a effectué « l'attestation de la réception » du jeu « receptions »
    Quand « chef de cuisine » effectue « la recherche du lot l-26 au camp » du jeu « receptions »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].numero » vaut « L-2611 »
    Et le champ « $.elements[0].peremption » vaut « ${aujourdhui+20} »
    Quand « chef de cuisine » effectue « la recherche du lot X-99 au camp » du jeu « receptions »
    Alors le champ « $.total » vaut « 0 »
```

## Avis de livraison sur la tablette hors ligne (EF-38, EF-41, ENF-15)

```gherkin
  Scénario: EF-38 — Les données du camp portent ce que l'avis annonce pour chaque article
    Étant donné le fournisseur rédige l'avis « ASN-71 » de la « commande »
    Et l'avis annonce « 0.5 » de l'article « DN-44120 », lot « L-2611 », périmant dans « 20 » jours
    Quand « chef de cuisine » effectue « les données du camp » du jeu « synchronisation »
    Alors la réponse a le statut 200
    Et le champ « $.receptions[0].articles[0].annonce.numeroAvis » vaut « ASN-71 »
    Et le champ « $.receptions[0].articles[0].annonce.type » vaut « QUANTITE »
    Et le champ « $.receptions[0].articles[0].annonce.quantite » vaut « 0.5 »
    Et le champ « $.receptions[0].articles[0].annonce.lot » vaut « L-2611 »
    Et le champ « $.receptions[0].articles[0].annonce.peremptionLe » vaut « ${aujourdhui+20} »

  Scénario: EF-38 — Sans avis, la tablette ne propose rien
    Quand « chef de cuisine » effectue « les données du camp » du jeu « synchronisation »
    Alors la réponse a le statut 200
    Et le champ « $.receptions[0].articles[0].annonce » vaut « null »

  Scénario: ENF-15 — Le lot saisi hors ligne est rejoué avec le constat
    Quand « chef de cuisine » effectue « le constat hors ligne du poulet, lot du fournisseur L-2611 » du jeu « synchronisation »
    Alors la réponse a le statut 200
    Et le champ « $.resultats[0].statut » vaut « APPLIQUEE »
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.articles[0].constat.numeroLot » vaut « L-2611 »
    Et le champ « $.articles[0].constat.quantiteLivree » vaut « 0.5 »
```
