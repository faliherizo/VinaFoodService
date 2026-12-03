# 14 — Authentification : connexion locale ou par l'annuaire, mot de passe, second facteur hors réseau

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| ENF-08 (authentification, comptes, sessions), ENF-09 (droits des groupes octroyés et retirés), ENF-10 (second facteur des fonctions administratives) — socle repris de VinaMedic ; ADR [0039](../../../docs/adr/0039-session-locale-signee-par-la-plateforme.md), [0044](../../../docs/adr/0044-connexion-locale-nat-duree-absolue-garde-demarrage.md), [0058](../../../docs/adr/0058-durcissement-annuaire-avant-production.md) | [`connexion.json`](../resources/donnees/connexion.json) | `EtapesConnexion`, `EtapesCommunes` |

**Ce que le client attend.** Chaque personne ouvre une session soit par un compte local de l'organisme, soit par l'Active
Directory en LDAPS (ENF-08) ; ses droits sont ceux des rôles rattachés à ses groupes, et la retirer d'un groupe AD les lui retire
(ENF-09) ; le mot de passe local suit une politique et se réinitialise en libre-service (ENF-08) ; hors du réseau de l'organisme, un
second facteur est exigé (ENF-10). Un refus ne révèle jamais lequel de l'organisation, du compte ou du mot de passe est faux.

**Préparation.** Tenant neuf par scénario. Le compte et son rôle sont posés en base (l'inscription d'un utilisateur vient de
l'annuaire de l'organisme) ; le mode local, les plages internes, l'annuaire et ses groupes sont réglés par l'API d'administration
des accès. L'Active Directory est la doublure `AuthentificationAnnuaireFactice` (le LDAPS réel est éprouvé par
`AuthentificationAnnuaireLdapsTest`). MockMvc présente l'adresse 127.0.0.1, interne tant que la plage du jeu est déclarée.

```gherkin
# language: fr
Fonctionnalité: Authentification locale ou par l'annuaire, politique de mot de passe et second facteur

  Contexte:
    Étant donné un tenant inscrit
```

## Connexion locale (ENF-08)

```gherkin
  Scénario: ENF-08 — une session locale porte les droits du rôle, résolus par le serveur
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Et son mot de passe défini par le lien reçu
    Et elle a ouvert une session locale
    Quand sa session consulte les rôles de l'organisme
    Alors la réponse a le statut 200

  Scénario: ENF-08 — une session locale ne dépasse pas les droits de son rôle
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Et son mot de passe défini par le lien reçu
    Et elle a ouvert une session locale
    Quand sa session crée un rôle
    Alors la réponse a le statut 403

  Plan du Scénario: ENF-08 — un refus de connexion est le même quelle qu'en soit la cause
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Et son mot de passe défini par le lien reçu
    Quand elle ouvre une session locale avec « <cas> »
    Alors la réponse a le statut 401
    Et le champ « $.code » vaut « identite.connexion.refusee »

    Exemples:
      | cas                       |
      | un mauvais mot de passe   |
      | un identifiant inconnu    |
      | une organisation inconnue |

  Scénario: ENF-08 — un compte local est refusé quand l'organisme coupe le mode local
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Et son mot de passe défini par le lien reçu
    Et la connexion locale désactivée par l'administrateur des accès
    Quand elle ouvre une session locale avec « son mot de passe »
    Alors la réponse a le statut 401
    Et le champ « $.code » vaut « identite.connexion.refusee »

  Scénario: ENF-08 — après une série d'échecs, même le bon mot de passe attend la fin du délai
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Et son mot de passe défini par le lien reçu
    Et 12 échecs de connexion déjà consignés pour son compte
    Et elle ouvre une session locale avec « un mauvais mot de passe »
    Quand elle ouvre une session locale avec « son mot de passe »
    Alors la réponse a le statut 401
    Et le champ « $.code » vaut « identite.connexion.refusee »

  Scénario: ENF-08 — la déconnexion ferme la session côté serveur
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Et son mot de passe défini par le lien reçu
    Et elle a ouvert une session locale
    Et elle se déconnecte
    Quand sa session consulte les rôles de l'organisme
    Alors la réponse a le statut 401

  Scénario: ENF-08 — au-delà du quota de l'organisation, les demandes sont différées
    Quand la politique de mot de passe de l'organisation est demandée au-delà du quota par minute
    Alors la réponse a le statut 429
    Et le champ « $.code » vaut « identite.connexion.debit-depasse »
    Et l'en-tête « Retry-After » annonce un délai d'au plus 60 secondes
```

## Politique de mot de passe et réinitialisation en libre-service (ENF-08)

```gherkin
  Scénario: ENF-08 — un mot de passe faible est refusé, chaque règle non respectée nommée
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Quand elle définit le mot de passe « faible » par un lien valide
    Alors la réponse a le statut 400
    Et chaque règle non respectée est nommée sur le champ « motDePasse »

  Scénario: ENF-08 — la demande de lien répond de même pour un compte inconnu, sans rien émettre
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Quand un lien de réinitialisation est demandé pour « un identifiant inconnu »
    Alors la réponse a le statut 202
    Et 0 lien de réinitialisation est émis pour l'organisme

  Scénario: ENF-08 — un compte réel reçoit un lien de réinitialisation
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Quand un lien de réinitialisation est demandé pour « son compte »
    Alors la réponse a le statut 202
    Et 1 lien de réinitialisation est émis pour l'organisme

  Scénario: ENF-08 — un lien ne sert qu'une fois
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Et son mot de passe défini par le lien reçu
    Quand elle emploie à nouveau le lien déjà utilisé
    Alors la réponse a le statut 422
    Et le champ « $.code » vaut « identite.reinitialisation.lien-invalide »

  Scénario: ENF-08 — un lien expiré est refusé
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Quand elle emploie un lien expiré
    Alors la réponse a le statut 422
    Et le champ « $.code » vaut « identite.reinitialisation.lien-invalide »

  Scénario: ENF-08 — changer de mot de passe ferme les sessions ouvertes
    Étant donné une personne au compte local, depuis le réseau de l'organisme
    Et son mot de passe défini par le lien reçu
    Et elle a ouvert une session locale
    Et elle définit le mot de passe « nouveau » par un lien valide
    Quand sa session consulte les rôles de l'organisme
    Alors la réponse a le statut 401
```

## Annuaire de l'organisme et révocation par groupe (ENF-08, ENF-09)

```gherkin
  Scénario: ENF-08 — l'organisme annonce ses modes de connexion
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Quand les modes de connexion de « son organisme » sont demandés
    Alors la réponse a le statut 200
    Et le champ « $.annuaire » vaut « true »
    Et le champ « $.locale » vaut « false »

  Scénario: ENF-08 — une organisation inconnue reçoit la même réponse qu'un organisme sans annuaire
    Quand les modes de connexion de « une organisation inconnue » sont demandés
    Alors la réponse a le statut 200
    Et le champ « $.annuaire » vaut « false »
    Et le champ « $.locale » vaut « true »

  Scénario: ENF-09 — une session ouverte par l'annuaire porte les droits du rôle rattaché au groupe
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Et elle ouvre une session par l'annuaire avec « son mot de passe »
    Quand sa session consulte les rôles de l'organisme
    Alors la réponse a le statut 200

  Scénario: ENF-09 — retirée du groupe dans l'Active Directory, la personne perd l'accès à la connexion suivante
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Et le groupe lui est retiré dans l'Active Directory
    Quand elle ouvre une session par l'annuaire avec « son mot de passe »
    Alors la réponse a le statut 401
    Et le champ « $.code » vaut « identite.connexion.refusee »

  Scénario: ENF-08 — un mauvais mot de passe de l'annuaire reçoit le refus unique
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Quand elle ouvre une session par l'annuaire avec « un mauvais mot de passe »
    Alors la réponse a le statut 401
    Et le champ « $.code » vaut « identite.connexion.refusee »

  Scénario: ENF-08 — un annuaire injoignable n'est pas un échec de la personne
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Et l'annuaire de l'organisme est injoignable
    Quand elle ouvre une session par l'annuaire avec « son mot de passe »
    Alors la réponse a le statut 503
    Et le champ « $.code » vaut « identite.annuaire.indisponible »
    Et l'en-tête « Retry-After » vaut « 30 »

  Scénario: ENF-08 — un annuaire en LDAP non chiffré est refusé à la saisie
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Quand l'administrateur des accès désigne un annuaire à l'adresse non chiffrée
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « url » avec le code « identite.annuaire.url-non-chiffree »
```

## Second facteur hors du réseau de l'organisme (ENF-10)

```gherkin
  Scénario: ENF-10 — hors réseau, sans second facteur enrôlé, aucune session n'est ouverte
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Et l'organisme ne déclare aucune plage interne
    Quand elle ouvre une session par l'annuaire avec « son mot de passe »
    Alors la réponse a le statut 403
    Et le champ « $.code » vaut « identite.second-facteur.enrolement-requis »

  Scénario: ENF-10 — hors réseau, le mot de passe juste ne suffit pas : un second facteur est demandé
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Et elle a enrôlé son second facteur depuis le réseau de l'organisme
    Et l'organisme ne déclare aucune plage interne
    Quand elle ouvre une session par l'annuaire avec « son mot de passe »
    Alors un second facteur lui est demandé

  Scénario: ENF-10 — un code de secours ouvre la session hors réseau
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Et elle a enrôlé son second facteur depuis le réseau de l'organisme
    Et l'organisme ne déclare aucune plage interne
    Et elle ouvre une session par l'annuaire avec « son mot de passe »
    Quand elle répond au défi avec « un code de secours »
    Alors la réponse a le statut 201

  Scénario: ENF-10 — un code faux est refusé
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Et elle a enrôlé son second facteur depuis le réseau de l'organisme
    Et l'organisme ne déclare aucune plage interne
    Et elle ouvre une session par l'annuaire avec « son mot de passe »
    Quand elle répond au défi avec « un code faux »
    Alors la réponse a le statut 401
    Et le champ « $.code » vaut « identite.second-facteur.code-invalide »
```

## Ressaisie du mot de passe limitée et comptée (ENF-10, ENF-08)

```gherkin
  Scénario: ENF-10 — une session ouverte n'éprouve pas le mot de passe sans limite : les ressaisies sont bornées
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Et elle ouvre une session par l'annuaire avec « son mot de passe »
    Quand elle ressaisit un mauvais mot de passe 11 fois pour enrôler son second facteur
    Alors la réponse a le statut 429
    Et le champ « $.code » vaut « identite.reauthentification.debit-depasse »

  Scénario: ENF-08 — une ressaisie fausse compte comme un échec de connexion : le délai progressif s'applique
    Étant donné une personne de l'Active Directory, membre d'un groupe rattaché à un rôle de lecture
    Et elle ouvre une session par l'annuaire avec « son mot de passe »
    Et elle ressaisit un mauvais mot de passe 5 fois pour enrôler son second facteur
    Quand elle ouvre une session par l'annuaire avec « son mot de passe »
    Alors la réponse a le statut 401
    Et le champ « $.code » vaut « identite.connexion.refusee »
```
