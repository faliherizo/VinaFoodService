# 50 — Échanges fournisseurs : connecteurs, hôtes autorisés, tirage des prix, journal, avis de livraison signés

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-09 (prix tenus à jour par API), EF-37 (bons transmis par API), EF-41 (avis de livraison comparés à la commande), ENF-11 (moindre privilège), ENF-24 (isolement) — [VF-28](../../../docs/stories/VF-28.md), [ADR 0157](../../../docs/adr/0157-connecteurs-fournisseurs-strategies-secrets-au-coffre-ssrf-et-envoi-differe.md), [ADR 0158](../../../docs/adr/0158-avis-de-livraison-entrants-signes-compares-et-offerts-a-la-reception.md) | [`echanges.json`](../resources/donnees/echanges.json), [`partenaires.json`](../resources/donnees/partenaires.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** L'administration relie chaque fournisseur par un connecteur qu'elle règle elle-même : protocole,
adresse sur un hôte qu'elle a autorisé (jamais un hôte quelconque), nom du secret déposé au coffre (jamais sa valeur). Les prix
se tirent à la demande ou à la cadence choisie, les bons partent au fournisseur, chaque échange est journalisé sans contenu, et
les avis de livraison n'entrent que signés par le fournisseur.

**Préparation.** Tenant neuf par scénario ; la pilote inscrit le fournisseur Denrées du nord. Le connecteur de démonstration
n'appelle aucun réseau. L'avis signé, sa comparaison à la commande et l'envoi d'un bon émis sont éprouvés par
`EchangesFournisseursControllerTest` : le secret de signature est lié à un tenant fixe et la commande envoyée se pose par le dépôt.

```gherkin
# language: fr
Fonctionnalité: Échanges fournisseurs

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le fournisseur Denrées du nord » du jeu « partenaires »

  Scénario: EF-09 — Les stratégies et les fournisseurs à relier sont publiés
    Quand « administratrice des connecteurs » effectue « les protocoles » du jeu « echanges »
    Alors la réponse a le statut 200
    Et le champ « $[0] » vaut « demonstration »
    Quand « administratrice des connecteurs » effectue « les fournisseurs connectables » du jeu « echanges »
    Alors la réponse a le statut 200
    Et le champ « $[0].code » vaut « DENREES-NORD »

  Scénario: EF-09 — Un connecteur réglé tire la liste de prix et journalise l'échange
    Étant donné « administratrice des connecteurs » a effectué « le connecteur de démonstration » du jeu « echanges »
    Quand « administratrice des connecteurs » effectue « le tirage des prix » du jeu « echanges »
    Alors la réponse a le statut 200
    Et le champ « $.type » vaut « PRIX »
    Quand « administratrice des connecteurs » effectue « le connecteur » du jeu « echanges »
    Alors la réponse a le statut 200
    Et le champ « $.reglage.frequenceHeures » vaut « 24 »
    Et l'en-tête « ETag » vaut « "1" »
    Quand « administratrice des connecteurs » effectue « le journal du fournisseur » du jeu « echanges »
    Alors le champ « $.elements » compte 1 élément

  Scénario: EF-09 — Un connecteur ne vise qu'un hôte autorisé par le tenant
    Quand « administratrice des connecteurs » effectue « le connecteur REST hors des hôtes autorisés » du jeu « echanges »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « adresse » avec le code « integration.echanges.hote-non-autorise »
    Étant donné « administratrice des connecteurs » a effectué « les hôtes autorisés » du jeu « echanges »
    Quand « administratrice des connecteurs » effectue « le connecteur REST vers un hôte autorisé » du jeu « echanges »
    Alors la réponse a le statut 200
    Et le champ « $.reglage.secret » vaut « fournisseur-essai »

  Scénario: EF-37 — L'état des envois de bons se consulte, filtré par un état connu
    Quand « administratrice des connecteurs » effectue « les envois de bons » du jeu « echanges »
    Alors la réponse a le statut 200
    Quand « administratrice des connecteurs » effectue « les envois de bons d'un état inconnu » du jeu « echanges »
    Alors la réponse a le statut 400

  Scénario: EF-41 — Un avis de livraison non signé est refusé
    Étant donné « administratrice des connecteurs » a effectué « le connecteur de démonstration » du jeu « echanges »
    Quand « sans jeton » effectue « un avis de livraison non signé » du jeu « echanges »
    Alors la réponse a le statut 401
    Et le champ « $.code » vaut « integration.echanges.avis-non-authentifie »
    Quand « administratrice des connecteurs » effectue « les avis de livraison » du jeu « echanges »
    Alors le champ « $.elements » compte 0 élément

  Scénario: ENF-11 — Sans la permission de connecter, le réglage est refusé
    Quand « gestionnaire de contrats » effectue « le connecteur de démonstration » du jeu « echanges »
    Alors la réponse a le statut 403

  Scénario: ENF-24 — Le connecteur d'un autre tenant est introuvable
    Étant donné « administratrice des connecteurs » a effectué « le connecteur de démonstration » du jeu « echanges »
    Quand « administratrice des connecteurs » d'un autre tenant effectue « le connecteur » du jeu « echanges »
    Alors la réponse a le statut 404
```
