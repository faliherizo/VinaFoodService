# ADR 0151 — Simulation de scénarios : calcul pur par attribution séquentielle, parts égales, recalcul à la lecture, application par la commande du cycle

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-20](../stories/VF-20.md) · **Exigences :** EF-28 (aussi EF-25, EF-26, EF-64)
- **S'appuie sur :** [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés),
  [ADR 0121](0121-cout-previsionnel-par-convive-calcule-a-la-lecture.md) (parts égales entre les choix d'un repas),
  [ADR 0128](0128-rapports-de-couts-calcules-a-la-lecture-attribution-sequentielle.md) (attribution séquentielle des écarts),
  [ADR 0143](0143-recommandations-de-menus-strategies-gloutonnes-bornees-decisions-tracees.md) (admission par les règles bloquantes,
  application par la commande de composition), [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation),
  [ADR 0152](0152-port-publie-chiffrages-du-cout-de-revient.md) (chiffrage par ingrédient)

## Contexte

EF-28 demande de simuler des scénarios de menus et de production et d'en montrer l'impact sur les coûts, les quantités, les
inventaires et les pertes. Un scénario part d'un cycle (ou d'une période d'un cycle) et y applique des variations : remplacer
un mets (y compris une proposition de VF-19), changer les présences prévues, changer le prix d'une denrée, changer la part d'un
mets. Rien ne doit s'écrire dans le cycle réel tant qu'une personne ne l'a pas décidé, et l'écart doit s'expliquer
(ADR 0104).

Questions : où calculer ; comment répartir les couverts d'un repas entre ses mets ; comment expliquer un écart dû à plusieurs
variations ; que conserver d'un scénario ; comment l'appliquer ; quelles bornes.

## Options

Lieu du calcul : (a) dans `pilotage`, comme les rapports ; (b) **dans `menu`**, qui possède le cycle, en lisant les autres modules
par leurs ports publiés.

Répartition : (i) quantités recommandées par mets de VF-18 (popularité observée) ; (ii) **parts égales entre les choix d'un repas**
(ADR 0121), corrigées par les parts fixées par le scénario.

Explication : (α) écart global seulement ; (β) effet « toutes choses égales » de chaque variation (la somme ne fait pas l'écart) ;
(γ) **attribution séquentielle** : les variations s'appliquent dans l'ordre et l'effet de chacune est la différence des bilans
arrondis avant et après elle.

Conservation : (1) résultats figés avec la date de calcul ; (2) **définition seule, résultats recalculés à la lecture**.

Application : (A) écrire le cycle depuis le scénario ; (B) **passer, repas par repas, par `CycleMenus.composer`**, sur la version
lue, après admission par les règles (comme ADR 0143).

## Décision

**(b), (ii), (γ), (2), (B).**

- **Calcul pur dans le domaine** (`SimulateurScenario`, sans E/S) : il reçoit `DonneesSimulation` (menus de la période, présences
  prévues par repas et contingents présents par jour, ingrédients par portion avec leur coût unitaire, stock théorique, taux de
  pertes) et des `Variations` ; il rend un `ResultatSimulation` (bilan de référence, bilan du scénario, effet de chaque
  variation). Déterministe : mêmes entrées, même résultat.
- **Variations**, interface scellée : `RemplacementMets` (un repas visé ou toute la période), `VariationPresences` (POURCENTAGE de
  -100 à 300 % ou ABSOLU de ±5 000, sur tout le site ou un contingent), `VariationPrix` (denrée, -90 à 500 %), `VariationPart`
  (mets, part fixée de 0 à 100 %). Au plus **10** variations.
- **Indicateurs** : couverts, portions, coût total, coût par couvert, valeur des achats (besoin au-delà du stock), portions
  perdues et leur valeur. Pertes attendues : taux observé du mets sur les **56 jours** avant la période s'il a produit au moins
  **20 portions**, sinon taux du site. Chaque indicateur publie sa référence, son scénario, son écart et l'effet de chaque
  variation ; **la somme des effets égale l'écart** au cent près, parce que chaque effet est une différence de bilans arrondis.
- **Facteurs d'ensemble** (ADR 0104) : `horizonJours`, `repasSimules`, `repasSansPrevision`, `strategiePrevision`, `repartition`
  (`parts-egales`), `datePrix`, `fenetrePertesJours`, `tauxPertesSite`, `metsObservesPertes`, `metsInconnus` ; par variation,
  `repasTouches`. Un coût ou un achat incomplet (ingrédient sans prix ni quantité) est signalé par des drapeaux « partiel ».
- **Montants** : sans `cout.lire` sur le site du cycle, les indicateurs en montant sont retirés et une variation de prix est
  refusée (400 `menu.simulation.prix-sans-cout`).
- **Bornes** : période de 1 à 28 jours ; 500 mets lus au plus (`SimulationTropVaste`, 422) ; 20 000 faits de production lus au
  plus (422) ; 50 scénarios par cycle (`PlafondScenariosAtteint`, 409) ; comparaison de 2 à 3 scénarios distincts de la même
  période (400).
- **Scénario enregistré** (`menu.scenario_simulation`, ajout seul, clé `(locataire_id, id)`, RLS forcée) : nom, période,
  variations en JSONB, auteur, instant. Il est simulé avant d'être enregistré, ce qui valide ses mets proposés. Sa lecture et sa
  comparaison **recalculent** sur les données du moment et publient `calculeLe`.
- **Application** (`POST …/simulations/{id}/application`, `menu.ecrire`, `If-Match`) : seuls les **remplacements** s'appliquent ;
  les présences, prix et parts relèvent de la prévision, de la tarification et de l'observation, pas du cycle. Chaque repas
  changé passe par `CycleMenus.composer` avec, pour motif, le nom du scénario. Refus : cycle non modifiable (409), version
  dépassée (409), aucun changement (`ScenarioSansChangement`, 409), violation bloquante ajoutée (`ScenarioNonAdmis`, 409).

## Conséquences

- Positives : aucune table de résultats à tenir à jour ni à purger ; un scénario relu reflète les prix, les prévisions et le stock
  du jour ; l'écart se lit variation par variation, sans résidu ; le cycle ne s'écrit que par sa commande, sous la version lue.
- Négatives : un scénario relu peut donner d'autres chiffres qu'à sa création ; l'écran affiche donc « calculé le ». L'effet
  d'une variation dépend de son rang (propre à l'attribution séquentielle) : l'ordre saisi est conservé et publié.
- **Point ouvert** : les parts égales ignorent la popularité observée. Les quantités recommandées de VF-18 ne sont pas publiées
  par un port et les recalculer par repas coûterait une lecture d'historique par mets ; une stratégie de répartition par
  popularité pourra s'ajouter plus tard, avec son facteur `repartition`.
- Options écartées : (a) aurait obligé `pilotage` à connaître les menus du cycle ; (1) aurait figé des montants périmés sans dire
  lesquels ; (A) aurait contourné le contrôle de composition et le journal des modifications.
