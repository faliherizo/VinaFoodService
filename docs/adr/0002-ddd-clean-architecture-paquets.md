# ADR 0002 — DDD, Clean Architecture et « une responsabilité = un paquet »

- **Statut :** Accepté · **Date :** 2026-11-09

## Contexte
Le domaine VinaFoodService est riche (définitions versionnées, workflows, identité patient) et doit rester testable sans base ni cadriciel.

## Options
1. Couches techniques globales (`controllers/`, `services/`, `repositories/`) : simple au début, couplage croissant entre domaines.
2. **Modules par contexte métier**, chacun en couches `domaine` / `application` / `infrastructure` / `api`, dépendances vers
   l'intérieur, paquets imposés par responsabilité.

## Décision
Option 2. Arborescence identique dans chaque module (catalogue complet : [guide DDD/Clean/CQRS](../architecture/06-guide-ddd-clean-cqrs.md)) :

```
<module>/domaine/{entite, valeur, evenement, exception, service, politique, fabrique, port}
<module>/application/{commande, commande/gestionnaire, requete, requete/gestionnaire, vue, critere, validator, port, mappeur}
<module>/infrastructure/{persistance/{adaptateur, enregistrement, mappeur, sql}, <externe>/adaptateur, securite, evenement, proprietes, config}
<module>/api/{controller, dto, mappeur, traducteur}
```

Règles exécutables : `ArchitectureTest` (dépendances, isolation des modules, pureté du domaine) et `ResidenceTest`
(suffixe ⇄ paquet dans les deux sens, nature des types). Côté client : `eslint-plugin-boundaries`.

## Conséquences
- (+) Le domaine se teste en mémoire, à 100 % de couverture.
- (+) Un relecteur sait où chercher chaque classe ; un écart casse la construction.
- (−) Plus de classes qu'un CRUD ; compensé par la lisibilité et la règle « pas de modèle anémique ».
