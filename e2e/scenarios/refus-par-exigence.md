# Refus et cas limites par exigence fonctionnelle (26 novembre 2026)

**Exigences.** EF-001 à EF-027 ([catalogue](../../docs/SQO-2627-034-L_Dossier_Analyse/02_exigences/01_exigences_fonctionnelles.md)) :
les spécifications existantes prouvaient surtout le cas nominal. Celles-ci prouvent, pour chaque exigence dont l'écran ou l'API existe,
ce que la plateforme **refuse** et **où elle s'arrête** — critères d'acceptation transverses « les droits sont vérifiés côté serveur pour
chaque consultation, export et modification » et règles non négociables 7 à 9 de `CLAUDE.md` (erreurs RFC 9457 par champ, refus par
défaut, autre tenant → 404).

Chaque jeu JSON décrit ses demandes refusées : exigence, action, organisation (`proprietaire` ou `voisine`), sujet (administratrice
`developpeur-local` ou `approbateur-surveillance`, dont le rôle ne permet que la publication des formulaires), méthode, chemin, corps et réponse
attendue. Les cibles `{patient}`, `{identifiant}`, `{demain}`… sont préparées au tir par l'API (Arrange) ; `e2e/src/donnees.ts`
refuse un jeu incohérent (un 400 doit nommer ses champs, un 403 être le refus de droit, un 404 dire « introuvable »).

| Spécification | Exigences | Données | Tests |
|---|---|---|---:|
| `ef023-patient-refus` | EF-017, EF-023, EF-024, EF-025, EF-026, EF-027 | `ef023-patient-refus.json` | 23 |
| `ef004-parcours-refus` | EF-004 | `ef004-parcours-refus.json` | 3 |
| `ef012-referentiels-refus` | EF-007, EF-012, EF-016 | `ef012-referentiels-refus.json` | 9 |

```gherkin
# language: fr
Fonctionnalité: Refus et cas limites des exigences fonctionnelles

  Plan du scénario: Une demande incomplète est refusée champ par champ
    Étant donné l'administratrice de l'organisation de démonstration
    Lorsqu'elle envoie <demande> sans <champs>
    Alors la réponse est 400 et nomme chacun des champs <champs> avec son code d'erreur
    Exemples:
      | demande                         | champs                                             |
      | une fiche patient               | nom, prénom, date de naissance                     |
      | un type d'identifiant           | code, libellés, portée, sensibilité, visibles, algorithme |
      | une installation, une unité     | code, nom                                          |
      | un connecteur                   | code, nom, installation                            |
      | un catalogue                    | code, libellé français                             |

  Plan du scénario: Une valeur à la limite est refusée
    Lorsque l'administratrice envoie <valeur>
    Alors la réponse est 400 sur le champ <champ>
    Exemples:
      | valeur                                              | champ                    |
      | une date de naissance au lendemain                  | dateNaissance            |
      | une date de naissance au 13e mois                   | corps illisible          |
      | un NAM de deux chiffres                             | identifiants[0].valeur   |
      | un identifiant d'un type inconnu ou du NAS inactif  | identifiants[0].codeType |
      | une recherche par un nom d'une lettre               | nom                      |
      | un motif de démasquage de quatre caractères         | motif                    |
      | des séjours ou des réadmissions sans installation   | installationId           |

  Plan du scénario: L'approbateur ne fait que ce que son rôle permet
    Étant donné l'approbateur, dont le rôle ne permet que la publication des formulaires
    Lorsqu'il tente de <action>
    Alors la réponse est 403 « commun.securite.acces-refuse »
    Exemples:
      | action                                                                                        |
      | créer ou consulter une fiche patient, démasquer un identifiant, lire les types d'identifiant |
      | activer le NAS                                                                                |
      | créer un connecteur ou un catalogue                                                           |

  Plan du scénario: Une donnée d'une autre organisation est introuvable, jamais « interdite »
    Étant donné un patient ou une installation de l'organisation de démonstration
    Lorsque l'organisation voisine tente de <action>
    Alors la réponse est 404 « …introuvable »
    Exemples:
      | action                                                                                   |
      | lire la fiche, démasquer un identifiant                                                   |
      | lire ses séjours                                                                          |
      | créer une unité dans l'installation                                                       |

  Scénario: Le motif exigé par le type d'identifiant (EF-026)
    Étant donné un type d'identifiant de l'organisation voisine qui exige un motif de démasquage, et un patient qui le porte
    Lorsque le démasquage est demandé sans motif
    Alors il est refusé sur le champ « motif » (« patient.demasquage.motif-requis ») et le journal de preuve n'a rien consigné
    Lorsque le démasquage est demandé avec un motif
    Alors la valeur est rendue et le journal de preuve consigne un « DEMASQUAGE_IDENTIFIANT » avec ce motif

  Scénario: À l'écran, le refus s'explique là où il se corrige
    Lorsque la fiche d'un patient de l'organisation voisine est ouverte par son adresse
    Alors l'écran dit « Ce patient est introuvable. »
    Lorsqu'un motif de quatre caractères est saisi dans la modale de démasquage
    Alors la modale annonce le refus (rôle « alert ») et n'affiche aucune valeur
    Et chacun de ces états d'erreur ne présente aucune violation d'accessibilité, aucun débordement, aucune cible de moins de 44 px
```

## Écarts applicatifs constatés

| Écart | Exigence | Constat | Effet sur le test |
|---|---|---|---|
| D-01 | EF-026, WCAG 3.3.1 / 3.3.3 | La modale de démasquage n'affiche que le message générique « Certaines valeurs sont invalides. » quand le serveur refuse le motif (`patient.demasquage.motif-invalide`, `…motif-requis`) ; le message du champ existe pourtant dans `fr-CA.json` (« Le motif doit compter de 5 à 500 caractères. ») et la zone de saisie n'est pas marquée `aria-invalid`. | **Corrigé le 26 novembre 2026.** |
| D-02 | EF-004, RFC 9457 | `GET /api/v1/parcours/sejours` et `/parcours/readmissions` sans `installationId` répondent `400 commun.http.400` sans liste `erreurs` (champ non nommé), contrairement aux autres paramètres de ces routes. | **Corrigé le 26 novembre 2026.** |

## Exécution

```bash
cd e2e && VINAFOOD_E2E_API=http://localhost:8123 VINAFOOD_E2E_CLIENT=http://localhost:5196 npx playwright test \
  tests/ef023-patient-refus.spec.ts tests/ef004-parcours-refus.spec.ts tests/ef012-referentiels-refus.spec.ts --project=largeur-1280
```

Les refus d'API ne dépendent pas de la largeur ; les tests d'écran (fiche introuvable, motif trop court) s'exécutent aux quatre largeurs avec la suite complète (cadence de nuit).
