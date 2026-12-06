# ADR 0143 — Recommandations de menus : stratégies gloutonnes bornées, admission par les règles bloquantes, décisions tracées

- **Statut :** Accepté · **Date :** 2026-12-06 · **Story :** [VF-19](../stories/VF-19.md) · **Exigences :** EF-26, EF-48, EF-49
- **S'appuie sur :** [ADR 0104](0104-recommandations-explicables-par-strategies.md) (stratégies qui publient leurs facteurs),
  [ADR 0119](0119-regles-de-composition-strategies-du-logiciel-parametres-du-tenant.md) (règles de composition),
  [ADR 0126](0126-popularite-relative-parts-observees-et-composition-par-popularite.md) (popularité observée),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (version lue), [ADR 0005](0005-configuration-dynamique-par-catalogues.md)

## Contexte

EF-26 demande de recommander des choix de menus selon la période, les événements et le site ; EF-48, de repérer les surplus et
de proposer leur réemploi ; EF-49, d'optimiser les ingrédients communs. Le cycle (VF-08) a son cycle de vie : un cycle
approuvé ne se modifie pas, et toute modification passe par les commandes du module `menu`. Les règles de composition (ADR
0119) disent déjà ce qu'un cycle ne doit pas contenir. Les recommandations doivent être expliquées (ADR 0104) et décidées
par une personne.

Questions : quel algorithme ; comment respecter les règles ; comment une proposition devient une modification ; que garder
de la décision ; comment empêcher un calcul sans fin.

## Options

Algorithme : (a) optimisation exacte (programmation linéaire en nombres entiers sur tout le cycle) ; (b) recherche locale
avec redémarrages aléatoires ; (c) **glouton déterministe borné** — chaque proposition est **un** remplacement (ou un ajout)
dans **un** repas, évalué isolément, et les meilleures sont rendues.

Règles : (i) filtrer après coup ; (ii) **admettre une proposition seulement si elle n'ajoute aucune violation bloquante** au
contrôle existant du cycle (même moteur que la composition).

Effet : (α) le logiciel applique la proposition ; (β) **une personne l'accepte**, et l'acceptation passe par la commande de
composition du cycle, sous la version lue (`If-Match`).

Choix de la stratégie : (1) paramètre versionné du tenant ; (2) **choisie à la demande** parmi les stratégies du registre.

## Décision

**(c), (ii), (β), (2).**

- **Registre** `RegistreRecommandations` de stratégies `PolitiqueRecommandation` (domaine, sans E/S) : `ingredients-communs`
  (EF-49 — gain = denrées distinctes en moins sur l'horizon), `mets-apprecies` (EF-26 — indice de popularité observée du mets,
  part × mets du même type servis ensemble, moyenné sur les services du même type de repas de la même saison par proximité
  calendaire de 28 jours, au moins 3 services et 20 % d'écart), `reemploi-surplus` (EF-48, voir ADR 0144). Une stratégie
  nouvelle s'ajoute au registre sans toucher les gestionnaires ; chacune déclare ce qu'elle lit (surplus, historique,
  candidats du bottin), et le recommandeur ne lit que cela.
- **Période et événements** : l'horizon part d'un jour (aujourd'hui par défaut) sur 1 à 28 jours (14 par défaut) ; les jours
  d'exception du cycle (événements, VF-08) sont **écartés** des propositions et publiés comme facteur (`evenements`) ; le site
  est celui du cycle (portée d'organisation, ADR 0101).
- **Bornes** fixes et publiées comme facteurs : 20 candidats par type de plat, 500 mets connus, 25 types de plat, 365 + 28
  jours d'historique, 100 surplus, 20 propositions. Au-delà des 500 mets ou des 25 types, `RecommandationTropVaste` (422) plutôt qu'un calcul
  partiel silencieux.
- **Admission** : `AdmissionRegles` rejoue le contrôle du cycle (`ControleCycle`) avec la proposition appliquée ; elle est
  admise si le nombre de violations **bloquantes** ne dépasse pas celui d'avant (une règle bloquante non évaluée compte pour
  une). Le facteur `reglesRespectees` l'atteste ; `reglesBloquantes` dit combien de règles ont été consultées.
- **Facteurs** (ADR 0104) : chaque proposition publie les siens (ex. `denreesAvant`, `denreesApres`, `denreesPartagees`,
  `indiceRemplace`, `indicePropose`, `servicesPropose`) ; le coût par portion (`coutRemplace`, `coutPropose`) s'ajoute
  seulement si la personne détient `cout.lire` sur le site.
- **Décision** (`POST …/recommandations/decisions`, `menu.ecrire`, `If-Match`) : le serveur **recalcule** les propositions
  et retrouve celle désignée par sa clé (stratégie, repas, mets remplacé et proposé, surplus, date) ; absente, elle est
  **périmée** (409). Acceptée et non datée, elle passe par `CycleMenus.composer` dans la même unité de travail — un cycle
  approuvé refuse (409). Refusée, elle exige un motif. La décision est enregistrée en **ajout seul**
  (`menu.decision_recommandation`, clé unique par cycle et proposition, RLS forcée), avec ses facteurs, les noms des mets
  et la version du cycle qui en résulte ; une proposition décidée n'est plus proposée.

## Conséquences

- **Positives** : résultat déterministe et reproductible (même cycle, mêmes données → mêmes propositions), donc vérifiable par
  la clé ; temps borné ; le moteur de règles n'est pas dupliqué ; aucune écriture automatique d'un cycle ; trace complète de
  qui a décidé quoi, sur quels facteurs.
- **Négatives** : le glouton ne voit pas les combinaisons (deux remplacements qui ne valent qu'ensemble) ; deux candidats à
  gain égal sont départagés par leur clé, pas par un critère métier ; le recalcul à la décision relit les sources.
- **Points ouverts** : les bornes et la stratégie par défaut deviendront des paramètres versionnés du tenant si l'exploitation
  le demande ; le refus n'alimente pas encore la pondération des stratégies (il exclut seulement la proposition) ; le motif
  exigé sur un choix recommandé composé à la main (EF-27, fiche 09) reste facultatif ; la simulation relève de VF-20.
