# 59 — Avis au résident par courriel consenti, par demande de traiteur

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-57 (service de traiteur : le résident suit ses demandes), ENF-12 (vie privée : consentement, minimisation, effacement), ENF-11 (moindre privilège) — [VF-43](../../../docs/stories/VF-43.md), [ADR 0171](../../../docs/adr/0171-avis-au-resident-courriel-consenti-par-demande.md) | [`traiteur.json`](../resources/donnees/traiteur.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend (hypothèse Q-30).** Le résident peut être avisé par courriel quand le chef décide de sa demande de
traiteur, sans attendre de se connecter. Le canal est une donnée du tenant, désactivée par défaut. Le résident donne une adresse
facultative, avec son consentement explicite, demande par demande ; il peut la retirer tant que la demande est en cours. L'avis ne
dit que « votre demande a changé, voyez Mes demandes » : ni objet, ni motif. L'adresse n'est montrée qu'au résident ; le chef ne
sait que si un avis partira. Elle est effacée dès que la demande est terminée.

**Préparation.** Tenant neuf par scénario ; le camp et les types de service de traiteur désignés.

```gherkin
# language: fr
Fonctionnalité: Avis au résident par courriel consenti

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « pilote » a effectué « les types de service de traiteur désignés » du jeu « traiteur »
```

## Le canal est une donnée du tenant, désactivé par défaut

```gherkin
  Scénario: ENF-12 — Tant que le tenant n'offre pas l'avis par courriel, aucune adresse n'est recueillie
    Quand « résidente » effectue « la demande d'un buffet avec avis par courriel consenti » du jeu « traiteur »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « courrielAvis » avec le code « traiteur.avis.canal-inactif »

  Scénario: ENF-12 — L'administration active l'avis sur la version lue
    Étant donné « pilote » a effectué « l'avis au résident par courriel activé sur la version lue » du jeu « traiteur »
    Quand « pilote » effectue « les paramètres du traiteur » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.avisCourrielResident » vaut « true »
    Quand « résidente » effectue « les références du traiteur » du jeu « traiteur »
    Alors le champ « $.avisCourrielResident » vaut « true »
```

## Consentement, minimisation et avis

```gherkin
  Scénario: ENF-12 — Une adresse sans consentement explicite est refusée sur la case
    Étant donné « pilote » a effectué « l'avis au résident par courriel activé sur la version lue » du jeu « traiteur »
    Quand « résidente » effectue « la demande d'un buffet avec avis par courriel sans consentement » du jeu « traiteur »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « consentementAvis » avec le code « traiteur.avis.consentement-requis »

  Scénario: ENF-12 — Le résident voit son adresse ; le chef sait seulement qu'un avis partira
    Étant donné « pilote » a effectué « l'avis au résident par courriel activé sur la version lue » du jeu « traiteur »
    Et « résidente » a effectué « la demande d'un buffet avec avis par courriel consenti » du jeu « traiteur »
    Quand « résidente » effectue « mes demandes » du jeu « traiteur »
    Alors le champ « $.elements[0].courrielAvis » vaut « residente@exemple.test »
    Quand « chef de cuisine » effectue « la demande » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.avisCourriel » vaut « true »
    Et la réponse ne contient pas « residente@exemple.test »

  Scénario: EF-57 — Le refus du chef avise le résident, puis l'adresse est effacée
    Étant donné « pilote » a effectué « l'avis au résident par courriel activé sur la version lue » du jeu « traiteur »
    Et « résidente » a effectué « la demande d'un buffet avec avis par courriel consenti » du jeu « traiteur »
    Et « chef de cuisine » a effectué « le refus motivé » du jeu « traiteur »
    Quand « pilote » effectue « les avis envoyés » du jeu « traiteur »
    Alors le champ « $.elements[0].type » vaut « DEMANDE_TRAITEUR »
    Et le champ « $.elements[0].destinataire » vaut « residente@exemple.test »
    Et la réponse ne contient pas « Cuisine fermée »
    Quand « résidente » effectue « mes demandes » du jeu « traiteur »
    Alors le champ « $.elements[0].etat » vaut « REFUSEE »
    Et la réponse ne contient pas « residente@exemple.test »
```

## Retrait de l'adresse

```gherkin
  Scénario: ENF-12 — Le résident retire son adresse : plus aucun avis ne part
    Étant donné « pilote » a effectué « l'avis au résident par courriel activé sur la version lue » du jeu « traiteur »
    Et « résidente » a effectué « la demande d'un buffet avec avis par courriel consenti » du jeu « traiteur »
    Quand « résidente » effectue « le retrait de l'adresse d'avis » du jeu « traiteur »
    Alors la réponse a le statut 204
    Et « chef de cuisine » a effectué « le refus motivé » du jeu « traiteur »
    Quand « pilote » effectue « les avis envoyés » du jeu « traiteur »
    Alors la réponse ne contient pas « DEMANDE_TRAITEUR »

  Scénario: ENF-11 — Un autre résident ne retire pas l'adresse d'une demande qui n'est pas la sienne
    Étant donné « pilote » a effectué « l'avis au résident par courriel activé sur la version lue » du jeu « traiteur »
    Et « résidente » a effectué « la demande d'un buffet avec avis par courriel consenti » du jeu « traiteur »
    Quand « voisine de la résidente » effectue « le retrait de l'adresse d'avis » du jeu « traiteur »
    Alors la réponse a le statut 404
```
