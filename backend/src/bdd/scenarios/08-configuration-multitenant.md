# 08 — Configuration du tenant et isolation multi-tenant

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-02 (DV-2.1 : terminologie et catalogues de l'organisme), EF-21 (DV-2.20 : correspondances des codes des systèmes sources), EF-31 (rôles, tableau de bord par rôle) ; ENF-26 (aide en ligne) ; isolation des organismes — socle hérité, ADR [0004](../../../docs/adr/0004-multi-locataire-base-partagee-rls.md), [0005](../../../docs/adr/0005-configuration-dynamique-par-catalogues.md), [0011](../../../docs/adr/0011-portee-plateforme-et-registre-des-tenants.md) | [`configuration.json`](../resources/donnees/configuration.json) | `EtapesConfiguration`, `EtapesCommunes` |

**Ce que le client attend.** La plateforme sert plusieurs organisations sans qu'aucune ne voie les données d'une autre ; le tenant
est déterminé par le serveur, jamais par le client ; un même utilisateur peut appartenir à deux organisations, chacune avec ses
droits. L'organisme administre seul sa configuration : catalogues et correspondances avec les codes des systèmes sources, tableau
de bord selon les rôles, consignes ajoutées à l'aide. La console de l'éditeur est séparée et n'a aucun accès clinique.

```gherkin
# language: fr
Fonctionnalité: Configuration du tenant et isolation multi-tenant

  Contexte:
    Étant donné le tenant de référence configuré par la pilote
```

## Isolation et résolution du tenant (EFT-001, EFT-002, EFT-006, EFT-008)

```gherkin
  Scénario: La fiche d'un patient est introuvable depuis un autre tenant, même pour un utilisateur des deux
    Étant donné la conseillère crée la fiche d'un patient
    Quand la même conseillère, affectée aussi à un autre tenant, ouvre la fiche avec son jeton de cet autre tenant
    Alors la réponse a le statut 404

  Scénario: Un utilisateur de deux tenants ne voit dans chacun que ses données
    Quand la même conseillère consulte les installations depuis l'autre tenant
    Alors elle ne voit aucune installation du premier tenant

  Scénario: Un tenant jamais inscrit au registre est refusé
    Quand une conseillère d'un tenant jamais inscrit consulte les écouteurs HL7
    Alors la réponse a le statut 401

  Scénario: L'opératrice de la plateforme gère le registre des tenants
    Quand l'opératrice de la plateforme consulte le registre des tenants
    Alors la réponse a le statut 200

  Scénario: La console de la plateforme n'a aucun accès clinique
    Quand l'opératrice de la plateforme tente de consulter les écouteurs HL7
    Alors l'accès lui est refusé
```

## Pratiques uniformisées et autonomie de la pilote (EF-016 ; B.1.12, B.7.6 ; EFT-003)

```gherkin
  Scénario: Un code source n'a qu'une correspondance en vigueur, remplaçable à une date
    Étant donné la pilote crée le catalogue du jeu, sa valeur et la correspondance du code source
    Quand la pilote crée une seconde correspondance pour le même code source
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « referentiel.correspondance.collision »
    Quand la pilote remplace la correspondance par une nouvelle valeur à la date du jeu
    Alors la réponse a le statut 201
```

## Vues par rôle et aide de l'organisation (EF-022 ; B.1.11, B.1.16)

```gherkin
  Scénario: Le tableau de bord composé par le tenant s'affiche dans l'ordre choisi
    Quand la pilote compose le tableau de bord du tenant avec les indicateurs du jeu
    Alors la réponse a le statut 204
    Et la session de « pharmacienne ATB » présente ces indicateurs, dans l'ordre choisi par le tenant

  Scénario: Une consigne de l'organisation complète l'aide d'un écran, pour ce tenant seulement
    Quand la pilote ajoute la consigne du jeu à l'aide de l'écran du jeu
    Alors « pharmacienne ATB » lit cette consigne dans l'aide de l'écran
    Et un autre tenant n'a aucune consigne pour cet écran
```
