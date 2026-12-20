# 63 — Profil OData du connecteur comptable : noms distants, filtre incrémental, envoi du secret

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-56 (échanges avec le système comptable), ENF-04 (interface normalisée, paramétrable sans livraison), ENF-11 (moindre privilège), ENF-24 (isolement) — [VF-47](../../../docs/stories/VF-47.md), [ADR 0175](../../../docs/adr/0175-profil-odata-parametrable-du-connecteur-comptable.md) | [`profil-odata.json`](../resources/donnees/profil-odata.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** La plateforme d'intégration du client nomme ses services et ses champs à sa façon (extension CAP,
vue CDS) ; leur spécification n'est pas connue (Q-06). L'administration règle ces noms elle-même, sans livraison : un nom est un
identifiant OData simple, deux champs d'une même collection ne partagent pas leur nom, et chaque remplacement se fait sur la
version lue.

**Préparation.** Tenant neuf par scénario. Aucun connecteur n'appelle le réseau ici : la lecture et l'écriture sous les noms du
profil, l'envoi du secret dans le corps et la vérification des collections dans `$metadata` sont éprouvés par
`ConnecteurSapBtpAdaptateurTest`, contre le serveur simulé.

```gherkin
# language: fr
Fonctionnalité: Profil OData du connecteur comptable

  Contexte:
    Étant donné un tenant inscrit

  Scénario: EF-56 — Le profil par défaut reprend les hypothèses du connecteur SAP BTP
    Quand « administratrice des connecteurs » effectue « le profil OData » du jeu « profil-odata »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "0" »
    Et le champ « $.collections.BUDGETS » vaut « Budgets »
    Et le champ « $.filtreIncremental » vaut « LastChangeDateTime »
    Et le champ « $.envoiSecret » vaut « BASIC »

  Scénario: ENF-04 — Le profil se renomme sans livraison et se relit avec sa version
    Étant donné « administratrice des connecteurs » a effectué « le profil OData renommé » du jeu « profil-odata »
    Quand « administratrice des connecteurs » effectue « le profil OData » du jeu « profil-odata »
    Alors la réponse a le statut 200
    Et l'en-tête « ETag » vaut « "1" »
    Et le champ « $.collections.BUDGETS » vaut « ZBudgetsCds »
    Et le champ « $.champs.CENTRE_COUTS » vaut « KOSTL »
    Et le champ « $.envoiSecret » vaut « CORPS »

  Scénario: ENF-04 — Un nom qui n'est pas un identifiant OData est refusé et nomme le champ
    Quand « administratrice des connecteurs » effectue « un profil OData au nom invalide » du jeu « profil-odata »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « collections.BUDGETS » avec le code « integration.profil.nom-invalide »

  Scénario: ENF-04 — Deux champs d'une même collection ne partagent pas leur nom
    Quand « administratrice des connecteurs » effectue « un profil OData au champ en double » du jeu « profil-odata »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « champs.NATURE » avec le code « integration.profil.champ-en-double »

  Scénario: EF-56 — Le second remplacement sur la même version est refusé
    Étant donné « administratrice des connecteurs » a effectué « le profil OData renommé » du jeu « profil-odata »
    Quand « administratrice des connecteurs » effectue « le profil OData renommé sur une version dépassée » du jeu « profil-odata »
    Alors la réponse a le statut 409

  Scénario: ENF-11 — Sans la permission de connecter, le profil ne se lit ni ne se remplace
    Quand « administratrice de la reprise » effectue « le profil OData » du jeu « profil-odata »
    Alors la réponse a le statut 403
    Quand « administratrice de la reprise » effectue « le profil OData renommé » du jeu « profil-odata »
    Alors la réponse a le statut 403

  Scénario: ENF-24 — Le profil d'un autre tenant n'est pas servi
    Étant donné « administratrice des connecteurs » a effectué « le profil OData renommé » du jeu « profil-odata »
    Quand « administratrice des connecteurs » d'un autre tenant effectue « le profil OData » du jeu « profil-odata »
    Alors la réponse a le statut 200
    Et le champ « $.collections.BUDGETS » vaut « Budgets »
    Et le champ « $.version » vaut « 0 »
```
