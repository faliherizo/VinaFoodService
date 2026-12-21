# 37 — Réception des commandes : qualité, conformité, retours, substitutions, attestation ; production et pertes dans l'inventaire

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-39 (qualité et conformité au bon, exigence minimale EM-12), EF-40 (retours et demande de remboursement), EF-41 (substitutions, numéro du bon de livraison), EF-42 (attestation du chef) ; EF-33 (inventaire théorique alimenté par la réception, la production et les pertes) — [VF-10](../../../docs/stories/VF-10.md) | [`receptions.json`](../resources/donnees/receptions.json), [`commandes.json`](../resources/donnees/commandes.json), [`production.json`](../resources/donnees/production.json), [`inventaire.json`](../resources/donnees/inventaire.json), [`menus.json`](../resources/donnees/menus.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`recettes.json`](../resources/donnees/recettes.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Au quai, le chef cuisinier reprend le bon de livraison, constate chaque article commandé — quantité
livrée, qualité, substitution, péremption — et retourne ce qui n'est pas conforme : rien n'est remplacé, la prochaine livraison est
dans deux semaines, et le fournisseur reçoit une demande de remboursement. Le chef atteste la réception ; elle ne change plus, ce
qui est gardé entre en inventaire au prix convenu et la commande n'est plus attendue. La production et les pertes de denrées
retirent à leur tour leurs quantités de l'inventaire théorique.

**Préparation.** Le contexte du scénario 32 (camp, Distribution Nord, poitrine de poulet DN-44120 en caisse de 18 kg à 89,50 $,
poulet à la crème servi demain par un cycle approuvé) ; la commande d'une caisse est préparée par le chef, validée et envoyée par
le conseiller aux achats ; la pilote désigne le catalogue des motifs de retour (« Mauvaise qualité ») et ceux de l'inventaire.

```gherkin
# language: fr
Fonctionnalité: Réception des commandes et inventaire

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
```

## Bon de livraison et commandes à recevoir (EF-41)

```gherkin
  Scénario: EF-41 — La commande envoyée attend sa réception
    Quand « chef de cuisine » effectue « les commandes à recevoir » du jeu « receptions »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].etatReception » vaut « A_RECEVOIR »

  Scénario: EF-41 — La réception commence avec le numéro du bon de livraison
    Quand « chef de cuisine » effectue « le commencement de la réception » du jeu « receptions »
    Alors la réponse a le statut 201
    Et l'en-tête « ETag » vaut « "0" »
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors la réponse a le statut 200
    Et le champ « $.etat » vaut « EN_COURS »
    Et le champ « $.numeroBonLivraison » vaut « BL-88412 »
    Et le champ « $.articles » compte 1 élément
    Et le champ « $.articles[0].codeProduit » vaut « DN-44120 »

  Scénario: EF-41 — Un bon sans numéro dit quel champ corriger
    Quand « chef de cuisine » effectue « le commencement sans numéro de bon » du jeu « receptions »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « numeroBonLivraison » avec le code « approvisionnement.reception.bon-livraison-invalide »

  Scénario: EF-41 — Le gestionnaire de contrats ne réceptionne pas
    Quand « gestionnaire de contrats » effectue « le commencement de la réception » du jeu « receptions »
    Alors la réponse a le statut 403
```

## Qualité, conformité et substitutions (EF-39, EF-41)

```gherkin
  Scénario: EF-39 — Les motifs de retour viennent du catalogue que le tenant désigne
    Quand « chef de cuisine » effectue « les motifs de retour » du jeu « receptions »
    Alors la réponse a le statut 200
    Et le champ « $.motifsRetour[0].code » vaut « MAUVAISE_QUALITE »

  Scénario: EF-39 — Une non-conformité sans motif dit quel champ corriger
    Étant donné « chef de cuisine » a effectué « le commencement de la réception » du jeu « receptions »
    Quand « chef de cuisine » effectue « la moitié du poulet non conforme, sans motif » du jeu « receptions »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motifRetourId » avec le code « approvisionnement.reception.motif-requis »

  Scénario: EF-39 — Le chef retourne la moitié non conforme et voit l'écart au bon
    Étant donné « chef de cuisine » a effectué « le commencement de la réception » du jeu « receptions »
    Quand « chef de cuisine » effectue « la moitié du poulet retournée pour mauvaise qualité » du jeu « receptions »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.articles[0].constat.quantiteAcceptee » vaut « 0.5 »
    Et le champ « $.articles[0].constat.ecart » vaut « EXACT »
    Et le champ « $.montantRetours » vaut « 44.75 »

  Scénario: EF-41 — Une substitution acceptée est inscrite avec son prix
    Étant donné « chef de cuisine » a effectué « le commencement de la réception » du jeu « receptions »
    Quand « chef de cuisine » effectue « le poulet substitué accepté » du jeu « receptions »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.articles[0].constat.substitution.description » vaut « Poitrine de poulet avec peau »
    Et le champ « $.articles[0].constat.substitution.prix » vaut « 85.0 »
```

## Attestation, inventaire et remboursement (EF-40, EF-42)

```gherkin
  Scénario: EF-42 — L'attestation exige que chaque article soit constaté
    Étant donné « chef de cuisine » a effectué « le commencement de la réception » du jeu « receptions »
    Quand « chef de cuisine » effectue « l'attestation de la réception sans constat » du jeu « receptions »
    Alors la réponse est refusée avec le code « approvisionnement.reception.articles-a-constater »

  Scénario: EF-40, EF-42 — L'attestation met en inventaire ce qui est gardé et demande le remboursement des retours
    Étant donné « conseiller aux achats » a effectué « le canal courriel de Distribution Nord » du jeu « commandes »
    Et « chef de cuisine » a effectué « le commencement de la réception » du jeu « receptions »
    Et « chef de cuisine » a effectué « la moitié du poulet retournée pour mauvaise qualité » du jeu « receptions »
    Quand « chef de cuisine » effectue « l'attestation de la réception » du jeu « receptions »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "2" »
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.etat » vaut « ATTESTEE »
    Et le champ « $.remboursement.montant » vaut « 44.75 »
    Et le champ « $.remboursement.retours » compte 1 élément
    Quand « pilote » effectue « la boîte d'envoi » du jeu « commandes »
    Alors le champ « $.elements[0].type » vaut « DEMANDE_REMBOURSEMENT »
    Et le champ « $.elements[0].destinataire » vaut « commandes@distribution-nord.example »
    Quand « chef de cuisine » effectue « le journal du camp » du jeu « inventaire »
    Alors le champ « $.elements[0].nature » vaut « ENTREE »
    Et le champ « $.elements[0].quantite » vaut « 9.0 »
    Quand « chef de cuisine » effectue « les besoins de demain au camp » du jeu « commandes »
    Alors le champ « $.besoins[0].enAttente » vaut « 0.0 »
    Et le champ « $.besoins[0].stock » vaut « 9.0 »

  Scénario: EF-42 — Une réception attestée ne change plus
    Étant donné « chef de cuisine » a effectué « le commencement de la réception » du jeu « receptions »
    Et « chef de cuisine » a effectué « le poulet livré conforme » du jeu « receptions »
    Et « chef de cuisine » a effectué « l'attestation de la réception » du jeu « receptions »
    Quand « chef de cuisine » effectue « un second constat du poulet après l'attestation » du jeu « receptions »
    Alors la réponse est refusée avec le code « approvisionnement.reception.attestee »

  Scénario: EF-42 — La réception d'un autre tenant reste invisible
    Étant donné « chef de cuisine » a effectué « le commencement de la réception » du jeu « receptions »
    Quand « chef de cuisine » d'un autre tenant effectue « la lecture de la réception » du jeu « receptions »
    Alors la réponse a le statut 404
```

## Intégration production → inventaire (EF-33 ; ADR 0131)

```gherkin
  Scénario: EF-33 — La production sort de l'inventaire les ingrédients de la recette à l'échelle des portions produites
    Étant donné « pilote » a effectué « les référentiels de la production désignés » du jeu « production »
    Et « chef de cuisine » a effectué « la production du dîner d'hier » du jeu « production »
    Quand « chef de cuisine » effectue « le journal du camp » du jeu « inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].nature » vaut « SORTIE_PRODUCTION »
    Et le champ « $.elements[0].quantite » vaut « -9.3 »

  Scénario: EF-33 — La perte d'une denrée sort de l'inventaire, et sa correction ne compte que la nouvelle quantité
    Étant donné « pilote » a effectué « les référentiels de la production désignés » du jeu « production »
    Et « chef de cuisine » a effectué « la perte de 2 kg de poulet » du jeu « receptions »
    Et « chef de cuisine » a effectué « la correction de la perte de poulet à 0,5 kg » du jeu « receptions »
    Quand « chef de cuisine » effectue « l'inventaire du camp » du jeu « inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].theorique » vaut « -0.5 »
```
