# 32 — Commandes aux fournisseurs : besoins, validation et bon de commande

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-36 (commandes préparées selon les menus, les présences prévues, l'inventaire et les commandes en attente), EF-37 (bon de commande envoyé au fournisseur) — [VF-09](../../../docs/stories/VF-09.md) | [`commandes.json`](../resources/donnees/commandes.json), [`menus.json`](../resources/donnees/menus.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`recettes.json`](../resources/donnees/recettes.json), [`catalogue.json`](../resources/donnees/catalogue.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le chef ne recompte plus ses besoins à la main : la commande d'un fournisseur part des menus
approuvés et des présences prévues, retranche l'inventaire et ce qui est déjà commandé, et s'arrondit à l'unité de commande. Le
chef ajuste et soumet ; une autre personne valide et envoie. Le bon de commande est un PDF accessible ; le fournisseur en est
avisé à l'adresse de son canal d'envoi.

**Préparation.** Tenant neuf par scénario ; le camp est desservi par le contrat CA-2026-014 de Distribution Nord (poitrine de
poulet DN-44120, caisse de 18 kg à 89,50 $) ; le poulet à la crème (1,5 kg de poulet pour 10 portions) est servi demain au dîner
par un cycle approuvé ; l'équipe A (120 personnes) est présente au camp, prévue par la stratégie des contingents. Besoin attendu :
120 portions × 1,5 kg ÷ 10 = **18 kg**, soit **1 caisse** de 18 kg (89,50 $). L'inventaire n'est pas encore tenu (VF-11) : il vaut 0.

```gherkin
# language: fr
Fonctionnalité: Commandes aux fournisseurs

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
```

## Besoins calculés et préparation (EF-36)

```gherkin
  Scénario: EF-36 — Le besoin vaut les menus approuvés multipliés par les présences prévues, moins l'inventaire et l'attendu
    Quand « chef de cuisine » effectue « les besoins de demain au camp » du jeu « commandes »
    Alors la réponse a le statut 200
    Et le champ « $.strategiePrevision » vaut « contingents »
    Et le champ « $.besoins » compte 1 élément
    Et le champ « $.besoins[0].menus » vaut « 18.0 »
    Et le champ « $.besoins[0].stock » vaut « 0.0 »
    Et le champ « $.besoins[0].enAttente » vaut « 0.0 »
    Et le champ « $.besoins[0].net » vaut « 18.0 »
    Et le champ « $.besoins[0].contributions[0].recette » vaut « Poulet à la crème »
    Et le champ « $.estStockTenu » vaut « false »

  Scénario: EF-36 — La commande préparée arrondit le besoin net à l'unité de commande du fournisseur
    Étant donné « chef de cuisine » a effectué « la commande de demain chez Distribution Nord » du jeu « commandes »
    Quand « chef de cuisine » effectue « la lecture de la commande » du jeu « commandes »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "0" »
    Et le champ « $.commande.etat » vaut « BROUILLON »
    Et le champ « $.commande.fournisseur » vaut « Distribution Nord »
    Et le champ « $.lignes » compte 1 élément
    Et le champ « $.lignes[0].codeProduit » vaut « DN-44120 »
    Et le champ « $.lignes[0].proposee » vaut « 1.0 »
    Et le champ « $.lignes[0].montant » vaut « 89.5 »

  Scénario: EF-36 — Une préparation sans fournisseur dit quel champ corriger
    Quand « chef de cuisine » effectue « la commande sans fournisseur » du jeu « commandes »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « fournisseurId » avec le code « approvisionnement.commande.fournisseur-requis »

  Scénario: EF-36 — La quantité ajustée garde la proposition et refuse une version dépassée
    Étant donné « chef de cuisine » a effectué « la commande de demain chez Distribution Nord » du jeu « commandes »
    Et « chef de cuisine » a effectué « deux caisses de poulet » du jeu « commandes »
    Quand « chef de cuisine » effectue « deux caisses de poulet sur une version dépassée » du jeu « commandes »
    Alors la réponse a le statut 409
    Quand « chef de cuisine » effectue « la lecture de la commande » du jeu « commandes »
    Alors le champ « $.lignes[0].quantite » vaut « 2.0 »
    Et le champ « $.lignes[0].proposee » vaut « 1.0 »
    Et le champ « $.commande.montant » vaut « 179.0 »

  Scénario: EF-36 — Une commande envoyée est retranchée du besoin comme attendue
    Étant donné « chef de cuisine » a effectué « la commande de demain chez Distribution Nord » du jeu « commandes »
    Et « chef de cuisine » a effectué « la soumission de la commande » du jeu « commandes »
    Et « conseiller aux achats » a effectué « la validation de la commande » du jeu « commandes »
    Quand « chef de cuisine » effectue « les besoins de demain au camp » du jeu « commandes »
    Alors la réponse a le statut 200
    Et le champ « $.besoins[0].enAttente » vaut « 18.0 »
    Et le champ « $.besoins[0].net » vaut « 0.0 »
```

## Validation par une autre personne et bon de commande (EF-37)

```gherkin
  Scénario: EF-37 — Le conseiller valide la commande soumise et le fournisseur est avisé à l'adresse de son canal
    Étant donné « conseiller aux achats » a effectué « le canal courriel de Distribution Nord » du jeu « commandes »
    Et « chef de cuisine » a effectué « la commande de demain chez Distribution Nord » du jeu « commandes »
    Et « chef de cuisine » a effectué « la soumission de la commande » du jeu « commandes »
    Quand « conseiller aux achats » effectue « la validation de la commande » du jeu « commandes »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "2" »
    Quand « pilote » effectue « la boîte d'envoi » du jeu « commandes »
    Alors le champ « $.elements[0].type » vaut « BON_DE_COMMANDE »
    Et le champ « $.elements[0].destinataire » vaut « commandes@distribution-nord.example »
    Quand « conseiller aux achats » effectue « les commandes envoyées » du jeu « commandes »
    Alors le champ « $.elements » compte 1 élément

  Scénario: EF-37 — Le bon de commande envoyé est un PDF
    Étant donné « chef de cuisine » a effectué « la commande de demain chez Distribution Nord » du jeu « commandes »
    Et « chef de cuisine » a effectué « la soumission de la commande » du jeu « commandes »
    Et « conseiller aux achats » a effectué « la validation de la commande » du jeu « commandes »
    Quand « chef de cuisine » effectue « le bon de commande » du jeu « commandes »
    Alors la réponse a le statut 200
    Et l'en-tête « Content-Type » vaut « application/pdf »

  Scénario: EF-37 — Le bon d'une commande non envoyée n'existe pas
    Étant donné « chef de cuisine » a effectué « la commande de demain chez Distribution Nord » du jeu « commandes »
    Quand « chef de cuisine » effectue « le bon de commande » du jeu « commandes »
    Alors la réponse est refusée avec le code « approvisionnement.commande.bon-indisponible »

  Scénario: EF-37 — Le conseiller retourne la commande au chef avec ce qu'il faut corriger
    Étant donné « chef de cuisine » a effectué « la commande de demain chez Distribution Nord » du jeu « commandes »
    Et « chef de cuisine » a effectué « la soumission de la commande » du jeu « commandes »
    Quand « conseiller aux achats » effectue « le retour de la commande » du jeu « commandes »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « la lecture de la commande » du jeu « commandes »
    Alors le champ « $.commande.etat » vaut « BROUILLON »
    Et le champ « $.commentaire » vaut « Une caisse suffit. »

  Scénario: EF-37 — Le chef ne valide pas la commande qu'il prépare
    Étant donné « chef de cuisine » a effectué « la commande de demain chez Distribution Nord » du jeu « commandes »
    Et « chef de cuisine » a effectué « la soumission de la commande » du jeu « commandes »
    Quand « chef de cuisine » effectue « la validation de la commande » du jeu « commandes »
    Alors la réponse a le statut 403
```
