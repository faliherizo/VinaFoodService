# Refus et cas limites par exigence fonctionnelle (26 novembre 2026, recalé par VF-86)

**Exigences.** EF-007 (structure : installations et lieux de stockage) et EF-016 (catalogues du référentiel)
([catalogue](../../docs/dossier-analyse/02_exigences/01_exigences_fonctionnelles.md)) : les spécifications existantes prouvaient
surtout le cas nominal. Celle-ci prouve ce que la plateforme **refuse** et **où elle s'arrête** — critères d'acceptation transverses
« les droits sont vérifiés côté serveur pour chaque consultation, export et modification » et règles non négociables 7 à 9 de
`CLAUDE.md` (erreurs RFC 9457 par champ, refus par défaut, autre tenant → 404).

Le jeu JSON décrit ses demandes refusées : exigence, action, organisation (`proprietaire` ou `voisine`), sujet (administratrice
`developpeur-local` ou `approbateur-surveillance`, identifiant technique d'un compte fictif dont le rôle ne permet que la publication
des formulaires), méthode, chemin, corps et réponse attendue. `e2e/src/donnees.ts` refuse un jeu incohérent (un 400 doit nommer ses
champs, un 403 être le refus de droit, un 404 dire « introuvable »).

Les spécifications de refus des modules de santé du socle sont retirées avec ces modules (VF-54) ; leurs scénarios le sont ici
(VF-86).

| Spécification | Exigences | Données | Tests |
|---|---|---|---:|
| `ef012-referentiels-refus` | EF-007, EF-016 | `ef012-referentiels-refus.json` | 6 |

```gherkin
# language: fr
Fonctionnalité: Refus et cas limites de la structure et des catalogues

  Plan du scénario: Une demande incomplète est refusée champ par champ
    Étant donné l'administratrice de l'organisation de démonstration
    Lorsqu'elle envoie <demande> sans <champs>
    Alors la réponse est 400 et nomme chacun des champs <champs> avec son code d'erreur
    Exemples:
      | demande                         | champs                |
      | une installation                | code, nom             |
      | un lieu de stockage             | code, nom             |
      | un catalogue                    | code, libellé français |

  Scénario: L'approbateur ne fait que ce que son rôle permet
    Étant donné l'approbateur, dont le rôle ne permet que la publication des formulaires
    Lorsqu'il tente de créer un catalogue
    Alors la réponse est 403 « commun.securite.acces-refuse »

  Plan du scénario: Une installation d'une autre organisation est introuvable, jamais « interdite »
    Lorsque <organisation> tente de créer un lieu de stockage dans <installation>
    Alors la réponse est 404 « …introuvable »
    Exemples:
      | organisation                    | installation                                   |
      | l'organisation de démonstration | une installation inexistante                    |
      | l'organisation voisine          | une installation de l'organisation de démonstration |
```

## Exécution

```bash
cd e2e && VINAFOOD_E2E_API=http://localhost:8123 VINAFOOD_E2E_CLIENT=http://localhost:5196 npx playwright test \
  tests/ef012-referentiels-refus.spec.ts --project=largeur-1280
```

Les refus d'API ne dépendent pas de la largeur.
