# 07 — Droits, sécurité, traçabilité et cycle de vie des renseignements

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-31 (DV-4.4 : rôles, révocation centralisée), EF-34 (journaux des accès et des modifications, immuables) ; ENF-21 (journalisation documentée) ; conservation et portabilité des données de l'organisme — socle hérité, [ADR 0007](../../../docs/adr/0007-permissions-codees-roles-configurables.md) | [`droits.json`](../resources/donnees/droits.json), [`profils.json`](../resources/donnees/profils.json) | `EtapesDroits`, `EtapesCommunes` |

**Ce que le client attend.** Chacun ne fait que ce que son profil permet, vérifié par le serveur à chaque requête, sans élévation de
privilèges ; la pilote révise, suspend et révoque les accès de façon autonome ; la consultation régionale respecte la portée de
chaque utilisateur. Toute modification de configuration est journalisée (acteur, date, objet) dans un journal intègre ; les accès
anormaux sont détectés et consignés ; les durées de conservation sont celles de l'organisme ; ses données lui sont extractibles en
tout temps.

```gherkin
# language: fr
Fonctionnalité: Droits, sécurité, traçabilité et cycle de vie des renseignements

  Contexte:
    Étant donné le tenant de référence configuré par la pilote
```

## Droits par profil, vérifiés par le serveur (EF-014 ; B.8.2, B.8.7 ; ENF-001)

Les statuts attendus découlent des permissions de chaque profil ([`profils.json`](../resources/donnees/profils.json)).

```gherkin
  Plan du Scénario: Chaque profil n'accède qu'aux opérations que son rôle permet
    Quand « <profil> » tente l'opération « <opération> »
    Alors l'opération est « <verdict> »

    Exemples:
      | profil             | opération                  | verdict   |
      | pharmacienne ATB    | consulter les écouteurs HL7 | accordée |
      | pharmacienne ATB    | consulter les patients     | accordée  |
      | pharmacienne ATB    | créer un catalogue         | refusée   |
      | pharmacienne ATB    | créer un rôle              | refusée   |
      | pharmacienne ATB    | consulter le journal       | refusée   |
      | pilote             | créer un catalogue         | accordée  |
      | pilote             | créer un rôle              | accordée  |
      | pilote             | consulter le journal       | accordée  |
      | gestionnaire       | consulter les réadmissions | accordée  |
      | gestionnaire       | consulter les patients     | refusée   |
      | microbiologiste    | consulter les patients     | accordée  |
      | microbiologiste    | créer un catalogue         | refusée   |
      | moteur d'interface | déposer un message HL7     | accordée  |
      | moteur d'interface | consulter les écouteurs HL7 | refusée  |
      | sans rôle          | consulter les écouteurs HL7 | refusée  |
```

## Attribution, révocation et portée (EF-017 ; B.8.8)

```gherkin
  Scénario: Un rôle attribué par la pilote donne ses droits, retirés à la révocation
    Étant donné la pilote crée le rôle du jeu, inscrit l'utilisateur du jeu et lui attribue ce rôle
    Quand l'utilisateur du jeu tente l'opération « consulter les écouteurs HL7 »
    Alors l'opération est « accordée »
    Quand la pilote retire l'attribution du rôle à l'utilisateur
    Et l'utilisateur du jeu tente l'opération « consulter les écouteurs HL7 »
    Alors l'opération est « refusée »

  Scénario: Un utilisateur désactivé perd ses droits
    Étant donné la pilote crée le rôle du jeu, inscrit l'utilisateur du jeu et lui attribue ce rôle
    Quand la pilote désactive l'utilisateur
    Et l'utilisateur du jeu tente l'opération « consulter les écouteurs HL7 »
    Alors l'opération est « refusée »
```

## Journalisation et détection (EF-018 ; B.8.6, B.9.1, B.9.2, B.10.13, B.10.14 ; ENF-010, ENF-028)

```gherkin
  Scénario: Une modification de configuration est journalisée dans un journal intègre
    Quand la pilote crée un catalogue
    Alors le journal de configuration consigne la création, avec son acteur, et sa chaîne est intègre

  Scénario: Des démasquages répétés au-delà du seuil ouvrent un événement de sécurité
    Étant donné la pilote fixe le seuil d'accès anormal du jeu
    Quand un même utilisateur démasque des identifiants au-delà du seuil
    Alors un événement de sécurité ouvert est consigné, l'utilisateur en cause nommé
```

## Conservation et portabilité (B.6.5, B.6.7, B.9.3, B.12.1, B.14.1 ; ENF-023, ENF-027)

```gherkin
  Scénario: Les durées de conservation sont fixées par l'organisme
    Quand la pilote fixe les durées de conservation du jeu
    Alors la réponse a le statut 204
    Et la politique de conservation présente ces durées

  Scénario: Une durée hors des bornes de la plateforme est refusée
    Quand la pilote fixe une durée de conservation hors des bornes de la plateforme
    Alors la réponse a le statut 400
    Et la réponse est refusée avec le code « retention.duree-hors-bornes »

  Scénario: L'organisme extrait toutes ses données, et la demande est consignée
    Quand la pilote demande l'export complet des données du tenant avec un motif
    Alors une archive ZIP est rendue et la demande figure au registre des exports, avec son motif
```
