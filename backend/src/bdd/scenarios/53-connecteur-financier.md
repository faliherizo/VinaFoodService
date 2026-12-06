# 53 — Connecteur financier : réglage, chargement des budgets, quarantaine, correspondances, boîte d'envoi

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-56 (échanges avec le système comptable : budgets, factures, paiements reçus ; engagements et demandes envoyés), ENF-04 (interface normalisée, secret au coffre), ENF-11 (moindre privilège), ENF-24 (isolement) — [VF-27](../../../docs/stories/VF-27.md), [ADR 0161](../../../docs/adr/0161-connecteur-financier-strategies-correspondances-et-boite-d-envoi-comptable.md), [ADR 0162](../../../docs/adr/0162-chargements-comptables-quarantaine-et-fraicheur.md) | [`comptabilite.json`](../resources/donnees/comptabilite.json), [`echanges.json`](../resources/donnees/echanges.json), [`partenaires.json`](../resources/donnees/partenaires.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** L'administration relie le tenant à son système comptable par un connecteur qu'elle règle elle-même :
stratégie, adresses, nom du secret déposé au coffre (jamais sa valeur). Les budgets, factures et paiements reçus entrent dans la
finance par ses propres règles ; une ligne dont le code comptable n'a pas de correspondance est mise en quarantaine avec un motif
qui dit quoi corriger, sans bloquer les autres. Les engagements et demandes partent par une boîte d'envoi rejouable.

**Préparation.** Tenant neuf par scénario ; la pilote inscrit le fournisseur Denrées du nord. Le connecteur de démonstration
n'appelle aucun réseau : il rend deux budgets fictifs (centres de coûts `CC-DEMO-01` et `CC-DEMO-99`) qu'aucune correspondance ne
relie à un site dans ce tenant. L'import d'un budget relié à un site, d'une facture et d'un paiement, et l'expédition des
engagements et demandes de la boîte d'envoi sont éprouvés par `ConnecteurFinancierControllerTest` (le site et la commande envoyée
se posent par le dépôt) ; l'adaptateur SAP BTP par `ConnecteurSapBtpAdaptateurTest`, contre un serveur simulé.

```gherkin
# language: fr
Fonctionnalité: Connecteur financier

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le fournisseur Denrées du nord » du jeu « partenaires »

  Scénario: EF-56 — Les stratégies comptables sont publiées
    Quand « administratrice des connecteurs » effectue « les stratégies comptables » du jeu « comptabilite »
    Alors la réponse a le statut 200
    Et le champ « $[0] » vaut « demonstration »
    Et le champ « $[1] » vaut « sap-btp-odata »

  Scénario: EF-56 — Le connecteur de démonstration se règle et se relit avec sa version
    Étant donné « administratrice des connecteurs » a effectué « le connecteur financier de démonstration » du jeu « comptabilite »
    Quand « administratrice des connecteurs » effectue « le connecteur financier » du jeu « comptabilite »
    Alors la réponse a le statut 200
    Et le champ « $.reglage.protocole » vaut « demonstration »
    Et l'en-tête « ETag » vaut « "1" »

  Scénario: ENF-04 — Un connecteur SAP BTP exige le nom de son secret au coffre
    Étant donné « administratrice des connecteurs » a effectué « les hôtes autorisés » du jeu « echanges »
    Quand « administratrice des connecteurs » effectue « le connecteur SAP BTP sans secret » du jeu « comptabilite »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « secret » avec le code « integration.comptable.secret-requis »

  Scénario: EF-56 — Un budget au centre de coûts sans correspondance va en quarantaine avec son motif
    Étant donné « administratrice des connecteurs » a effectué « le connecteur financier de démonstration » du jeu « comptabilite »
    Quand « administratrice des connecteurs » effectue « le chargement des budgets » du jeu « comptabilite »
    Alors la réponse a le statut 200
    Et le champ « $.compteurs.rejetees » vaut « 2 »
    Quand « administratrice des connecteurs » effectue « la quarantaine du chargement » du jeu « comptabilite »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].motif » vaut « integration.comptable.centre-couts-inconnu »
    Quand « administratrice des connecteurs » effectue « les chargements » du jeu « comptabilite »
    Alors le champ « $.elements » compte 1 élément

  Scénario: EF-56 — Un code comptable se relie à un fournisseur du tenant, un code invalide est refusé
    Quand « administratrice des connecteurs » effectue « une correspondance au code invalide » du jeu « comptabilite »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « code » avec le code « integration.comptable.code-invalide »
    Étant donné « administratrice des connecteurs » a effectué « la correspondance du fournisseur » du jeu « comptabilite »
    Quand « administratrice des connecteurs » effectue « les correspondances des fournisseurs » du jeu « comptabilite »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].code » vaut « FRN-DEMO-01 »

  Scénario: EF-56 — La boîte d'envoi comptable se consulte
    Quand « administratrice des connecteurs » effectue « la boîte d'envoi comptable » du jeu « comptabilite »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 0 élément

  Scénario: ENF-11 — Sans la permission de connecter, le réglage est refusé
    Quand « gestionnaire de contrats » effectue « le connecteur financier de démonstration » du jeu « comptabilite »
    Alors la réponse a le statut 403

  Scénario: ENF-24 — Le connecteur financier d'un autre tenant est introuvable
    Étant donné « administratrice des connecteurs » a effectué « le connecteur financier de démonstration » du jeu « comptabilite »
    Quand « administratrice des connecteurs » d'un autre tenant effectue « le connecteur financier » du jeu « comptabilite »
    Alors la réponse a le statut 404
```
