# ADR 0204 — Variante servie au repas du cycle ; coût par convive selon une stratégie du tenant, pondérée par la popularité

- **Statut :** Accepté · **Date :** 2026-12-24 · **Story :** [VF-89](../stories/VF-89.md) · **Exigences :** EF-11, EF-02, EF-23, EF-27
- **Complète, sans les réécrire :** [ADR 0121](0121-cout-previsionnel-par-convive-calcule-a-la-lecture.md) (« parts égales » devient
  une stratégie parmi d'autres), [ADR 0115](0115-gabarit-de-recette-substituts-declares-par-composante.md) (la variante est
  **servie** par le menu, plus seulement chiffrée par la fiche)
- **S'appuie sur :** [ADR 0126](0126-popularite-relative-parts-observees-et-composition-par-popularite.md) (popularité observée),
  [ADR 0170](0170-menu-du-jour-du-resident-et-repartition-par-popularite-dans-la-simulation.md) (part d'un mets par la popularité de
  son type), [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés),
  [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (aucune référence figée)

## Contexte

L'audit du 24 décembre 2026 relève trois écarts d'EF-11 :
1. un menu qui sert la **variante** d'un gabarit (le sauté au tofu plutôt qu'au poulet) est chiffré sur la composition **prévue** ;
2. la grille du cycle n'affiche pas le **coût par plat** (case « Afficher les coûts par plat » de la maquette 09) ;
3. le coût par convive partage le coût d'un repas à **parts égales** entre ses choix (ADR 0121), alors que la popularité observée
   est connue depuis VF-17. Un plat cher que peu de convives prennent pèse autant qu'un plat que presque tous prennent.

VF-88 chiffre déjà une variante sur la fiche (`cout.CoutsPublies`, même chiffrage que la fiche). Il manque l'endroit où le menu
**retient** la variante servie, et la façon de pondérer le coût par convive.

## Options

**Où vit la variante servie :**
1. Une **recette dérivée** créée à chaque variante : contraire à EF-02 (« sans créer de nouvelle recette ») ; elle encombrerait le
   bottin et l'unicité d'EF-01.
2. Une variante **choisie à la lecture** (paramètre du coût prévisionnel) : rien ne la garde ; la production et les besoins ne la
   verraient jamais ; aucune trace (EF-27).
3. **Une donnée du repas du cycle** : pour chaque mets du repas, les choix rang → denrée ; enregistrée et tracée avec les choix.

**Pondération du coût par convive :**
- (a) remplacer les parts égales par la popularité, pour tous : un tenant sans historique d'observations n'aurait plus de coût
  défendable, et le changement serait imposé ;
- (b) **une stratégie choisie par le tenant**, parmi celles que le logiciel offre, avec un **repli explicite** sur les parts égales
  quand la popularité d'un repas manque.

## Décision

**Option 3 et (b).**

**Variante servie.** `menu.domaine.valeur.VarianteServie` (rang → denrée, au plus 60 choix ; vide : composition prévue) est portée
par chaque repas du cycle (`VariantesRepas`), avec les choix. Le menu la valide par son port `VariantesMenu`, adossé au port publié
`recette.application.port.VariantesServies` :
- un mets en variante doit être parmi les choix du repas, une seule fois ;
- chaque choix doit être déclaré par la **version active** du gabarit (`ContenuVersion.admet`) ;
- au plus 500 variantes distinctes par cycle.

Composer un repas sans donner de variantes garde la variante des mets restés au repas : une recommandation (VF-19) ou un scénario
(VF-20) ne l'efface pas. La modification tracée porte les variantes avant et après (EF-27).

**Coût de la variante.** Le coût prévisionnel chiffre chaque mets **servi**. Un mets sans variante est chiffré comme avant
(`CoutsPublies`). Une variante l'est par `cout.application.port.CoutsVariantesPublies`, avec le même chiffrage que la fiche
(VF-88). Une variante que la version active ne prévoit plus n'est jamais comptée à 0 $ : le mets est « Non disponible »
(`VARIANTE_NON_PREVUE`) et le coût est partiel.

**Stratégie du coût par convive.** `menu.domaine.politique.PolitiqueCoutConvive` a deux implémentations :
- `parts-egales` : la règle de l'ADR 0121 ;
- `popularite-observee` : pour un repas dont la popularité est estimée, et dont chaque choix a un type de plat parmi au moins deux
  types offerts, la part d'un mets est la part observée de son type, partagée entre les mets de ce type et ramenée à un tout
  (`RepartitionObservee.ponderer`, la règle de l'ADR 0170). Sinon, **repli** sur les parts égales pour ce repas.

La part d'un mets sans coût n'est jamais redistribuée : le montant reste un minimum. Le tenant choisit la stratégie dans
`menu.parametres_cout`, une ligne par tenant, versionnée sous `If-Match`, consignée au journal de configuration, `menu.configurer`
sur tout le tenant. Sans choix, la stratégie est `parts-egales`. Une stratégie retenue que le logiciel n'offrirait plus est lue
comme `parts-egales` (`RegistreCoutConvive`).

**Facteurs publiés** (ADR 0104) :
- la stratégie retenue, le nombre de repas pondérés par la popularité et le nombre de repas aux parts égales ;
- pour chaque repas, sa pondération (`POPULARITE` ou `PARTS_EGALES`) ;
- pour chaque choix, son coût par portion, sa cause d'absence et sa part.

La grille du cycle tire le coût par plat de la même réponse : aucune route de plus.

## Conséquences

- EF-11 est servie sur ce qui est **réellement servi**, plat par plat, et la pondération est expliquée repas par repas.
- La popularité n'est lue que si la stratégie la lit : `parts-egales` garde le coût de lecture de l'ADR 0121.
- Une nouvelle stratégie (par exemple une pondération par les effectifs prévus) est une implémentation de plus de
  `PolitiqueCoutConvive`, inscrite au registre, sans changement du schéma ni du contrat.
- **Non livré** : les besoins en denrées (VF-09) et la fiche de production lisent encore la composition **prévue** d'un mets servi
  en variante. C'est une suite proposée : elle passerait par le même port `VariantesServies`.
