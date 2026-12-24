# 19 — Portée d'organisation : un utilisateur d'un prestataire ne voit que les sites qu'il dessert

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-52 (données propres au prestataire), ENF-11 (moindre privilège), ENF-24 (isolement) — [VF-01c](../../../docs/stories/VF-01c.md), [ADR 0101](../../../docs/adr/0101-portee-d-organisation-donneur-prestataire-fournisseur.md) | [`portee-organisation.json`](../resources/donnees/portee-organisation.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le donneur d'ordre confie des sites à des prestataires. Un employé du prestataire ne doit voir
et ne doit toucher que les sites que son organisation dessert, à la date du jour, même si son rôle vaut pour tout le tenant ;
quand l'affectation se termine, il perd l'accès le jour même, sans se reconnecter. Un employé d'un fournisseur n'a aucun
site. Le donneur d'ordre est lui aussi un rattachement explicite : un utilisateur sans aucun rattachement en vigueur n'a
aucun accès (refus fermé, [ADR 0201](../../../docs/adr/0201-donneur-d-ordre-rattache-positivement-appartenance-datee.md)).

**Préparation.** Tenant neuf par scénario ; la pilote crée un camp et une cafétéria, puis inscrit un prestataire qui dessert
le camp depuis hier. La gestionnaire de contrats lit la structure (`organisation.lire` sur tout le tenant).

```gherkin
# language: fr
Fonctionnalité: Portée d'organisation

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le camp et la cafétéria » du jeu « portee-organisation »
    Et « pilote » a effectué « le prestataire qui dessert le camp » du jeu « portee-organisation »
    Et l'identifiant de « gestionnaire de contrats » est retenu sous « gestionnaire »
```

## Rattachement au donneur d'ordre

```gherkin
  Scénario: ENF-11 — Une utilisatrice du donneur d'ordre garde la portée de son rôle
    Quand « gestionnaire de contrats » effectue « la liste des sites » du jeu « portee-organisation »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 2 éléments
```

## Rattachement à un prestataire (EF-52)

```gherkin
  Scénario: EF-52 — Une employée du prestataire ne voit que le site qu'il dessert
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire au prestataire » du jeu « portee-organisation »
    Quand « gestionnaire de contrats » effectue « la liste des sites » du jeu « portee-organisation »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 1 élément
    Et le champ « $[0].code » vaut « CAMP-LAC »

  Scénario: Le rattachement se lit avec l'administration des accès
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire au prestataire » du jeu « portee-organisation »
    Quand « pilote » effectue « l'organisation de la gestionnaire » du jeu « portee-organisation »
    Alors la réponse a le statut 200
    Et le champ « $.partenaireId » vaut « ${prestataire} »

  Scénario: ENF-11 — L'accès au site cesse le jour de fin de l'affectation, sans nouvelle connexion
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire au prestataire » du jeu « portee-organisation »
    Et « pilote » a effectué « la fin de l'affectation aujourd'hui » du jeu « portee-organisation »
    Quand « gestionnaire de contrats » effectue « la liste des sites » du jeu « portee-organisation »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 0 élément

  Scénario: Rattachée de nouveau au donneur d'ordre, l'utilisatrice retrouve la portée de son rôle
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire au prestataire » du jeu « portee-organisation »
    Et « pilote » a effectué « le rattachement de la gestionnaire au donneur d'ordre » du jeu « portee-organisation »
    Quand « gestionnaire de contrats » effectue « la liste des sites » du jeu « portee-organisation »
    Alors le champ « $ » compte 2 éléments

  Scénario: ENF-11 — Détachée de tout, l'utilisatrice n'a plus aucun accès (ADR 0201)
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire au prestataire » du jeu « portee-organisation »
    Et « pilote » a effectué « le détachement de la gestionnaire » du jeu « portee-organisation »
    Quand « gestionnaire de contrats » effectue « la liste des sites » du jeu « portee-organisation »
    Alors la réponse a le statut 403
```

## Actions et administration des accès (ADR 0107)

Ici, la pilote elle-même travaille pour le prestataire : son rôle vaut sur tout le tenant, mais plus hors du camp.

```gherkin
  Scénario: EF-52 — Une action sur un site que le prestataire ne dessert pas est refusée comme introuvable
    Étant donné l'identifiant de « pilote » est retenu sous « pilote »
    Et « pilote » a effectué « le rattachement de la pilote au prestataire » du jeu « portee-organisation »
    Quand « pilote » effectue « un lieu de stockage à la cafétéria » du jeu « portee-organisation »
    Alors la réponse a le statut 404

  Scénario: L'action vaut sur le site desservi
    Étant donné l'identifiant de « pilote » est retenu sous « pilote »
    Et « pilote » a effectué « le rattachement de la pilote au prestataire » du jeu « portee-organisation »
    Quand « pilote » effectue « un lieu de stockage au camp » du jeu « portee-organisation »
    Alors la réponse a le statut 201

  Scénario: ENF-11 — Rattachée, une utilisatrice n'administre plus les accès et ne peut pas se détacher
    Étant donné l'identifiant de « pilote » est retenu sous « pilote »
    Et « pilote » a effectué « le rattachement de la pilote au prestataire » du jeu « portee-organisation »
    Quand « pilote » effectue « le détachement de la pilote » du jeu « portee-organisation »
    Alors la réponse a le statut 403
```

## Fournisseur, refus et isolement

```gherkin
  Scénario: Une employée d'un fournisseur n'a aucun site
    Étant donné « pilote » a effectué « le fournisseur Denrées du nord » du jeu « portee-organisation »
    Et « pilote » a effectué « le rattachement de la gestionnaire au fournisseur » du jeu « portee-organisation »
    Quand « gestionnaire de contrats » effectue « la liste des sites » du jeu « portee-organisation »
    Alors le champ « $ » compte 0 élément

  Scénario: Une organisation inconnue est refusée
    Quand « pilote » effectue « le rattachement de la gestionnaire à une organisation inconnue » du jeu « portee-organisation »
    Alors la réponse a le statut 404
    Et la réponse est refusée avec le code « identite.organisation.introuvable »

  Scénario: ENF-24 — Un autre tenant ne lit pas le rattachement
    Étant donné « pilote » a effectué « le rattachement de la gestionnaire au prestataire » du jeu « portee-organisation »
    Quand « pilote » d'un autre tenant effectue « l'organisation de la gestionnaire » du jeu « portee-organisation »
    Alors la réponse a le statut 404

  Scénario: Le rattachement exige l'administration des accès
    Quand « gestionnaire de contrats » effectue « le rattachement de la gestionnaire au prestataire » du jeu « portee-organisation »
    Alors la réponse a le statut 403
```
