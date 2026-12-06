# 45 — Contrôle hebdomadaire des prix facturés ; demandes de crédit et de charge

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-43 (contrôle hebdomadaire des prix facturés contre les prix convenus et les quantités reçues ; demandes de crédit et de charge au fournisseur) — [VF-21](../../../docs/stories/VF-21.md) | [`finance.json`](../resources/donnees/finance.json), [`receptions.json`](../resources/donnees/receptions.json), [`commandes.json`](../resources/donnees/commandes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`recettes.json`](../resources/donnees/recettes.json), [`menus.json`](../resources/donnees/menus.json), [`inventaire.json`](../resources/donnees/inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Chaque semaine, le service des achats compare les factures des fournisseurs à ce qui a été convenu et
à ce qui a été reçu. Une ligne facturée plus cher que le prix de référence en vigueur à la livraison, ou pour plus que la quantité
gardée à la réception, appelle une demande de crédit ; une ligne facturée moins cher, une demande de charge. Chaque écart montre
ses facteurs : prix de référence et sa source, prix facturé, quantités facturée et reçue. Les petits écarts tiennent dans la
tolérance fixée par le tenant. Une demande se prépare en brouillon, s'émet au fournisseur — par une autre personne au-delà d'un
seuil —, puis est acceptée ou refusée avec motif, et enfin réglée.

**Préparation.** Le contexte du scénario 37 : la commande d'une caisse de poitrine de poulet DN-44120 chez Distribution Nord, au
prix de la liste de 89,50 $ (le contrat CA-2026-014 du camp ne porte pas de prix convenu pour cet article), est envoyée ; le chef
la réceptionne (livrée hier, une caisse conforme) et atteste la réception. Le conseiller aux achats relit le numéro de la commande.
Aucune tolérance ni aucun seuil de double contrôle n'est fixé au départ. La semaine contrôlée est la semaine ISO du jour
(`${semaine}`), celle de la date des factures.

```gherkin
# language: fr
Fonctionnalité: Contrôle des prix facturés, demandes de crédit et de charge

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
    Et « chef de cuisine » a effectué « le poulet livré conforme » du jeu « receptions »
    Et « chef de cuisine » a effectué « l'attestation de la réception » du jeu « receptions »
    Et « conseiller aux achats » a effectué « la lecture du numéro de la commande » du jeu « finance »
```

## Saisie des factures (EF-43)

```gherkin
  Scénario: EF-43 — La commande envoyée préremplit la facture avec la quantité reçue
    Quand « conseiller aux achats » effectue « la commande à facturer » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.receptionAttestee » vaut « true »
    Et le champ « $.articles[0].codeProduit » vaut « DN-44120 »
    Et le champ « $.articles[0].quantiteRecue » vaut « 1.0 »

  Scénario: EF-43 — La facture du fournisseur est enregistrée
    Quand « conseiller aux achats » effectue « la facture du poulet à 95,50 $ » du jeu « finance »
    Alors la réponse a le statut 201

  Scénario: EF-43 — Un numéro déjà saisi chez le même fournisseur est refusé
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Quand « conseiller aux achats » effectue « la même facture saisie une seconde fois » du jeu « finance »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « finance.facture.numero-deja-saisi »

  Scénario: EF-43 — Une facture sans ligne dit quel champ corriger
    Quand « conseiller aux achats » effectue « la facture sans ligne » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « lignes » avec le code « finance.facture.lignes-invalides »

  Scénario: EF-43 — Un prix facturé négatif est refusé sur la ligne
    Quand « conseiller aux achats » effectue « la facture d'un prix négatif » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « lignes[0].prixFacture » avec le code « finance.facture.prix-invalide »

  Scénario: EF-43 — Une facture d'une commande inconnue est refusée
    Quand « conseiller aux achats » effectue « la facture d'une commande inconnue » du jeu « finance »
    Alors la réponse a le statut 404
    Et la réponse est refusée avec le code « finance.commande.introuvable »
```

## Contrôle de la semaine et facteurs de l'écart (EF-43 ; ADR 0104)

```gherkin
  Scénario: EF-43 — Une surfacturation est en écart et appelle un crédit, avec ses facteurs
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Quand « conseiller aux achats » effectue « le contrôle de la semaine » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.semaine » vaut « ${semaine} »
    Et le champ « $.indicateurs.facturesControlees » vaut « 1 »
    Et le champ « $.indicateurs.lignesEnEcart » vaut « 1 »
    Et le champ « $.lignes.elements[0].statut » vaut « EN_ECART »
    Et le champ « $.lignes.elements[0].suite » vaut « CREDIT »
    Et le champ « $.lignes.elements[0].prixConvenu » vaut « 89.5 »
    Et le champ « $.lignes.elements[0].sourcePrix » vaut « LISTE_PRIX »
    Et le champ « $.lignes.elements[0].quantiteRecue » vaut « 1.0 »
    Et le champ « $.lignes.elements[0].ecartPrix » vaut « 6.0 »
    Et le champ « $.lignes.elements[0].ecart » vaut « 6.0 »

  Scénario: EF-43 — Une quantité facturée au-delà de la quantité reçue est en écart
    Étant donné « conseiller aux achats » a effectué « la facture de 2 caisses de poulet au prix de la liste » du jeu « finance »
    Quand « conseiller aux achats » effectue « le contrôle de la semaine » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements[0].statut » vaut « EN_ECART »
    Et le champ « $.lignes.elements[0].ecartPrix » vaut « 0.0 »
    Et le champ « $.lignes.elements[0].ecartQuantite » vaut « 89.5 »
    Et le champ « $.lignes.elements[0].suite » vaut « CREDIT »

  Scénario: EF-43 — Une sous-facturation appelle une charge
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 85,50 $ » du jeu « finance »
    Quand « conseiller aux achats » effectue « le contrôle de la semaine » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements[0].ecart » vaut « -4.0 »
    Et le champ « $.lignes.elements[0].suite » vaut « CHARGE »

  Scénario: EF-43 — Une facture au prix de la liste et à la quantité reçue est conforme, et « écarts seulement » l'écarte
    Étant donné « conseiller aux achats » a effectué « la facture du poulet au prix de la liste » du jeu « finance »
    Quand « conseiller aux achats » effectue « le contrôle des écarts de la semaine » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.indicateurs.facturesControlees » vaut « 1 »
    Et le champ « $.lignes.total » vaut « 0 »

  Scénario: EF-43 — Un écart qui tient dans la tolérance du tenant reste sous le seuil
    Étant donné « pilote » a effectué « la tolérance de 10 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Quand « conseiller aux achats » effectue « le contrôle de la semaine » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements[0].statut » vaut « SOUS_LE_SEUIL »
    Et le champ « $.lignes.elements[0].toleranceMontant » vaut « 10.0 »
    Et le champ « $.indicateurs.lignesEnEcart » vaut « 0 »

  Scénario: EF-43 — Une tolérance hors bornes est refusée
    Quand « pilote » effectue « une tolérance de 150 % » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « tolerancePourcentage » avec le code « finance.controle.tolerance-invalide »

  Scénario: EF-43 — Le contrôle exige une semaine ISO
    Quand « conseiller aux achats » effectue « le contrôle sans semaine » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « semaine » avec le code « finance.controle.semaine-invalide »
```

## Demandes de crédit et de charge : cycle de vie (EF-43)

```gherkin
  Scénario: EF-43 — La demande de crédit se prépare en brouillon, au montant de l'écart
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Quand « conseiller aux achats » effectue « la demande sur le poulet » du jeu « finance »
    Alors la réponse a le statut 201
    Et le champ « $.nature » vaut « CREDIT »
    Et le champ « $.montant » vaut « 6.0 »

  Scénario: EF-43 — La demande fige les facteurs de l'écart
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Quand « conseiller aux achats » effectue « la lecture de la demande » du jeu « finance »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "0" »
    Et le champ « $.demande.etat » vaut « BROUILLON »
    Et le champ « $.lignes[0].facteurs.prixConvenu » vaut « 89.5 »
    Et le champ « $.lignes[0].facteurs.prixFacture » vaut « 95.5 »
    Et le champ « $.lignes[0].facteurs.sourcePrix » vaut « LISTE_PRIX »

  Scénario: EF-43 — La sous-facturation donne une demande de charge
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 85,50 $ » du jeu « finance »
    Quand « conseiller aux achats » effectue « la demande sur le poulet » du jeu « finance »
    Alors la réponse a le statut 201
    Et le champ « $.nature » vaut « CHARGE »
    Et le champ « $.montant » vaut « 4.0 »

  Scénario: EF-43 — Une ligne conforme ne fait pas l'objet d'une demande
    Étant donné « conseiller aux achats » a effectué « la facture du poulet au prix de la liste » du jeu « finance »
    Quand « conseiller aux achats » effectue « la demande sur le poulet » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « denreeIds » avec le code « finance.demande.lignes-invalides »

  Scénario: EF-43 — Une demande sans motif dit quel champ corriger
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Quand « conseiller aux achats » effectue « la demande sur le poulet sans motif » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « finance.demande.motif-invalide »

  Scénario: EF-43 — Une ligne déjà portée par une demande en cours n'en reçoit pas une seconde
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Quand « conseiller aux achats » effectue « une seconde demande sur le poulet » du jeu « finance »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « finance.demande.ligne-deja-demandee »

  Scénario: EF-43 — La ligne contrôlée nomme la demande qui la porte
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Quand « conseiller aux achats » effectue « le contrôle de la semaine » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.lignes.elements[0].demande.etat » vaut « BROUILLON »
    Et le champ « $.lignes.elements[0].demande.nature » vaut « CREDIT »

  Scénario: EF-43 — Émise, acceptée puis réglée
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Et « conseiller aux achats » a effectué « l'émission de la demande » du jeu « finance »
    Et « conseiller aux achats » a effectué « l'acceptation de la demande » du jeu « finance »
    Et « conseiller aux achats » a effectué « le règlement de la demande » du jeu « finance »
    Quand « conseiller aux achats » effectue « la lecture de la demande » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.demande.etat » vaut « REGLEE »
    Et le champ « $.actes.reponse.acceptee » vaut « true »
    Et l'en-tête « ETag » vaut « "3" »

  Scénario: EF-43 — Les demandes émises se listent
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Et « conseiller aux achats » a effectué « l'émission de la demande » du jeu « finance »
    Quand « conseillère en alimentation » effectue « les demandes émises » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].etat » vaut « EMISE »

  Scénario: EF-43 — Un refus exige le motif du fournisseur
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Et « conseiller aux achats » a effectué « l'émission de la demande » du jeu « finance »
    Quand « conseiller aux achats » effectue « le refus de la demande sans motif » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « finance.demande.motif-invalide »

  Scénario: EF-43 — Une demande refusée libère la ligne pour une nouvelle demande
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Et « conseiller aux achats » a effectué « l'émission de la demande » du jeu « finance »
    Et « conseiller aux achats » a effectué « le refus motivé de la demande » du jeu « finance »
    Quand « conseiller aux achats » effectue « une seconde demande sur le poulet » du jeu « finance »
    Alors la réponse a le statut 201

  Scénario: EF-43 — Une demande émise ne se règle pas avant d'être acceptée
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Et « conseiller aux achats » a effectué « l'émission de la demande » du jeu « finance »
    Quand « conseiller aux achats » effectue « le règlement de la demande émise » du jeu « finance »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « finance.demande.transition-invalide »

  Scénario: EF-43 — Une transition exige la version lue
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Quand « conseiller aux achats » effectue « l'émission de la demande sans version » du jeu « finance »
    Alors la réponse a le statut 428
```

## Double contrôle au-delà du seuil (EF-43 ; ADR 0148)

```gherkin
  Scénario: EF-43 — Au-delà du seuil, l'auteur de la demande ne peut pas l'émettre
    Étant donné « pilote » a effectué « le seuil de double contrôle à 5 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Quand « conseiller aux achats » effectue « l'émission de la demande » du jeu « finance »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « finance.demande.emission-par-l-auteur »

  Scénario: EF-43 — Au-delà du seuil, une autre personne émet la demande
    Étant donné « pilote » a effectué « le seuil de double contrôle à 5 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Quand « conseillère en alimentation » effectue « l'émission de la demande » du jeu « finance »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "1" »
```

## Refus et isolement

```gherkin
  Scénario: EF-43 — Saisir une facture exige la permission
    Quand « chef de cuisine » effectue « la facture du poulet à 95,50 $ » du jeu « finance »
    Alors la réponse a le statut 403

  Scénario: EF-43 — Lire le contrôle des prix exige la permission
    Quand « chef de cuisine » effectue « le contrôle de la semaine » du jeu « finance »
    Alors la réponse a le statut 403

  Scénario: EF-43 — Émettre une demande exige la permission
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Quand « pilote » effectue « l'émission de la demande » du jeu « finance »
    Alors la réponse a le statut 403

  Scénario: EF-43 — Une demande d'un autre tenant reste invisible
    Étant donné « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Quand « conseiller aux achats » d'un autre tenant effectue « la lecture de la demande » du jeu « finance »
    Alors la réponse a le statut 404
```
