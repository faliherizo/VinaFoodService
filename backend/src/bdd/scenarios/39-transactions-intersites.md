# 39 — Transactions intersites : transferts, approbation, réception et charge interne

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-54 (transactions intersites : transferts de denrées et production centralisée entre sites, charges internes) — [VF-23](../../../docs/stories/VF-23.md) | [`finance.json`](../resources/donnees/finance.json), [`inventaire.json`](../resources/donnees/inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesInventaire`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Un site cède des denrées, ou des mets d'une production centralisée, à un autre site du même
donneur d'ordre. Le site qui envoie les voit sortir de son inventaire à leur coût moyen pondéré ; le site qui reçoit les voit
entrer au même coût, et reçoit une charge interne du type désigné par le tenant. Au-delà d'un seuil fixé par le tenant, une autre
personne que l'expéditeur approuve le transfert avant qu'il ne quitte le site. La réception confirme les quantités : un écart
doit être motivé, et la charge interne suit la valeur reçue.

**Préparation.** Tenant neuf par scénario ; le camp et la cafétéria ; la poitrine de poulet (unité principale kg) ; un catalogue
« Types de charge interne » désigné ; une réception de 36 kg de poulet à 5,00 $ le kg au camp, enregistrée par le point d'entrée
applicatif de l'inventaire (VF-11). Aucun seuil d'approbation n'est fixé au départ.

```gherkin
# language: fr
Fonctionnalité: Transactions intersites

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « pilote » a effectué « la cafétéria » du jeu « finance »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « pilote » a effectué « les types de charge interne désignés » du jeu « finance »
    Et la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
```

## Envoi sous le seuil, sortie au coût moyen pondéré (EF-54)

```gherkin
  Scénario: EF-54 — Sans seuil, le transfert quitte le camp dès l'envoi, au coût moyen pondéré
    Quand « chef de cuisine » effectue « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Alors la réponse a le statut 201
    Et le champ « $.etat » vaut « EN_TRANSIT »

  Scénario: EF-54 — La sortie du camp est un mouvement TRANSFERT du journal
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Quand « chef de cuisine » effectue « le journal du camp » du jeu « inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].nature » vaut « TRANSFERT »
    Et le champ « $.elements[0].quantite » vaut « -6.0 »
    Et le champ « $.elements[0].valeur » vaut « -30.0 »

  Scénario: EF-54 — Un envoi au-delà du stock théorique est refusé sur la ligne
    Quand « chef de cuisine » effectue « l'envoi de 100 kg de poulet à la cafétéria » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « lignes[0].quantite » avec le code « finance.transfert.stock-insuffisant »

  Scénario: EF-54 — Le site destinataire diffère du site émetteur
    Quand « chef de cuisine » effectue « l'envoi de poulet au camp lui-même » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « siteBeneficiaireId » avec le code « finance.transfert.meme-site »
```

## Réception et charge interne (EF-54)

```gherkin
  Scénario: EF-54 — La réception motivée inscrit la charge interne à la valeur reçue
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Et « chef de cuisine » a effectué « la réception de 5 kg sur 6, motivée » du jeu « finance »
    Quand « chef de cuisine » effectue « la lecture du transfert » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.transfert.etat » vaut « RECU »
    Et le champ « $.transfert.valeur » vaut « 30.0 »
    Et le champ « $.chargeInterne.montant » vaut « 25.0 »
    Et le champ « $.chargeInterne.typeChargeId » vaut « ${typeDenrees} »
    Et le champ « $.actes.motifEcart » vaut « Bac renversé au déchargement »

  Scénario: EF-54 — L'entrée à la cafétéria se fait au coût d'expédition
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Et « chef de cuisine » a effectué « la réception de 5 kg sur 6, motivée » du jeu « finance »
    Quand « chef de cuisine » effectue « le journal de la cafétéria » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].nature » vaut « TRANSFERT »
    Et le champ « $.elements[0].quantite » vaut « 5.0 »
    Et le champ « $.elements[0].valeur » vaut « 25.0 »

  Scénario: EF-54 — Un écart de réception sans motif est refusé
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Quand « chef de cuisine » effectue « la réception de 5 kg sur 6, sans motif » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « finance.transfert.motif-requis »

  Scénario: EF-54 — Les transferts reçus portent leur charge interne
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Et « chef de cuisine » a effectué « la réception de 5 kg sur 6, motivée » du jeu « finance »
    Quand « chef de cuisine » effectue « les transferts reçus à la cafétéria » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].chargeInterne » vaut « 25.0 »
```

## Seuil d'approbation et séparation des tâches (EF-54)

```gherkin
  Scénario: EF-54 — Au-delà du seuil, le transfert attend l'approbation
    Étant donné « pilote » a effectué « le seuil d'approbation à 20 $ » du jeu « finance »
    Quand « chef de cuisine » effectue « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Alors la réponse a le statut 201
    Et le champ « $.etat » vaut « A_APPROUVER »

  Scénario: EF-54 — Une autre personne que l'expéditeur approuve, puis la cafétéria reçoit
    Étant donné « pilote » a effectué « le seuil d'approbation à 20 $ » du jeu « finance »
    Et « chef de cuisine » a effectué « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Et « conseillère en alimentation » a effectué « l'approbation du transfert » du jeu « finance »
    Et « chef de cuisine » a effectué « la réception du transfert approuvé » du jeu « finance »
    Quand « chef de cuisine » effectue « la lecture du transfert » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.transfert.etat » vaut « RECU »
    Et le champ « $.chargeInterne.montant » vaut « 30.0 »

  Scénario: EF-54 — L'expéditeur ne peut pas approuver son propre transfert, même s'il approuve d'autres transferts
    Étant donné « pilote » a effectué « le seuil d'approbation à 20 $ » du jeu « finance »
    Et « pilote » a effectué « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Quand « pilote » effectue « l'approbation du transfert » du jeu « finance »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « finance.transfert.approbation-par-l-auteur »

  Scénario: EF-54 — Approuver exige la permission
    Étant donné « pilote » a effectué « le seuil d'approbation à 20 $ » du jeu « finance »
    Et « chef de cuisine » a effectué « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Quand « chef de cuisine » effectue « l'approbation du transfert » du jeu « finance »
    Alors la réponse a le statut 403

  Scénario: EF-54 — Un refus exige un motif
    Étant donné « pilote » a effectué « le seuil d'approbation à 20 $ » du jeu « finance »
    Et « chef de cuisine » a effectué « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Quand « conseillère en alimentation » effectue « le refus du transfert sans motif » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « finance.transfert.motif-invalide »

  Scénario: EF-54 — Un transfert refusé ne sort rien de l'inventaire
    Étant donné « pilote » a effectué « le seuil d'approbation à 20 $ » du jeu « finance »
    Et « chef de cuisine » a effectué « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Et « conseillère en alimentation » a effectué « le refus motivé du transfert » du jeu « finance »
    Quand « chef de cuisine » effectue « le journal du camp » du jeu « inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 1 »
    Et le champ « $.elements[0].nature » vaut « ENTREE »
```

## Refus et isolement

```gherkin
  Scénario: EF-54 — Envoyer un transfert exige la permission
    Quand « commis de cuisine » effectue « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Alors la réponse a le statut 403

  Scénario: EF-54 — Un transfert d'un autre tenant reste invisible
    Étant donné « chef de cuisine » a effectué « l'envoi de 6 kg de poulet à la cafétéria » du jeu « finance »
    Quand « chef de cuisine » d'un autre tenant effectue « la lecture du transfert » du jeu « finance »
    Alors la réponse a le statut 404
```
