# 62 — Réponse du fournisseur par le portail à une demande de crédit ou de charge

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-43 (demandes de crédit et de charge au fournisseur : réponse du fournisseur), ENF-11 (moindre privilège), ENF-24 (isolement des organisations) — [VF-46](../../../docs/stories/VF-46.md), [ADR 0174](../../../docs/adr/0174-reponse-du-fournisseur-par-le-portail.md) | [`reponse-fournisseur.json`](../resources/donnees/reponse-fournisseur.json), [`finance.json`](../resources/donnees/finance.json), [`portee-tarification.json`](../resources/donnees/portee-tarification.json) et le contexte du scénario 45 | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend (hypothèse de travail, Q-31).** Le fournisseur répond lui-même, dans son espace, aux demandes de crédit ou
de charge émises à son nom : il accepte, ou refuse avec un motif. L'acheteur peut toujours consigner une réponse reçue autrement ;
la première réponse l'emporte. Le canal de la réponse est déterminé par la plateforme, jamais par ce que l'appelant déclare, et il
est publié avec la réponse. Le tenant choisit qui répond : l'acheteur, le fournisseur, ou l'un et l'autre (défaut).

**Préparation.** Le contexte du scénario 45 (commande du poulet chez Distribution Nord reçue et attestée), puis la facture du poulet
à 95,50 $, la demande de crédit préparée et émise par le conseiller aux achats. La pilote inscrit un second fournisseur, Viandes du
sud. Un utilisateur du portail détient la lecture du contrôle et la réponse aux demandes ; il est rattaché à un fournisseur par la
pilote dans chaque scénario. L'avis aux destinataires désignés (`REPONSE_FOURNISSEUR`) est éprouvé par `ControlePrixControllerTest`
et `ReponseFournisseurDonneeEcouteurTest`.

```gherkin
# language: fr
Fonctionnalité: Réponse du fournisseur par le portail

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
    Et « pilote » a effectué « le second fournisseur Viandes du sud » du jeu « portee-tarification »
    Et « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Et « conseiller aux achats » a effectué « l'émission de la demande » du jeu « finance »
    Et l'identifiant de « fournisseur du portail » est retenu sous « portail »
```

```gherkin
  Scénario: EF-43 — Le fournisseur refuse dans le portail la demande émise à son nom, et le canal est publié
    Étant donné « pilote » a effectué « le rattachement du portail à Distribution Nord » du jeu « reponse-fournisseur »
    Et « fournisseur du portail » a effectué « le refus de la demande par le portail » du jeu « reponse-fournisseur »
    Quand « conseiller aux achats » effectue « la lecture de la demande » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.demande.etat » vaut « REFUSEE »
    Et le champ « $.actes.reponse.canal » vaut « PORTAIL_FOURNISSEUR »
    Et le champ « $.actes.reponse.motifRefus » vaut « Le prix de 95,50 $ figure à l'avenant du contrat »

  Scénario: EF-43 — La réponse consignée par l'acheteur porte le canal de la consignation
    Étant donné « conseiller aux achats » a effectué « l'acceptation de la demande » du jeu « finance »
    Quand « conseiller aux achats » effectue « la lecture de la demande » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.actes.reponse.canal » vaut « CONSIGNEE »

  Scénario: EF-43 — La première réponse l'emporte : le fournisseur ne répond plus à une demande déjà consignée
    Étant donné « pilote » a effectué « le rattachement du portail à Distribution Nord » du jeu « reponse-fournisseur »
    Et « conseiller aux achats » a effectué « l'acceptation de la demande » du jeu « finance »
    Quand « fournisseur du portail » effectue « le refus de la demande par le portail » du jeu « reponse-fournisseur »
    Alors la réponse a le statut 409

  Scénario: ENF-24 — Un autre fournisseur ne trouve pas la demande
    Étant donné « pilote » a effectué « le rattachement du portail à Viandes du sud » du jeu « reponse-fournisseur »
    Quand « fournisseur du portail » effectue « l'acceptation de la demande par le portail » du jeu « reponse-fournisseur »
    Alors la réponse a le statut 404

  Scénario: EF-43 — Le tenant réserve la réponse à l'acheteur : le portail est refusé
    Étant donné « pilote » a effectué « la réponse réservée à l'acheteur » du jeu « reponse-fournisseur »
    Et « pilote » a effectué « le rattachement du portail à Distribution Nord » du jeu « reponse-fournisseur »
    Quand « fournisseur du portail » effectue « l'acceptation de la demande par le portail » du jeu « reponse-fournisseur »
    Alors la réponse a le statut 403
    Et la réponse est refusée avec le code « finance.demande.canal-refuse »
    Quand « pilote » effectue « la lecture des paramètres du contrôle » du jeu « reponse-fournisseur »
    Alors le champ « $.reponseDemandes » vaut « ACHETEUR »

  Scénario: EF-43 — Un choix inconnu de qui répond est refusé et dit quel champ corriger
    Quand « pilote » effectue « un canal de réponse inconnu » du jeu « reponse-fournisseur »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « reponseDemandes » avec le code « finance.controle.reponse-demandes-invalide »

  Scénario: ENF-11 — Sans la réponse ni la saisie du contrôle, la réponse est refusée
    Quand « conseillère en alimentation » effectue « l'acceptation de la demande » du jeu « finance »
    Alors la réponse a le statut 403
```
