# 33 — Inventaire : théorique, ajustements motivés, prises d'inventaire, valeur et bilan

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-31 (valeur des stocks par site), EF-32 (prises d'inventaire périodiques, écarts, ajustements motivés), EF-33 (inventaire théorique et journal des mouvements), EF-35 (quantités entrées et utilisées, avec leur valeur) — [VF-11](../../../docs/stories/VF-11.md) | [`inventaire.json`](../resources/donnees/inventaire.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json) | `EtapesInventaire`, `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Le chef de cuisine connaît à tout moment ce qu'il devrait avoir en stock à son site, et ce que ce
stock vaut. Chaque entrée, sortie ou correction est un mouvement du journal ; une correction ne réécrit jamais le passé : c'est un
ajustement de plus, motivé. Périodiquement, l'équipe compte le stock ; un compte qui s'écarte trop du théorique doit être confirmé
avant de terminer la prise, et les écarts deviennent des ajustements.

**Préparation.** Tenant neuf par scénario ; le camp ; la poitrine de poulet (unité principale kg, caisse de 18 kg) ; motif
« Bris » et périodicité « Hebdomadaire » désignés ; une réception de 36 kg à 5,00 $ le kg (valeur 180,00 $), enregistrée par le
point d'entrée applicatif qu'appellera l'abonné aux réceptions (VF-09).

```gherkin
# language: fr
Fonctionnalité: Inventaire des sites

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « conseillère en alimentation » a effectué « la conversion de la caisse » du jeu « catalogue »
    Et « pilote » a effectué « les catalogues de l'inventaire désignés » du jeu « inventaire »
    Et la réception de « 36 kg » de « poulet » à « 5.00 » $ l'unité au « camp »
```

## Inventaire théorique et valeur (EF-31, EF-33)

```gherkin
  Scénario: EF-33 — L'inventaire théorique est la somme des mouvements du site
    Quand « chef de cuisine » effectue « l'inventaire du camp » du jeu « inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].nom » vaut « Poitrine de poulet désossée »
    Et le champ « $.elements[0].theorique » vaut « 36.0 »
    Et le champ « $.elements[0].valeur » vaut « 180.0 »

  Scénario: EF-31 — La valeur du stock est donnée par site
    Quand « chef de cuisine » effectue « la valeur des sites » du jeu « inventaire »
    Alors la réponse a le statut 200
    Et le champ « $[0].code » vaut « CAMP-NORD »
    Et le champ « $[0].valeur » vaut « 180.0 »

  Scénario: EF-33 — L'inventaire d'un autre tenant reste invisible
    Quand « chef de cuisine » d'un autre tenant effectue « l'inventaire du camp » du jeu « inventaire »
    Alors la réponse a le statut 404
```

## Ajustement motivé (EF-32, EF-33)

```gherkin
  Scénario: EF-33 — Un ajustement s'ajoute au journal, dans l'unité saisie, au coût moyen
    Étant donné « chef de cuisine » a effectué « l'ajustement pour bris d'une demi-caisse » du jeu « inventaire »
    Quand « chef de cuisine » effectue « le journal du camp » du jeu « inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.total » vaut « 2 »
    Et le champ « $.elements[0].nature » vaut « AJUSTEMENT »
    Et le champ « $.elements[0].quantite » vaut « -9.0 »
    Et le champ « $.elements[0].valeur » vaut « -45.0 »
    Et le champ « $.elements[0].commentaire » vaut « Caisse échappée au déchargement »
    Et le champ « $.elements[1].nature » vaut « ENTREE »

  Scénario: EF-32 — Un ajustement sans motif est refusé
    Quand « chef de cuisine » effectue « un ajustement sans motif » du jeu « inventaire »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « motifId » avec le code « inventaire.motif.inconnu »
```

## Prise d'inventaire (EF-32)

```gherkin
  Scénario: EF-32 — Un écart hors seuil reste à confirmer et bloque la terminaison
    Étant donné « chef de cuisine » a effectué « une prise hebdomadaire au camp » du jeu « inventaire »
    Et « chef de cuisine » a effectué « le compte d'une caisse de poulet » du jeu « inventaire »
    Quand « chef de cuisine » effectue « la terminaison de la prise » du jeu « inventaire »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « inventaire.prise.ecarts-a-confirmer »

  Scénario: EF-32 — La prise terminée transforme l'écart confirmé en ajustement du journal
    Étant donné « chef de cuisine » a effectué « une prise hebdomadaire au camp » du jeu « inventaire »
    Et « chef de cuisine » a effectué « le compte confirmé de 30 kg de poulet » du jeu « inventaire »
    Et « chef de cuisine » a effectué « la terminaison de la prise » du jeu « inventaire »
    Quand « chef de cuisine » effectue « le journal du camp » du jeu « inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].nature » vaut « AJUSTEMENT »
    Et le champ « $.elements[0].quantite » vaut « -6.0 »
    Et le champ « $.elements[0].origine.type » vaut « PRISE »

  Scénario: EF-32 — Le seuil d'écart est un paramètre du tenant
    Étant donné « pilote » a effectué « le seuil d'écart à 60 % » du jeu « inventaire »
    Et « chef de cuisine » a effectué « une prise hebdomadaire au camp » du jeu « inventaire »
    Quand « chef de cuisine » effectue « le compte d'une caisse de poulet » du jeu « inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.aConfirmer » vaut « false »
```

## Bilan d'une période (EF-35)

```gherkin
  Scénario: EF-35 — Le bilan donne les quantités entrées et utilisées, avec leur valeur
    Étant donné « chef de cuisine » a effectué « l'ajustement pour bris d'une demi-caisse » du jeu « inventaire »
    Quand « chef de cuisine » effectue « le bilan du camp » du jeu « inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].entrees.quantite » vaut « 36.0 »
    Et le champ « $.elements[0].entrees.valeur » vaut « 180.0 »
    Et le champ « $.elements[0].corrections.quantite » vaut « -9.0 »
```
