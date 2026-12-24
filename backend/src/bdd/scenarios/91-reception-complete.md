# 91 — Réception complète : reliquat, lieu de stockage et substitution

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-41 (exactitude du bon de livraison contre la commande : livraison partielle, reliquat, substitution), EF-39 (qualité et conformité à la réception : lieu de stockage, lot) — [VF-91](../../../docs/stories/VF-91.md), [ADR 0203](../../../docs/adr/0203-reception-par-livraison-reliquat-substitut-et-photo-de-non-conformite.md) | [`reception-complete.json`](../resources/donnees/reception-complete.json), [`receptions.json`](../resources/donnees/receptions.json) et les jeux du [scénario 37](37-receptions.md) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le fournisseur ne livre pas toujours tout d'un coup. Le chef cuisinier atteste ce qu'il a reçu en
gardant le reste attendu ; une réception suivante, sur un nouveau bon, ne reçoit que ce reste ; ou bien il solde le reste, en disant
pourquoi. Au constat, il choisit où il range ce qu'il reçoit : le lot entre en inventaire à cet endroit. Quand le fournisseur livre
une autre denrée à la place, le chef la choisit parmi les offres du fournisseur : elle entre en inventaire sous sa propre identité.

**Préparation.** Le contexte du scénario 37 (commande d'une caisse de poitrine de poulet DN-44120 envoyée à Distribution Nord),
réception commencée sur le bon BL-88412. Les photos de non-conformité, au corps binaire, sont éprouvées par
`ReceptionCompleteControllerTest`.

```gherkin
# language: fr
Fonctionnalité: Réception complète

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

## Livraison partielle, reliquat attendu et réception suivante (EF-41)

```gherkin
  Scénario: EF-41 — Le chef atteste la moitié livrée et garde le reste attendu
    Étant donné « chef de cuisine » a effectué « le poulet livré à moitié » du jeu « reception-complete »
    Quand « chef de cuisine » effectue « l'attestation avec le reliquat attendu » du jeu « reception-complete »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.etat » vaut « ATTESTEE »
    Et le champ « $.reliquat » vaut « ATTENDU »
    Et le champ « $.articles[0].restante » vaut « 0.5 »
    Quand « chef de cuisine » effectue « les commandes à recevoir » du jeu « receptions »
    Alors le champ « $.elements[0].etatReception » vaut « RELIQUAT_ATTENDU »
    Quand « chef de cuisine » effectue « le journal du camp » du jeu « inventaire »
    Alors le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].quantite » vaut « 9.0 »

  Scénario: EF-41 — Tout livré, rien ne reste attendu
    Étant donné « chef de cuisine » a effectué « le poulet livré conforme » du jeu « receptions »
    Quand « chef de cuisine » effectue « l'attestation avec le reliquat attendu » du jeu « reception-complete »
    Alors la réponse est refusée avec le code « approvisionnement.reception.sans-reliquat »

  Scénario: EF-41 — Une réception suivante, sur un nouveau bon, ne reçoit que le reliquat
    Étant donné « chef de cuisine » a effectué « le poulet livré à moitié » du jeu « reception-complete »
    Et « chef de cuisine » a effectué « l'attestation avec le reliquat attendu » du jeu « reception-complete »
    Quand « chef de cuisine » effectue « la réception du reliquat » du jeu « reception-complete »
    Alors la réponse a le statut 201
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.rang » vaut « 2 »
    Et le champ « $.numeroBonLivraison » vaut « BL-88413 »
    Et le champ « $.livraisonsPrecedentes » compte 1 élément
    Et le champ « $.livraisonsPrecedentes[0].numeroBonLivraison » vaut « BL-88412 »
    Et le champ « $.articles[0].commandee » vaut « 0.5 »
    Quand « chef de cuisine » effectue « le reliquat du poulet livré conforme » du jeu « reception-complete »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « l'attestation de la réception du reliquat » du jeu « reception-complete »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « les commandes à recevoir » du jeu « receptions »
    Alors le champ « $.elements[0].etatReception » vaut « ATTESTEE »
    Quand « chef de cuisine » effectue « le journal du camp » du jeu « inventaire »
    Alors le champ « $.elements » compte 2 éléments
```

## Solde explicite du reliquat (EF-41)

```gherkin
  Scénario: EF-41 — Le chef solde le reliquat en disant pourquoi
    Étant donné « chef de cuisine » a effectué « le poulet livré à moitié » du jeu « reception-complete »
    Et « chef de cuisine » a effectué « l'attestation avec le reliquat attendu » du jeu « reception-complete »
    Quand « chef de cuisine » effectue « le solde du reliquat pour rupture chez le fournisseur » du jeu « reception-complete »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.reliquat » vaut « SOLDE »
    Et le champ « $.soldeReliquat.motif » vaut « Rupture chez le fournisseur »
    Quand « chef de cuisine » effectue « les commandes à recevoir » du jeu « receptions »
    Alors le champ « $.elements[0].etatReception » vaut « RELIQUAT_SOLDE »
    Quand « chef de cuisine » effectue « la réception du reliquat » du jeu « reception-complete »
    Alors la réponse est refusée avec le code « approvisionnement.reception.deja-commencee »

  Scénario: EF-41 — Un solde sans motif dit quel champ corriger
    Étant donné « chef de cuisine » a effectué « le poulet livré à moitié » du jeu « reception-complete »
    Et « chef de cuisine » a effectué « l'attestation avec le reliquat attendu » du jeu « reception-complete »
    Quand « chef de cuisine » effectue « le solde du reliquat sans motif » du jeu « reception-complete »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « approvisionnement.reception.motif-solde-invalide »

  Scénario: EF-41 — Sans reliquat attendu, il n'y a rien à solder
    Étant donné « chef de cuisine » a effectué « le poulet livré conforme » du jeu « receptions »
    Et « chef de cuisine » a effectué « l'attestation de la réception » du jeu « receptions »
    Quand « chef de cuisine » effectue « le solde d'un reliquat qui n'est pas attendu » du jeu « reception-complete »
    Alors la réponse est refusée avec le code « approvisionnement.reception.aucun-reliquat »
```

## Lieu de stockage choisi au constat (EF-39)

```gherkin
  Scénario: EF-39 — Le lot entre en inventaire au lieu choisi au constat
    Étant donné « pilote » a effectué « la chambre froide du camp » du jeu « reception-complete »
    Quand « chef de cuisine » effectue « les lieux de la réception » du jeu « reception-complete »
    Alors la réponse a le statut 200
    Et le champ « $.lieux[0].code » vaut « CF-1 »
    Quand « chef de cuisine » effectue « le poulet livré conforme, lot L-2612 rangé à la chambre froide » du jeu « reception-complete »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « l'attestation de la réception » du jeu « receptions »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « les lots du camp » du jeu « reception-complete »
    Alors le champ « $.elements[0].numero » vaut « L-2612 »
    Et le champ « $.elements[0].lieu.nom » vaut « Chambre froide 1 »

  Scénario: EF-39 — Un lieu sans lot ni péremption dit quel champ corriger
    Étant donné « pilote » a effectué « la chambre froide du camp » du jeu « reception-complete »
    Quand « chef de cuisine » effectue « le poulet rangé à la chambre froide sans lot ni péremption » du jeu « reception-complete »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « lieuStockageId » avec le code « approvisionnement.reception.lieu-sans-lot »
```

## Substitution par une autre denrée (EF-41)

```gherkin
  Scénario: EF-41 — Le substitut choisi parmi les offres du fournisseur entre sous sa propre identité
    Étant donné « conseillère en alimentation » a effectué « les cuisses de poulet » du jeu « reception-complete »
    Et « conseillère en alimentation » a effectué « l'article DN-45010 des cuisses » du jeu « reception-complete »
    Et « gestionnaire de contrats » a effectué « la liste de prix des cuisses » du jeu « reception-complete »
    Quand « chef de cuisine » effectue « la recherche des substituts cuisse » du jeu « reception-complete »
    Alors la réponse a le statut 200
    Et le champ « $.substituts » compte 1 élément
    Et le champ « $.substituts[0].codeProduit » vaut « DN-45010 »
    Et le champ « $.substituts[0].prix » vaut « 60.0 »
    Quand « chef de cuisine » effectue « le poulet remplacé par les cuisses, acceptées » du jeu « reception-complete »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « l'attestation de la réception » du jeu « receptions »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.articles[0].constat.substitution.produit.codeProduit » vaut « DN-45010 »
    Quand « chef de cuisine » effectue « le journal du camp » du jeu « inventaire »
    Alors le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].nomDenree » vaut « Cuisses de poulet »
    Et le champ « $.elements[0].quantite » vaut « 10.0 »

  Scénario: EF-41 — Un substitut sans son article dit quel champ corriger
    Étant donné « conseillère en alimentation » a effectué « les cuisses de poulet » du jeu « reception-complete »
    Quand « chef de cuisine » effectue « le poulet remplacé par les cuisses, sans article » du jeu « reception-complete »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « substitution.articleId » avec le code « approvisionnement.reception.substitut-incomplet »
```
