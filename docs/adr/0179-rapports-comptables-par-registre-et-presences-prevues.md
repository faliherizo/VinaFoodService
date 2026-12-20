# ADR 0179 — Rapports comptables par registre de calculs ; coût par convive sur les présences réelles, à défaut prévues par les cédules

- **Statut :** Accepté · **Date :** 2026-12-20 · **Story :** VF-51 · **Exigences :** EF-13, EF-14, EF-15, EF-16, ENF-11, ENF-24, ENF-35
- **Précise :** [ADR 0128](0128-rapports-de-couts-calcules-a-la-lecture-attribution-sequentielle.md) (rapports de coûts calculés à la lecture),
  [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés), [ADR 0124](0124-valorisation-de-l-inventaire-au-cout-moyen-pondere.md)
  (valeur au coût moyen pondéré), [ADR 0163](0163-lectures-composees-du-pilotage-multi-sites-en-une-transaction.md) (lecture unique)

## Contexte

VF-24 livre deux rapports de coûts calculés à la lecture : le coût des portions servies et la valeur des pertes, tous deux tirés de
la production. VF-51 en ajoute trois qui ne lisent pas la production : les **achats reçus** (approvisionnement), la **valeur de
l'inventaire** en fin de période et le **coût par convive** (inventaire et prévision). Ils doivent offrir les mêmes périodes,
consolidations, comparaisons, évolution et exports, sous la même portée d'organisation.

Quatre questions : comment brancher un rapport qui ne lit pas la production sans modifier le calcul existant à chaque ajout ; quels
axes chaque rapport admet ; qui peut lire chaque rapport ; et quelles présences diviser le coût quand les présences réelles manquent.

## Options

### Branchement des nouveaux rapports
1. **Un `switch` sur le type dans `CalculRapport`.** Écarté : chaque rapport ajouté modifierait le calcul (OCP) et ses dépendances.
2. **Registre `Map<TypeRapport, CalculFaits>`** injecté par la configuration ; chaque calcul rend des `FaitRapport` (origine,
   nom, `Contribution`) que la consolidation, la comparaison, l'évolution et les exports existants traitent sans changement.
   **Retenu.** Un type absent du registre lève une `IllegalStateException` : c'est une erreur de configuration, pas de saisie.

### Axes admis
1. **Tous les axes pour tous les rapports**, une ligne « sans menu » pour les achats. Écarté : un résultat vide de sens présenté
   comme une consolidation.
2. **Axes propres déclarés par le type** (`TypeRapport.axes()`), en plus des axes communs site, prestataire, organisation :
   recette et menu pour la production ; recette (la denrée), fournisseur et famille d'aliments pour les achats ; aucun pour la
   valeur d'inventaire et le coût par convive, mesurés par site. Un axe inapplicable est refusé en 400
   (`pilotage.rapport.axe-inapplicable`) ; les références publient `axesParRapport`. **Retenu.**

### Permission
1. **`pilotage.lire` ∧ `cout.lire` seulement**, comme VF-24. Écarté : un gestionnaire sans accès à l'approvisionnement lirait les
   montants reçus par fournisseur (ENF-11).
2. **Permission de lecture du module source en plus, site par site** : `approvisionnement.lire` pour les achats,
   `inventaire.lire` pour la valeur d'inventaire et le coût par convive. Un site où elle manque n'entre pas dans le rapport.
   **Retenu** (même règle que les sources d'alertes, [ADR 0149](0149-alertes-metier-calculees-a-la-lecture-registre-de-sources.md)).

### Présences du coût par convive
1. **Stratégie de prévision du tenant** (VF-16) pour chaque jour sans présence réelle. Écarté : la stratégie lit des fenêtres
   d'observations par site ; sur 200 sites et une année, c'est des dizaines de milliers de calculs pour un rapport, hors budget
   (VF-34b).
2. **Présences réelles, à défaut l'effectif des contingents présents selon leurs cédules**, multiplié par le nombre de types de
   repas en vigueur désignés pour la prévision. Calcul pur du domaine `prevision` (`ConvivesSite`), lecture en deux requêtes
   pour tous les sites. Un jour qui a au moins une présence réelle compte ses présences réelles ; sinon il compte ses présences
   prévues et il est publié comme **jour estimé** (`joursPresencesPrevues`), et le coût unitaire est marqué partiel. **Retenu.**
3. **Aucune estimation** (coût indisponible sans présences réelles). Écarté : le besoin demande « à défaut, prévues ».

### Coût des denrées consommées
Retenu : opposé de la somme des valeurs des mouvements `SORTIE_PRODUCTION` et `PERTE` de l'inventaire, valeurs figées au coût moyen
pondéré (ADR 0124). Les sorties de traiteur (imputées au budget, ADR 0176), les transferts et les ajustements d'inventaire n'en font
pas partie. Ce choix est une hypothèse soumise au client.

### Bornes de la journée
Retenu : le jour civil est borné dans le **fuseau de l'horloge du tenant** (`Clock.getZone()`) : la valeur d'inventaire est celle de
la fin du jour de référence, les consommations celles de `[début du premier jour, début du lendemain du dernier jour[`. Un fuseau par
site est écarté pour l'instant : les sites d'un tenant partagent un fuseau dans les données connues.

## Conséquences

- Ajouter un rapport comptable, c'est écrire un `CalculFaits`, déclarer ses axes et sa permission source, et l'inscrire dans le
  registre ; ni `CalculRapport`, ni la consolidation, ni les exports ne changent.
- Trois ports publiés nouveaux, chacun borné : `approvisionnement.AchatsPublies` (20 000 agrégats), `inventaire.ValorisationInventairePubliee`
  (200 sites) et `prevision.PresencesConvivesPubliees` (200 sites, 365 jours) ; au-delà, 422 comme les types existants.
- Les exports n'ont des colonnes de quantité et de coût unitaire que si le rapport mesure une quantité (portions ou présences).
- Le coût par convive peut être estimé : le client le voit (« ≥ » et facteur publié), jamais présenté comme réel.
- Les montants sont dans la devise de tenue du tenant, comme les valeurs d'inventaire et de réception qu'ils agrègent (VF-44).
