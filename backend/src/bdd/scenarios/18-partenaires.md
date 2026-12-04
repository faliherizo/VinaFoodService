# 18 — Organisations partenaires et affectations aux sites

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-52 (données propres au prestataire, préparé), ENF-35 (aucune référence statique), ENF-24 (isolement) — [VF-01b](../../../docs/stories/VF-01b.md) | [`partenaires.json`](../resources/donnees/partenaires.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le donneur d'ordre inscrit les organisations qui travaillent pour lui : les prestataires de
services alimentaires, qu'il affecte pour une période aux sites qu'ils desservent, et les fournisseurs de denrées. Ces
affectations fonderont plus tard ce que chaque prestataire voit (VF-01c). Aucun autre donneur d'ordre ne voit ses partenaires.

**Préparation.** Tenant neuf par scénario ; la pilote crée le camp du lac et inscrit le prestataire Cuisine du lac.

```gherkin
# language: fr
Fonctionnalité: Organisations partenaires et affectations aux sites

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « le camp du lac » du jeu « partenaires »
    Et « pilote » a effectué « le prestataire Cuisine du lac » du jeu « partenaires »
```

## Inscription (EF-52)

```gherkin
  Scénario: EF-52 — Les partenaires se lisent triés par code, avec leur nature
    Étant donné « pilote » a effectué « le fournisseur Denrées du nord » du jeu « partenaires »
    Quand « gestionnaire de contrats » effectue « la liste des partenaires » du jeu « partenaires »
    Alors la réponse a le statut 200
    Et le champ « $[0].code » vaut « CUISINE-LAC »
    Et le champ « $[0].nature » vaut « PRESTATAIRE »
    Et le champ « $[1].numeroExterne » vaut « F-0042 »

  Scénario: Une nature inconnue est refusée, en nommant le champ
    Quand « pilote » effectue « le partenaire de nature inconnue » du jeu « partenaires »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « nature » avec le code « organisation.partenaire.nature-invalide »
```

## Affectations aux sites

```gherkin
  Scénario: EF-52 — Le prestataire est affecté au camp pour une période ouverte
    Étant donné « pilote » a effectué « l'affectation du prestataire au camp » du jeu « partenaires »
    Quand « gestionnaire de contrats » effectue « les affectations du prestataire » du jeu « partenaires »
    Alors la réponse a le statut 200
    Et le champ « $[0].installationId » vaut « ${site} »
    Et le champ « $[0].debut » vaut « 2030-01-01 »
    Et le champ « $[0].etat » vaut « A_VENIR »
    Et le champ « $[0].estOuverte » vaut « true »

  Scénario: Deux affectations du même prestataire au même site ne se chevauchent pas
    Étant donné « pilote » a effectué « l'affectation du prestataire au camp » du jeu « partenaires »
    Quand « pilote » effectue « une seconde affectation du prestataire au camp, chevauchante » du jeu « partenaires »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « organisation.affectation.chevauchement »

  Scénario: Un fournisseur ne dessert pas de site
    Étant donné « pilote » a effectué « le fournisseur Denrées du nord » du jeu « partenaires »
    Quand « pilote » effectue « l'affectation du fournisseur au camp » du jeu « partenaires »
    Alors la réponse a le statut 422
    Et la réponse est refusée avec le code « organisation.affectation.fournisseur »

  Scénario: Une affectation se termine une seule fois
    Étant donné « pilote » a effectué « l'affectation du prestataire au camp » du jeu « partenaires »
    Et « pilote » a effectué « la fin de l'affectation » du jeu « partenaires »
    Quand « pilote » effectue « la fin de l'affectation » du jeu « partenaires »
    Alors la réponse a le statut 422
    Et la réponse est refusée avec le code « organisation.affectation.terminee »
```

## Refus et isolement (ENF-24)

```gherkin
  Scénario: ENF-24 — Les partenaires d'un tenant sont invisibles depuis un autre
    Quand « gestionnaire de contrats » d'un autre tenant effectue « la liste des partenaires » du jeu « partenaires »
    Alors la réponse a le statut 200
    Et le champ « $ » compte 0 élément

  Scénario: ENF-24 — Les affectations d'un prestataire sont introuvables depuis un autre tenant
    Quand « gestionnaire de contrats » d'un autre tenant effectue « les affectations du prestataire » du jeu « partenaires »
    Alors la réponse a le statut 404

  Scénario: La gestionnaire de contrats n'inscrit pas de partenaire
    Quand « gestionnaire de contrats » effectue « le fournisseur Denrées du nord » du jeu « partenaires »
    Alors la réponse a le statut 403
```
