# 44 — Service de traiteur : demande du résident, examen, service et sortie d'inventaire

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-57 (service de traiteur : demande du résident, examen par le chef, production et sortie d'inventaire) — [VF-30](../../../docs/stories/VF-30.md) | [`traiteur.json`](../resources/donnees/traiteur.json), [`recettes.json`](../resources/donnees/recettes.json), [`prix-contrats.json`](../resources/donnees/prix-contrats.json), [`catalogue.json`](../resources/donnees/catalogue.json), [`inventaire.json`](../resources/donnees/inventaire.json) | `EtapesRequetes`, `EtapesCommunes` |

**Ce que le client attend.** Un résident demande un service de traiteur (type de service que le tenant désigne, date, heure,
nombre de personnes, lieu, restrictions alimentaires) au moins le délai minimal fixé par le tenant avant le service, et suit ses
demandes. Le chef de cuisine les examine : il accepte en proposant les mets et denrées servis — le coût estimé vient du coût de
revient publié et n'est montré qu'à qui lit les coûts —, refuse en donnant un motif, ou demande une précision à laquelle le résident
répond en modifiant sa demande. Le chef déclare ensuite le service : la proposition sort de l'inventaire du site. Le résident ne voit
que ses demandes ; chaque étape est conservée, sans nom ni renseignement de santé.

**Préparation.** Tenant neuf par scénario ; le contexte du scénario 34 jusqu'au poulet à la crème actif (1,5 kg de poulet pour
10 portions), puis la pilote désigne les types de service de traiteur.

```gherkin
# language: fr
Fonctionnalité: Service de traiteur

  Contexte:
    Étant donné un tenant inscrit
    Et « pilote » a effectué « les catalogues du catalogue désignés » du jeu « catalogue »
    Et « pilote » a effectué « le fournisseur Distribution Nord » du jeu « catalogue »
    Et « pilote » a effectué « le camp » du jeu « prix-contrats »
    Et « conseillère en alimentation » a effectué « la poitrine de poulet » du jeu « catalogue »
    Et « conseillère en alimentation » a effectué « l'article DN-44120 du fournisseur » du jeu « catalogue »
    Et « gestionnaire de contrats » a effectué « la première liste de prix » du jeu « prix-contrats »
    Et « gestionnaire de contrats » a effectué « le contrat CA-2026-014 » du jeu « prix-contrats »
    Et « pilote » a effectué « les catalogues de la recette désignés » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « le poulet à la crème » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « le brouillon complet » du jeu « recettes »
    Et « conseillère en alimentation » a effectué « l'activation de la version 1 » du jeu « recettes »
    Et « pilote » a effectué « les types de service de traiteur désignés » du jeu « traiteur »
```

## Demande du résident (EF-57)

```gherkin
  Scénario: EF-57 — Le résident voit les types de service du tenant, les sites ouverts et le délai minimal
    Quand « résidente » effectue « les références du traiteur » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.typesTraiteur[0].code » vaut « BUFFET »
    Et le champ « $.sites » compte 1 élément
    Et le champ « $.delaiMinimalHeures » vaut « 72 »

  Scénario: EF-57 — La demande déposée est suivie par le résident dans « Mes demandes »
    Étant donné « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Quand « résidente » effectue « mes demandes » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].etat » vaut « SOUMISE »
    Et le champ « $.elements[0].nomSite » vaut « Camp Nord »
    Et le champ « $.elements[0].restrictions » vaut « Sans arachides »

  Scénario: EF-57 — Une demande trop proche du service, compte tenu du délai minimal, est refusée sur sa date
    Quand « résidente » effectue « la demande d'un buffet pour demain » du jeu « traiteur »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « date » avec le code « traiteur.demande.delai-insuffisant »

  Scénario: EF-57 — Le délai minimal est une donnée du tenant
    Étant donné « pilote » a effectué « le délai minimal à 24 heures sur la version lue » du jeu « traiteur »
    Quand « résidente » effectue « la demande d'un buffet pour après-demain » du jeu « traiteur »
    Alors la réponse a le statut 201

  Scénario: EF-57 — Une saisie invalide est refusée en nommant chaque champ
    Quand « résidente » effectue « la demande sans personnes ni lieu » du jeu « traiteur »
    Alors la réponse a le statut 400
    Et l'erreur nomme le champ « personnes » avec le code « traiteur.demande.personnes-invalides »
    Et l'erreur nomme le champ « lieu » avec le code « traiteur.demande.lieu-invalide »

  Scénario: EF-57 — Un autre résident ne voit ni ne modifie la demande
    Étant donné « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Quand « voisine de la résidente » effectue « la réponse avec 25 personnes » du jeu « traiteur »
    Alors la réponse a le statut 404
    Et « voisine de la résidente » effectue « mes demandes » du jeu « traiteur »
    Et le champ « $.elements » compte 0 élément
```

## Examen par le chef (EF-57)

```gherkin
  Scénario: EF-57 — Le chef voit les demandes soumises de son site
    Étant donné « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Quand « chef de cuisine » effectue « les demandes soumises du camp » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.elements » compte 1 élément
    Et le champ « $.elements[0].personnes » vaut « 20 »

  Scénario: EF-57 — Le chef accepte avec une proposition chiffrée au coût de revient
    Étant donné « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Et « chef de cuisine » a effectué « l'acceptation avec 20 portions de poulet à la crème » du jeu « traiteur »
    Quand « chef de cuisine » effectue « la demande » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et le champ « $.etat » vaut « ACCEPTEE »
    Et le champ « $.proposition[0].nom » vaut « Poulet à la crème »
    Et le champ « $.message » vaut « Avec plaisir »

  Scénario: EF-57 — Le coût estimé est masqué à qui ne lit pas les coûts
    Étant donné « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Et « chef de cuisine » a effectué « l'acceptation avec 20 portions de poulet à la crème » du jeu « traiteur »
    Quand « pilote » effectue « la demande » du jeu « traiteur »
    Alors la réponse a le statut 200
    Et la réponse ne contient pas « montant »

  Scénario: EF-57 — Un refus se motive, et le résident lit le motif
    Étant donné « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Et « chef de cuisine » effectue « le refus sans motif » du jeu « traiteur »
    Et la réponse a le statut 400
    Et l'erreur nomme le champ « message » avec le code « traiteur.decision.message-requis »
    Et « chef de cuisine » a effectué « le refus motivé » du jeu « traiteur »
    Quand « résidente » effectue « mes demandes » du jeu « traiteur »
    Alors le champ « $.elements[0].etat » vaut « REFUSEE »
    Et le champ « $.elements[0].message » vaut « Cuisine fermée ce soir-là »

  Scénario: EF-57 — Le résident répond à une demande de précision : la demande revient à l'examen
    Étant donné « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Et « chef de cuisine » a effectué « la demande de précision » du jeu « traiteur »
    Et « résidente » a effectué « la réponse avec 25 personnes » du jeu « traiteur »
    Quand « chef de cuisine » effectue « la demande » du jeu « traiteur »
    Alors le champ « $.etat » vaut « SOUMISE »
    Et le champ « $.personnes » vaut « 25 »
    Et le champ « $.historique » compte 3 éléments

  Scénario: EF-57 — Une demande annulée ne s'examine plus
    Étant donné « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Et « résidente » a effectué « l'annulation » du jeu « traiteur »
    Quand « chef de cuisine » effectue « le refus motivé » du jeu « traiteur »
    Alors la réponse a le statut 409
    Et la réponse est refusée avec le code « traiteur.demande.transition-invalide »

  Scénario: EF-57 — Le résident n'examine pas les demandes
    Étant donné « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Quand « résidente » effectue « l'acceptation avec 20 portions de poulet à la crème » du jeu « traiteur »
    Alors la réponse a le statut 403
```

## Service et sortie d'inventaire (EF-57, EF-33 ; ADR 0145)

```gherkin
  Scénario: EF-57 — Le service déclaré sort de l'inventaire les ingrédients de la proposition
    Étant donné « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Et « chef de cuisine » a effectué « l'acceptation avec 20 portions de poulet à la crème » du jeu « traiteur »
    Et « chef de cuisine » a effectué « le service » du jeu « traiteur »
    Quand « chef de cuisine » effectue « le journal du camp » du jeu « inventaire »
    Alors la réponse a le statut 200
    Et le champ « $.elements[0].nature » vaut « SORTIE_TRAITEUR »
    Et le champ « $.elements[0].quantite » vaut « -3.0 »

  Scénario: EF-57 — Une demande d'un autre tenant reste invisible
    Étant donné « résidente » a effectué « la demande d'un buffet pour l'anniversaire » du jeu « traiteur »
    Quand « chef de cuisine » d'un autre tenant effectue « la demande » du jeu « traiteur »
    Alors la réponse a le statut 404
```
