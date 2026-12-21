# 08 — Configuration du tenant et isolation multi-tenant

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| ENF-05 (configuration plutôt que développement), ENF-24 (isolation entre les clients), ENF-34 (multi-tenant), ENF-35 (aucune référence figée) ; aide en ligne propre au tenant — socle, ADR [0004](../../../docs/adr/0004-multi-locataire-base-partagee-rls.md), [0005](../../../docs/adr/0005-configuration-dynamique-par-catalogues.md), [0011](../../../docs/adr/0011-portee-plateforme-et-registre-des-tenants.md) | [`configuration.json`](../resources/donnees/configuration.json) | `EtapesConfiguration`, `EtapesCommunes` |

**Ce que le client attend.** La plateforme sert plusieurs donneurs d'ordre sans qu'aucun ne voie les données d'un autre ; le tenant
est déterminé par le serveur, jamais par le client ; un même utilisateur peut appartenir à deux organisations, chacune avec ses
droits. Le donneur d'ordre administre seul sa configuration : catalogues et correspondances avec les codes de ses fournisseurs,
consignes ajoutées à l'aide. La console de l'éditeur est séparée et n'a aucun accès aux données des tenants.

```gherkin
# language: fr
Fonctionnalité: Configuration du tenant et isolation multi-tenant

  Contexte:
    Étant donné le tenant de référence configuré par la pilote
```

## Isolation et résolution du tenant (ENF-24, ENF-34)

```gherkin
  Scénario: ENF-24 — Un site est introuvable depuis un autre tenant, même pour un utilisateur des deux
    Étant donné la gestionnaire de contrats lit un site du tenant de référence
    Quand la même gestionnaire, affectée aussi à un autre tenant, ouvre ce site avec son jeton de cet autre tenant
    Alors la réponse a le statut 404

  Scénario: ENF-34 — Un utilisateur de deux tenants ne voit dans chacun que ses données
    Quand la même gestionnaire consulte les sites depuis l'autre tenant
    Alors elle ne voit aucun site du premier tenant

  Scénario: ENF-24 — Un tenant jamais inscrit au registre est refusé
    Quand une gestionnaire d'un tenant jamais inscrit consulte les sites
    Alors la réponse a le statut 401

  Scénario: ENF-34 — L'opératrice de la plateforme gère le registre des tenants
    Quand l'opératrice de la plateforme consulte le registre des tenants
    Alors la réponse a le statut 200

  Scénario: ENF-24 — La console de la plateforme n'a aucun accès aux données des tenants
    Quand l'opératrice de la plateforme tente de consulter les sites d'un tenant
    Alors l'accès lui est refusé
```

## Référentiels et correspondances du donneur d'ordre (ENF-05, ENF-35 ; ADR 0005)

```gherkin
  Scénario: ENF-35 — Un code fournisseur n'a qu'une correspondance en vigueur, remplaçable à une date
    Étant donné la pilote crée le catalogue du jeu, sa valeur et la correspondance du code source
    Quand la pilote crée une seconde correspondance pour le même code source
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « referentiel.correspondance.collision »
    Quand la pilote remplace la correspondance par une nouvelle valeur à la date du jeu
    Alors la réponse a le statut 201
```

## Aide du donneur d'ordre

```gherkin
  Scénario: ENF-05 — Une consigne du donneur d'ordre complète l'aide d'un écran, pour ce tenant seulement
    Quand la pilote ajoute la consigne du jeu à l'aide de l'écran du jeu
    Alors « gestionnaire de contrats » lit cette consigne dans l'aide de l'écran
    Et un autre tenant n'a aucune consigne pour cet écran
```
