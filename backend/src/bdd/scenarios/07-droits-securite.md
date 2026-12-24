# 07 — Droits, sécurité, traçabilité et cycle de vie des données

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| ENF-09 (droits octroyés et retirés), ENF-11 (moindre privilège, imputabilité), ENF-18 (journalisation, rétention et épuration), ENF-32 (réversibilité : export complet) — socle, [ADR 0007](../../../docs/adr/0007-permissions-codees-roles-configurables.md), [ADR 0105](../../../docs/adr/0105-categories-de-conservation-du-socle-alimentaire.md) | [`droits.json`](../resources/donnees/droits.json), [`profils.json`](../resources/donnees/profils.json) | `EtapesDroits`, `EtapesCommunes` |

**Ce que le client attend.** Chacun ne fait que ce que son rôle permet, vérifié par le serveur à chaque requête, sans élévation de
privilèges ; la pilote du donneur d'ordre révise, suspend et révoque les accès de façon autonome. Toute modification de configuration
est journalisée (acteur, date, objet) dans un journal intègre ; les durées de conservation sont celles du donneur d'ordre ; ses
données lui sont extractibles en tout temps.

```gherkin
# language: fr
Fonctionnalité: Droits, sécurité, traçabilité et cycle de vie des données

  Contexte:
    Étant donné le tenant de référence configuré par la pilote
```

## Droits par profil, vérifiés par le serveur (ENF-11)

Les statuts attendus découlent des permissions de chaque profil ([`profils.json`](../resources/donnees/profils.json)).

```gherkin
  Plan du Scénario: ENF-11 — Chaque profil n'accède qu'aux opérations que son rôle permet
    Quand « <profil> » tente l'opération « <opération> »
    Alors l'opération est « <verdict> »

    Exemples:
      | profil                    | opération            | verdict  |
      | gestionnaire de contrats  | consulter les sites  | accordée |
      | gestionnaire de contrats  | créer un site        | refusée  |
      | gestionnaire de contrats  | créer un catalogue   | refusée  |
      | gestionnaire de contrats  | créer un rôle        | refusée  |
      | gestionnaire de contrats  | consulter le journal | refusée  |
      | pilote                    | créer un site        | accordée |
      | pilote                    | créer un catalogue   | accordée |
      | pilote                    | créer un rôle        | accordée |
      | pilote                    | consulter le journal | accordée |
      | lectrice des référentiels | consulter les sites  | refusée  |
      | sans rôle                 | consulter les sites  | refusée  |
```

## Attribution et révocation (ENF-09, ENF-11)

```gherkin
  Scénario: ENF-09 — Un rôle attribué par la pilote donne ses droits, retirés à la révocation
    Étant donné la pilote crée le rôle du jeu, inscrit l'utilisateur du jeu, le rattache au donneur d'ordre et lui attribue ce rôle
    Quand l'utilisateur du jeu tente l'opération « consulter les sites »
    Alors l'opération est « accordée »
    Quand la pilote retire l'attribution du rôle à l'utilisateur
    Et l'utilisateur du jeu tente l'opération « consulter les sites »
    Alors l'opération est « refusée »

  Scénario: ENF-09 — Un utilisateur désactivé perd ses droits
    Étant donné la pilote crée le rôle du jeu, inscrit l'utilisateur du jeu, le rattache au donneur d'ordre et lui attribue ce rôle
    Quand la pilote désactive l'utilisateur
    Et l'utilisateur du jeu tente l'opération « consulter les sites »
    Alors l'opération est « refusée »

  Scénario: ENF-11 — Sans rattachement explicite à une organisation, un rôle n'ouvre aucun droit (VF-85)
    Étant donné la pilote crée le rôle du jeu, inscrit l'utilisateur du jeu sans le rattacher et lui attribue ce rôle
    Quand l'utilisateur du jeu tente l'opération « consulter les sites »
    Alors l'opération est « refusée »
    Quand la pilote rattache l'utilisateur au donneur d'ordre
    Et l'utilisateur du jeu tente l'opération « consulter les sites »
    Alors l'opération est « accordée »
    Quand la pilote met fin au rattachement de l'utilisateur
    Et l'utilisateur du jeu tente l'opération « consulter les sites »
    Alors l'opération est « refusée »
```

## Journalisation (ENF-18)

```gherkin
  Scénario: ENF-18 — Une modification de configuration est journalisée dans un journal intègre
    Quand la pilote crée un catalogue
    Alors le journal de configuration consigne la création, avec son acteur, et sa chaîne est intègre
```

## Conservation et portabilité (ENF-18, ENF-32)

```gherkin
  Scénario: ENF-18 — Les durées de conservation sont fixées par le donneur d'ordre
    Quand la pilote fixe les durées de conservation du jeu
    Alors la réponse a le statut 204
    Et la politique de conservation présente ces durées

  Scénario: ENF-18 — Une durée hors des bornes de la plateforme est refusée
    Quand la pilote fixe une durée de conservation hors des bornes de la plateforme
    Alors la réponse a le statut 400
    Et la réponse est refusée avec le code « retention.duree-hors-bornes »

  Scénario: ENF-32 — Le donneur d'ordre extrait toutes ses données, et la demande est consignée
    Quand la pilote demande l'export complet des données du tenant avec un motif
    Alors une archive ZIP est rendue et la demande figure au registre des exports, avec son motif
```
