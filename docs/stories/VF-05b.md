# VF-05b — Valeur nutritive de la recette et de la variante

| | |
|---|---|
| Exigences | EF-30 (valeurs nutritives de base par 100 g ou **par portion**, standards nord-américains), EF-02 (la substitution d'une composante **recalcule la nutrition** sans créer de recette) ; ENF-05 (édition concurrente, ADR 0040), ENF-24 (isolement entre tenants), ENF-35 (aucune référence statique, ADR 0005) |
| Modules | `recette` (paramètre « unité gramme », calcul de la nutrition d'une version et d'une variante, arrondis d'étiquetage) ; `catalogue` (`DenreeRepertorieeVue` publie la nutrition de la denrée ; port publié `NormeNutritionnelle`) — serveur et client |
| Dépend de | VF-02 (valeurs nutritives et conversions des denrées), VF-04 (versions, mise à l'échelle), VF-05 (variante d'un gabarit) |
| Décisions | [ADR 0118](../adr/0118-valeur-nutritive-de-la-recette-unite-gramme-designee-arrondis-d-etiquetage.md) |
| Suite | VF-08 (nutrition du menu et de la variante servie), VF-15 (recette en cuisine) |

## Récit

En tant que **conseillère en alimentation**, je lis sur la fiche d'une recette sa **valeur nutritive par portion** : énergie,
lipides, sodium, protéines… arrondis comme sur une étiquette, avec le pourcentage de la valeur quotidienne. Quand le chef choisit
le tofu au lieu du poulet, la valeur nutritive **suit la variante**. Si une denrée n'a pas de valeurs, ou si je ne sais pas la
peser, la fiche me dit **quel nutriment est incomplet et à cause de quelle denrée**, au lieu de compter 0. Pour que le calcul
pèse les ingrédients, je **désigne une fois** l'unité de mes catalogues qui vaut un gramme.

## Critères d'acceptation

| # | Critère |
|---|---|
| CA-1 | **Unité « gramme »** : `GET /api/v1/recette/nutrition/parametres` (`recette.lire`) rend l'unité désignée (absente tant qu'aucune) et sa version en `ETag`. `PUT` (`recette.approuver`, **tout le tenant**) la désigne sur la version lue (`If-Match`, ADR 0040 : 428 sans version, 409 si dépassée, `"0"` la première fois). L'unité doit être **en vigueur** dans le catalogue des unités désigné pour les recettes, sinon 400 `recette.nutrition.unite-inconnue` (champ `uniteMasseId`). La désignation est consignée au **journal de configuration**. |
| CA-2 | **Masse d'un ingrédient** (ADR 0118) : quantité × facteur(unité → principale) ÷ facteur(gramme → principale), le facteur de l'unité principale valant 1. Sans conversion vers l'unité de l'ingrédient ou vers le gramme : **masse inconnue**. |
| CA-3 | **Densité** : valeur ÷ 100 pour une denrée « pour 100 g » ; valeur ÷ masse de la portion déclarée pour une denrée « par portion » (portion de masse inconnue : masse inconnue). Une denrée sans valeurs déclarées n'apporte rien. |
| CA-4 | **Valeur par portion** : `GET /api/v1/recette/recettes/{id}/versions/{numero}/nutrition?substitution=rang:denrée` (`recette.lire`) somme, pour chaque nutriment, densité × masse sur les ingrédients du **contenu effectif** (variante comprise, EF-02), divise par les portions de base, et arrondit une seule fois au millième. Nutriments dans l'ordre de l'étiquette, chacun avec son unité (kcal, g, mg). |
| CA-5 | **Jamais compté à 0** : un nutriment est **complet** si chaque ingrédient a une masse connue et le déclare ; sinon `estComplet = false` et `denreesManquantes` nomme les denrées qui ne le déclarent pas. Un ingrédient **exclu** est nommé avec sa cause : `MASSE_INCONNUE` ou `VALEURS_ABSENTES`. Un nutriment qu'aucun ingrédient ne déclare est absent. |
| CA-6 | **Étiquette** : chaque valeur porte sa valeur **arrondie** selon la stratégie d'arrondi (`SANTE_CANADA` : énergie < 5 kcal au 1, ≤ 50 au 5, sinon au 10 ; lipides, saturés, trans < 0,5 g au 0,1, ≤ 5 g au 0,5, sinon au 1 ; cholestérol au 5 mg ; sodium et potassium < 5 mg au 1, ≤ 140 au 5, sinon au 10 ; glucides, fibres, sucres, protéines < 0,5 g au 0,1, sinon au 1 ; calcium au 10 mg ; fer au 0,1 mg) et, s'il en a une, le **pourcentage de la valeur quotidienne** (norme du catalogue, calculé sur la valeur non arrondie). La réponse nomme les deux normes. |
| CA-7 | **Unité non désignée** : la lecture rend `uniteMasseDesignee = false`, sans nutriment ; la fiche le dit, et propose la désignation à qui peut approuver. |
| CA-8 | **Portée et tenant** : recette ou version inconnue, ou d'un autre tenant : 404 `recette.recette.introuvable` / `recette.version.introuvable` ; substitution non prévue : 400 comme la lecture de la version (VF-05). Lire sans `recette.lire` : 403 ; désigner sans `recette.approuver` sur tout le tenant : 403. |
| CA-9 | **Fiche recette** : carte « Valeur nutritive » (colonne de droite, après les allergènes) : « par portion », tableau nutriment / quantité arrondie / % VQ, « Incomplet » et les denrées manquantes par nutriment, ingrédients exclus et leur cause, normes nommées ; la carte suit la composante choisie. Unité non désignée : message, et « Désigner l'unité de masse » (modale, liste des unités en vigueur) pour `recette.approuver`. |
| CA-10 | **Impression** : la carte « Valeur nutritive » s'imprime avec la fiche (CA-11 de VF-04b), sans sa commande. |
| CA-11 | WCAG 2.2 AA (axe-core à 0 dans chaque état : complet, partiel, unité non désignée, modale, erreur), tableau à en-têtes de colonne et de ligne, valeurs en chiffres tabulaires alignées à droite, « incomplet » écrit (jamais la couleur seule), 4 largeurs sans superposition ni défilement horizontal, cibles ≥ 44 px, fr-CA et en-CA à parité, modale `<dialog>`, clés de cache préfixées du tenant. |
| CA-12 | **Démonstration** (données fictives) : l'unité `g` du tenant est désignée ; conversions vers le gramme du poulet, de la farine, du tofu, de la dinde et du lait (1 g = 0,00097 l) ; valeurs du lait 2 % (par portion de 250 ml), de la farine et du tofu (pour 100 g) ; la dinde n'a pas de valeurs. « Sauté de protéines » : 200 kcal par portion au poulet, 190 kcal au tofu ; la variante à la dinde est partielle. |

Hors périmètre :
- valeur « pour 100 g » du plat : il faudrait la masse **cuite** (ADR 0118, suivi) ;
- nutrition d'un menu ou d'un cycle : VF-08 ;
- seuils « 0 » de l'étiquette et arrondis du potassium, du calcium et du fer : à valider avec la diététiste du client ;
- désignation de l'unité « gramme » à l'inscription d'un tenant : le gabarit ne sait pas quelle valeur est un gramme (ADR 0005).

## Conception

### Séquence — valeur nutritive d'une version

```mermaid
sequenceDiagram
  actor C as Conseillère
  participant API as NutritionRecetteController
  participant G as LireNutritionVersionGestionnaire
  participant P as PorteeRecette
  participant L as RecetteLecture
  participant N as ParametresNutritionRepository
  participant D as DenreesRecette (→ catalogue.RepertoireDenrees)
  participant Q as NormeRecette (→ catalogue.NormeNutritionnelle)
  participant K as CalculNutrition + PolitiqueArrondiEtiquetage
  C->>API: GET …/versions/{n}/nutrition?substitution=1:tofu
  API->>G: traiter(LireNutritionVersionRequete)
  G->>P: estOuverte(LIRE) ?
  G->>L: version(tenant, recette, n)
  L-->>G: contenu prévu (vide → 404)
  G->>G: contenu.substituer(substitutions)
  G->>N: parametres(tenant)
  alt aucune unité « gramme »
    G-->>API: uniteMasseDesignee = false
  else unité désignée
    G->>D: denreesNutritives(tenant, denrées effectives)
    G->>Q: nutriments() (ordre, unités)
    G->>K: calculer(ingrédients, gramme, portions de base)
    K-->>G: totaux par portion, complets ou partiels, exclusions
    G->>K: arrondir(nutriment, valeur)
    G->>Q: pourcentages(valeurs par portion)
    G-->>API: NutritionVersionVue
  end
  API-->>C: 200
```

### MCD

```mermaid
erDiagram
  PARAMETRES_NUTRITION { uuid locataire_id PK uuid unite_masse_id bigint version string modifie_par timestamptz modifie_le }
```

Table `recette.parametres_nutrition`, une ligne par tenant, RLS **forcée**, `SELECT, INSERT, UPDATE` au rôle applicatif (pas de
`DELETE`) ; `locataire.detruire_tenant` l'efface avec le reste du schéma.

### Contrat

| Route | Permission | Réponse |
|---|---|---|
| `GET /api/v1/recette/nutrition/parametres` | `recette.lire` | `{uniteMasseId?, version}` + `ETag` (même version) |
| `PUT /api/v1/recette/nutrition/parametres` | `recette.approuver` (tout le tenant) | `If-Match` ; `{uniteMasseId}` → 204 + `ETag` ; 400, 403, 409, 428 |
| `GET /api/v1/recette/recettes/{id}/versions/{numero}/nutrition` | `recette.lire` | `?substitution=rang:denrée` (répétable) → `{uniteMasseDesignee, portionsBase, arrondi, valeursQuotidiennes?, nutriments: [{nutriment, unite, parPortion, arrondie, pourcentageValeurQuotidienne?, estComplet, denreesManquantes}], exclus: [{rang, nom, cause}]}` ; 400, 403, 404 |

Erreurs : `recette.nutrition.unite-inconnue` (400, champ `uniteMasseId`), `commun.version.requise` (428),
`commun.version.depassee` (409).

### Où va chaque classe

- `catalogue.application.vue` : `NutritionRepertorieeVue` (base, portion, nutriments) dans `DenreeRepertorieeVue` ;
  `NutrimentPublieVue` (code, unité). `catalogue.application.port.NormeNutritionnelle` (ordre de l'étiquette, norme,
  pourcentages) ; adaptateur `NormeNutritionnelleAdaptateur` (infrastructure, sur `PolitiqueValeursQuotidiennes`).
- `recette.domaine` :
  - `entite.ParametresNutrition` (unité « gramme », version) ;
  - `valeur` : `ValeursDenree` (base, portion, densités), `DenreeNutritive` (conversions, masse), `IngredientNutritif`,
    `NutrimentCalcule`, `NutritionCalculee`, `IngredientExclu`, `CauseExclusion` ;
  - `service.CalculNutrition` (masse, densité, somme, complétude) ;
  - `politique` : `PolitiqueArrondiEtiquetage`, `PolitiqueArrondiEtiquetageSanteCanada` ;
  - `port.ParametresNutritionRepository` ; une unité hors du catalogue est refusée par `ValidationEchouee` (code
    `recette.nutrition.unite-inconnue`), sans exception propre.
- `recette.application` : `DesignerUniteMasseCommande` + gestionnaire (`@ModificationConfiguration`) ;
  `LireParametresNutritionRequete` (`@ReferentielBorne` : une ligne par tenant), `LireNutritionVersionRequete` + gestionnaires ;
  dépendances regroupées dans `service.SourcesNutrition` et `service.NormesNutrition` (≤ 4 paramètres) ; ports `NormeRecette` ;
  `DenreesRecette.denreesNutritives` ; vues `ParametresNutritionVue`, `NutritionVersionVue`, `NutrimentVersionVue`, `NutrimentNormeVue`.
- `recette.infrastructure` : `ParametresNutritionJpa`, `ParametresNutritionSql`, `ParametresNutritionDepot`,
  `ParametresNutritionRepositoryAdaptateur`, `ConfigurationNutritionRecette` ;
  `NormeRecetteAdaptateur` (catalogue) ; Liquibase `recette/nutrition.sql`.
- `recette.api` : `NutritionRecetteController` (lecture), `ParametresNutritionController` (paramètre ; séparés pour borner les
  dépendances), mappeur `NutritionRecetteMappeur`, DTO `NutrimentRecetteReponse`, `IngredientExcluReponse`, `NutritionVersionReponse`, `ParametresNutritionReponse`,
  `UniteMasseDemande` ; `ReglesAccesRecette`.
- Client `recette` : modèle `Nutrition`, gateway, `useNutrition`, `CarteNutrition`, `ModaleUniteMasse`.

### Grille OWASP

| Risque | Réponse |
|---|---|
| A01 / API1 (objet) | Recette, version et paramètre lus dans le tenant du jeton, RLS forcée ; autre tenant → 404. |
| A01 / API5 (fonction) | 3 routes déclarées dans `ReglesAccesRecette` et `matrice-acces.json` ; désignation réservée à `recette.approuver` sur tout le tenant. |
| A03 (injection) | Identifiants typés UUID ; substitution par expression ancrée (VF-05) ; JPQL paramétré. |
| A04 / ENF-05 | Verrou de version sur le paramètre (428, 409). |
| A09 | Désignation consignée au journal de configuration. |
| API4 (ressources) | Une lecture du catalogue par version (≤ 60 ingrédients et 600 substituts, borne de VF-05) ; calcul en mémoire, sans boucle sur la base. |

## Écarts à la maquette

- La maquette ne plaçait pas la nutrition : la carte « Valeur nutritive » vient après les allergènes calculés, dans la colonne
  de droite, et suit la variante choisie. La désignation de l'unité « gramme » est une modale `<dialog>` ouverte depuis la
  carte. Voir [06-recettes.md](../maquettes/ecrans/06-recettes.md#écarts-de-la-livraison-vf-05b).

## Points ouverts

- **Diététiste du client** : arrondis du potassium, du calcium et du fer, et seuils « 0 » de l'étiquette (ADR 0118, suivi).
- **Masse cuite** : la valeur est celle des ingrédients crus ; une nutrition « pour 100 g » du plat attend une masse cuite.
- **Menus** : nutrition du menu et de la variante servie (VF-08).

## Revue d'architecture

Revue `gardien-architecture` (première passe : non conforme), corrections :
- **Contrats des ports de norme** : `NormeNutritionnelleContrat` (catalogue) exécuté contre l'adaptateur ; `NormeRecetteContrat`
  exécuté contre la doublure nommée `NormeRecetteMemoire` (qui remplace la classe anonyme de l'essai d'application) et contre
  l'adaptateur sur la norme réelle.
- **Normes alignées** : `NormeRecetteAdaptateurTest` vérifie que l'arrondi `SANTE_CANADA` suit la norme des valeurs quotidiennes
  du catalogue et qu'il arrondit chaque nutriment du tableau (un nutriment ajouté sans palier fait échouer l'essai).
- **Quantité déjà en grammes** : sa masse est connue même sans conversion déclarée vers le gramme (ingrédient et portion
  déclarée) ; deux cas au domaine.
- **axe-core dans chaque état** (CA-11) : unité non désignée avec et sans commande, modale ouverte, pannes de lecture ; essai de
  la modale séparé (une action, un comportement) ; e2e de l'état « non désignée » et de la modale aux 4 largeurs, la lecture étant
  relue sans unité (rien n'est écrit).
- **Ordre sous 1 200 px** : la carte suit les allergènes, comme le veut CA-9 ; maquette mise à jour.
- **Contrat** : la réponse des paramètres porte `version` (aussi en `ETag`) ; Javadoc et tableau du contrat corrigés.
- **Lectures bornées** (ADR 0050) : `@ReferentielBorne` sur la lecture des paramètres (une ligne par tenant), comme les autres
  paramètres ; dépendances regroupées dans `application.service`.
- **Essais e2e voisins** : les recettes créées par `vf04b-photos` se nomment « Zone d'essai — … » pour ne plus repousser les mets
  de démonstration hors de la première page du bottin (`vf04-recettes`).
- **Focus clavier du bottin** (`vf04-recettes`) : les filtres sont remontés à l'arrivée des listes de choix ; sous charge, le focus
  est redonné jusqu'à ce que le formulaire soit stable.

Retenu, sans correction dans cette story :
- `NutritionVersionVue` expose `domaine.valeur.IngredientExclu` ; une `IngredientExcluVue` viendra avec la lecture par le menu
  (VF-08).
- Une denrée inconnue du catalogue est nommée par son identifiant (rare : les denrées retirées sont relues).
- `defaultValue` des libellés de nutriments repris du catalogue ; la parité des clés reste vérifiée.
- `RepertoireDenrees.rechercher` charge aussi les nutriments (un lot de plus) ; à mesurer avec les SLO.
- OpenAPI : codes 4xx et 204 des `PUT` du dépôt, dette commune à traiter ensemble.

## Résultats

- Serveur : `mvn verify` vert (Checkstyle, essais, ArchUnit, portes JaCoCo) ; domaine de la nutrition 38 essais, contrats
  `ParametresNutritionRepository`, `DenreesRecette`, `RepertoireDenrees`, `NormeRecette`, `NormeNutritionnelle` contre la doublure
  et l'adaptateur ; BDD complète 251 scénarios verts, dont `30-valeur-nutritive` (12) ; OpenAPI régénéré.
- Client : `npm run verifier` vert, 1 314 essais, couverture par fichier conforme ; `CarteNutrition` et `ModaleUniteMasse` contrôlées
  par axe-core dans chaque état.
- E2E aux 4 largeurs : `vf05b-nutrition` (valeur par portion, variantes tofu et dinde, unité non désignée, modale) vert ;
  `vf04-recettes`, `vf04b-photos`, `vf05-gabarits`, `vf02-catalogue` et `ecrans.spec.ts` (écrans de recettes) rejoués, verts.
