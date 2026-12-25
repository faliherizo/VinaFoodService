# 97 — Contrepassation d'une demande refusée ou acceptée en partie par le fournisseur

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-40 (demande de remboursement au fournisseur : son refus), EF-43 (acceptation partielle), EF-51 (crédits et charges justes au journal), ENF-24 (isolement des organisations) — [VF-97](../../../docs/stories/VF-97.md), [ADR 0209](../../../docs/adr/0209-contrepassation-d-une-demande-refusee-et-devise-des-ecritures-directes.md) | [`finance.json`](../resources/donnees/finance.json) et le contexte du scénario 45 | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend (hypothèse de travail).** Une demande de crédit émise réduit tout de suite le réalisé du site livré. Si
le fournisseur la refuse, ce crédit ne viendra jamais : le journal budgétaire l'annule par une écriture opposée, à la date de
l'émission, pour que la période d'origine reste juste. S'il n'en accepte qu'une partie, seul l'écart est annulé. L'écriture
d'annulation dit d'où elle vient (source « réponse du fournisseur ») et porte le numéro de la demande. La date de la réponse et
l'idempotence d'une réponse rejouée sont éprouvées par `ControlePrixControllerTest` et `ImputationFinanceEcouteurTest`.

**Préparation.** Le contexte du scénario 45 (commande du poulet chez Distribution Nord reçue et attestée), la facture du poulet à
95,50 $ et la demande de crédit de 6 $ préparée et émise par le conseiller aux achats.

```gherkin
# language: fr
Fonctionnalité: Contrepassation d'une demande refusée ou acceptée en partie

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
    Et « conseiller aux achats » a effectué « la facture du poulet à 95,50 $ » du jeu « finance »
    Et « conseiller aux achats » a effectué « la demande sur le poulet » du jeu « finance »
    Et « conseiller aux achats » a effectué « l'émission de la demande » du jeu « finance »
```

```gherkin
  Scénario: EF-40 — Le refus du fournisseur annule au journal le crédit imputé à l'émission
    Étant donné « conseiller aux achats » a effectué « le refus motivé de la demande » du jeu « finance »
    Quand « conseiller budgétaire » effectue « les ajustements du journal de l'exercice en cours » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 2 éléments
    Et le champ « $.elements[?(@.source == 'DEMANDE')].montant » vaut « [-6.0] »
    Et le champ « $.elements[?(@.source == 'REPONSE')].montant » vaut « [6.0] »
    Et le champ « $.elements[?(@.source == 'REPONSE')].siteId » vaut « ["${camp}"] »

  Scénario: EF-43 — Une acceptation partielle n'annule que l'écart
    Étant donné « conseiller aux achats » a effectué « l'acceptation partielle de la demande » du jeu « finance »
    Quand « conseiller budgétaire » effectue « les ajustements du journal de l'exercice en cours » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.elements[?(@.source == 'REPONSE')].montant » vaut « [3.5] »
    Quand « conseiller aux achats » effectue « la lecture de la demande » du jeu « finance »
    Alors le champ « $.demande.etat » vaut « ACCEPTEE »
    Et le champ « $.actes.reponse.montantAccepte » vaut « 2.5 »

  Scénario: EF-43 — Un montant accepté au-delà du montant demandé est refusé et rien n'est annulé
    Quand « conseiller aux achats » effectue « l'acceptation de la demande au-delà du montant demandé » du jeu « finance »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « montantAccepte » avec le code « finance.demande.montant-accepte-invalide »
    Quand « conseiller budgétaire » effectue « les ajustements du journal de l'exercice en cours » du jeu « finance »
    Alors le champ « $.elements » compte 1 élément

  Scénario: EF-40 — Une acceptation totale n'annule rien
    Étant donné « conseiller aux achats » a effectué « l'acceptation de la demande » du jeu « finance »
    Quand « conseiller budgétaire » effectue « les ajustements du journal de l'exercice en cours » du jeu « finance »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].source » vaut « DEMANDE »
```
