# 92 — Cycle de vie des commandes : confirmation, avenant, annulation, renvoi

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-36 (commandes aux fournisseurs : états jusqu'à la réception et l'annulation), EF-37 (bon transmis au fournisseur : confirmation, avenant tracé, envoi en échec et renvoi) — [VF-92](../../../docs/stories/VF-92.md), [ADR 0206](../../../docs/adr/0206-cycle-de-vie-des-commandes-statut-derive-avenant-annulation-sort-des-envois.md) | [`cycle-commandes.json`](../resources/donnees/cycle-commandes.json) et les jeux du [scénario 37](37-receptions.md) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Une commande envoyée vit encore : le fournisseur confirme l'avoir reçue ; les besoins changent et la
commande change par un avenant tracé (qui, quand, pourquoi, quantités avant et après), renvoyé au fournisseur ; le camp ferme et la
commande est annulée, motif à l'appui, ce qui libère son engagement au budget. Un bon dont l'envoi a échoué se renvoie. La liste dit
où en est chaque commande.

**Préparation.** La commande de demain chez Distribution Nord (une caisse de poitrine de poulet DN-44120), soumise par le chef de
cuisine et validée par le conseiller aux achats. L'échec définitif d'un envoi (courriel ou API) et la libération de l'engagement
dans le journal sont éprouvés par `CycleCommandeControllerTest` : aucune route publique ne fait échouer un envoi.

```gherkin
# language: fr
Fonctionnalité: Cycle de vie des commandes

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
```

## Confirmation du bon (EF-37)

```gherkin
  Scénario: EF-37 — Le conseiller consigne la confirmation du fournisseur
    Quand « conseiller aux achats » effectue « la confirmation de la commande » du jeu « cycle-commandes »
    Alors la réponse a le statut 204
    Et l'en-tête « ETag » vaut « "3" »
    Quand « conseiller aux achats » effectue « la lecture de la commande » du jeu « commandes »
    Alors le champ « $.commande.statut » vaut « CONFIRMEE »
    Et le champ « $.confirmation.origine » vaut « INTERNE »
    Quand « conseiller aux achats » effectue « les commandes confirmées » du jeu « cycle-commandes »
    Alors le champ « $.elements » compte 1 élément

  Scénario: EF-37 — La confirmation exige la version lue et la permission de valider
    Quand « conseiller aux achats » effectue « la confirmation sans version lue » du jeu « cycle-commandes »
    Alors la réponse a le statut 428
    Quand « chef de cuisine » effectue « la confirmation de la commande » du jeu « cycle-commandes »
    Alors la réponse a le statut 403
```

## Avenant tracé d'un bon envoyé (EF-37)

```gherkin
  Scénario: EF-37 — Un avenant change la quantité, garde l'historique et revient à l'état envoyé
    Quand « conseiller aux achats » effectue « l'avenant de trois caisses de poulet » du jeu « cycle-commandes »
    Alors la réponse a le statut 201
    Et le champ « $.numero » vaut « 1 »
    Quand « conseiller aux achats » effectue « la lecture de la commande » du jeu « commandes »
    Alors le champ « $.avenant » vaut « 1 »
    Et le champ « $.commande.statut » vaut « ENVOYEE »
    Et le champ « $.avenants » compte 1 élément
    Et le champ « $.avenants[0].motif » vaut « Hausse des présences au camp »
    Et le champ « $.avenants[0].lignes[0].avant » vaut « 1.0 »
    Et le champ « $.avenants[0].lignes[0].apres » vaut « 3.0 »

  Scénario: EF-37 — Un avenant sans motif, sans changement ou qui vide la commande est refusé
    Quand « conseiller aux achats » effectue « l'avenant sans motif » du jeu « cycle-commandes »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « approvisionnement.avenant.motif-invalide »
    Quand « conseiller aux achats » effectue « l'avenant qui ne change rien » du jeu « cycle-commandes »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « lignes » avec le code « approvisionnement.avenant.sans-changement »
    Quand « conseiller aux achats » effectue « l'avenant qui vide la commande » du jeu « cycle-commandes »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « approvisionnement.commande.vide »
```

## Annulation motivée (EF-36, EF-37)

```gherkin
  Scénario: EF-36 — Le conseiller annule la commande envoyée avec un motif
    Quand « conseiller aux achats » effectue « l'annulation de la commande » du jeu « cycle-commandes »
    Alors la réponse a le statut 204
    Quand « conseiller aux achats » effectue « la lecture de la commande » du jeu « commandes »
    Alors le champ « $.commande.statut » vaut « ANNULEE »
    Et le champ « $.annulation.motif » vaut « Camp fermé par les feux de forêt »
    Quand « conseiller aux achats » effectue « les commandes annulées » du jeu « cycle-commandes »
    Alors le champ « $.elements » compte 1 élément
    Quand « conseiller aux achats » effectue « le bon de commande » du jeu « commandes »
    Alors la réponse a le statut 409
    Quand « conseiller aux achats » effectue « la seconde annulation » du jeu « cycle-commandes »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « approvisionnement.commande.transition-invalide »

  Scénario: EF-36 — Une annulation sans motif est refusée
    Quand « conseiller aux achats » effectue « l'annulation sans motif » du jeu « cycle-commandes »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motif » avec le code « approvisionnement.commande.motif-annulation-invalide »
```

## Renvoi d'un bon (EF-37)

```gherkin
  Scénario: EF-37 — Un bon dont l'envoi n'a pas échoué ne se renvoie pas
    Quand « conseiller aux achats » effectue « le renvoi du bon » du jeu « cycle-commandes »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « approvisionnement.commande.envoi-non-en-echec »
```
