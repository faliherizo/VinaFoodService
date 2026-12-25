# ADR 0205 — Nouvelle version d'un cycle approuvé ; règles de composition figées à l'approbation

- **Statut :** Accepté · **Date :** 2026-12-24 · **Story :** [VF-90](../stories/VF-90.md) · **Exigences :** EF-18, EF-20, EF-21,
  EF-22, EF-27
- **Complète, sans les réécrire :** [ADR 0119](0119-regles-de-composition-strategies-du-logiciel-parametres-du-tenant.md) (règles de composition) et
  [ADR 0120](0120-cycle-de-menus-versionne-validation-par-une-autre-personne.md) (cycle versionné, validation par une autre personne) ;
  [ADR 0104](0104-recommandations-explicables-par-strategies.md) (contrôles expliqués)
- **S'appuie sur :** [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (portée d'organisation), [ADR 0005](0005-configuration-dynamique-par-catalogues.md)
  (types de site du tenant, aucune référence figée)

## Contexte

L'audit du 24 décembre 2026 relève deux écarts du cycle de menus :
1. un cycle **approuvé** ne peut plus changer : pour réviser un menu en service, il faut recréer le cycle à la main, sans lien avec
   le précédent ni trace de la révision (EF-18, EF-27) ;
2. les contrôles d'un cycle approuvé se recalculent selon les règles **actives**, si bien qu'un cycle validé hier peut paraître non
   conforme demain parce qu'une règle a changé (EF-20 à EF-22). Une règle ne peut pas non plus viser un type de site : la règle d'un
   camp éloigné s'applique à la cafétéria.

## Options

**Réviser un cycle approuvé :**
1. **Rouvrir** le cycle approuvé (retour en brouillon) : le menu en service n'a plus de version approuvée pendant la révision ; la
   validation précédente est perdue.
2. **Versions internes** au même agrégat (révisions numérotées sous un même identifiant) : toutes les lectures (prévision, besoins,
   production, coût) devraient choisir une révision ; changement de clé de toutes les tables du cycle.
3. **Un nouvel agrégat lié au précédent** (lignée : numéro, précédent, auteur, instant) : la précédente reste approuvée et servie
   jusqu'à l'approbation de la suivante, qui la fait passer à `REMPLACE`.

**Contrôler un cycle approuvé :**
- (a) toujours selon les règles actives ;
- (b) **selon un instantané** des règles qui ont validé le cycle, pris à l'approbation (contenu et version de chaque règle).

## Décision

**Option 3 et (b).**

**Nouvelle version.** `CycleMenus.nouvelleVersion(id, acte)` n'est permise que d'un cycle `APPROUVE` (`TransitionInvalide`
sinon). Elle reprend site, nom, durée, premier jour, journées d'exception, repas, variantes servies (ADR 0204) et mets recommandés,
en brouillon, version 0, avec sa `Lignee` (numéro précédent + 1, précédente, auteur, instant). Une seule nouvelle version par cycle :
vérification sous le verrou du tenant et contrainte `UNIQUE` sur la précédente (409 `menu.cycle.nouvelle-version-existante`).
Route `POST /api/v1/menu/cycles/{id}/nouvelle-version`, `menu.ecrire` sur le site du cycle.

**Remplacement.** L'approbation de la nouvelle version fait passer la précédente encore approuvée à `REMPLACE`, dans la même unité
de travail. Un cycle remplacé est consultable, ni modifiable, ni dérivable (`EtatCycle.seReprend()`).

**Portée d'une règle.** Une règle porte au plus un `typeSiteId`, un type de site **en vigueur** du tenant lu par `organisation`
(port publié `TypesSitePublies`) ; sans portée, elle vise tous les sites. Le type du site du cycle est lu par le port publié
`RepertoireInstallations`, et seulement si une règle active a une portée (`ReglesApplicables`).

**Règles figées.** L'approbation enregistre `ReglesFigees` : l'instant et, pour chaque règle active qui vise le site, son contenu et
sa version (`menu.regle_figee`). Les contrôles d'un cycle approuvé ou remplacé appliquent cet instantané ; ceux d'un cycle non approuvé
appliquent les règles actives. La réponse publie `reglesFigeesLe` ; l'écran dit lesquelles sont appliquées.

## Conséquences

- Le menu en service garde toujours une version approuvée ; la révision est tracée (lignée, journal des modifications).
- Les lectures existantes (prévision, besoins, production, coût) ne changent pas : elles lisent le cycle demandé. Choisir
  automatiquement la version en vigueur d'une lignée pour une date reste hors périmètre.
- Un cycle approuvé avant VF-90 n'a pas d'instantané : il est contrôlé selon les règles actives (hypothèse consignée).
- Plusieurs types de site par règle : une table de portée à la place de la colonne, sans changement du contrat de contrôle.
