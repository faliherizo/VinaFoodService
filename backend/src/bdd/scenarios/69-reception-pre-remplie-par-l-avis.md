# 69 — Réception pré-remplie par l'avis de livraison du fournisseur

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-41 (exactitude du bon de livraison contre la commande), EF-39 (qualité et conformité à la réception) — [VF-53](../../../docs/stories/VF-53.md), [ADR 0158](../../../docs/adr/0158-avis-de-livraison-entrants-signes-compares-et-offerts-a-la-reception.md) | [`receptions.json`](../resources/donnees/receptions.json) et les jeux du [scénario 37](37-receptions.md) | `EtapesRequetes`, `EtapesCommunes`, `EtapesAvisLivraison` |

**Ce que le client attend.** Quand le fournisseur a annoncé sa livraison, le chef cuisinier retrouve, à l'ouverture de la
réception, ce que l'avis annonce pour chaque article — quantité, lot, date de péremption — et les écarts de l'avis à la commande.
Il confirme ou corrige : rien n'est enregistré sans sa saisie. Une fois la réception attestée, l'avis n'est plus proposé.

**Préparation.** Le contexte du scénario 37 (commande d'une caisse de poitrine de poulet DN-44120 envoyée à Distribution Nord).
L'avis signé du fournisseur est éprouvé de bout en bout par `EchangesFournisseursControllerTest` (le secret de signature est lié à
un tenant fixe) ; ici, l'avis reçu est posé par le dépôt du module integration (`EtapesAvisLivraison`).

```gherkin
# language: fr
Fonctionnalité: Réception pré-remplie par l'avis de livraison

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

## Proposition de l'avis à la réception (EF-41, EF-39)

```gherkin
  Scénario: EF-41 — Sans avis du fournisseur, la réception ne propose rien
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors la réponse a le statut 200
    Et le champ « $.avisLivraison » vaut « null »

  Scénario: EF-41 — La réception propose la quantité, le lot et la péremption annoncés, et l'écart à la commande
    Étant donné le fournisseur rédige l'avis « ASN-69 » de la « commande »
    Et l'avis annonce « 0.5 » de l'article « DN-44120 », lot « L-2611 », périmant dans « 20 » jours
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors la réponse a le statut 200
    Et le champ « $.etat » vaut « A_RECEVOIR »
    Et le champ « $.avisLivraison.numero » vaut « ASN-69 »
    Et le champ « $.avisLivraison.conforme » vaut « false »
    Et le champ « $.avisLivraison.ecarts » compte 1 élément
    Et le champ « $.avisLivraison.ecarts[0].type » vaut « QUANTITE »
    Et le champ « $.avisLivraison.ecarts[0].commandee.codeProduit » vaut « DN-44120 »
    Et le champ « $.avisLivraison.ecarts[0].annoncee.quantite » vaut « 0.5 »
    Et le champ « $.avisLivraison.ecarts[0].annoncee.lot » vaut « L-2611 »
    Et le champ « $.avisLivraison.ecarts[0].annoncee.peremption » vaut « ${aujourdhui+20} »

  Scénario: EF-39 — La proposition n'enregistre rien : le constat reste celui du chef
    Étant donné le fournisseur rédige l'avis « ASN-69 » de la « commande »
    Et l'avis annonce « 0.5 » de l'article « DN-44120 », lot « L-2611 », périmant dans « 20 » jours
    Et « chef de cuisine » a effectué « le commencement de la réception » du jeu « receptions »
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.articles[0].constat » vaut « null »
    Et le champ « $.avisLivraison.ecarts[0].annoncee.quantite » vaut « 0.5 »
    Quand « chef de cuisine » effectue « le poulet livré conforme » du jeu « receptions »
    Alors la réponse a le statut 204
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.articles[0].constat.quantiteLivree » vaut « 1 »

  Scénario: EF-41 — Une réception attestée ne propose plus l'avis
    Étant donné le fournisseur rédige l'avis « ASN-69 » de la « commande »
    Et l'avis annonce « 0.5 » de l'article « DN-44120 », lot « L-2611 », périmant dans « 20 » jours
    Et « chef de cuisine » a effectué « le commencement de la réception » du jeu « receptions »
    Et « chef de cuisine » a effectué « le poulet livré conforme » du jeu « receptions »
    Et « chef de cuisine » a effectué « l'attestation de la réception » du jeu « receptions »
    Quand « chef de cuisine » effectue « la lecture de la réception » du jeu « receptions »
    Alors le champ « $.etat » vaut « ATTESTEE »
    Et le champ « $.avisLivraison » vaut « null »
```
