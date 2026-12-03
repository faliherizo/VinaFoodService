# ADR 0040 — Édition concurrente : verrou optimiste versionné, `ETag` / `If-Match`, 409 nommant l'auteur

- **Statut :** Accepté (27 novembre 2026) · **Sert :** EF-03 (DV-2.2) · **Story :** [VM-03](../stories/VM-03.md)

## Contexte
EF-03 exige qu'un dossier se consulte pendant qu'un autre utilisateur l'édite et que l'édition concurrente soit détectée. Le
critère d'acceptation : la seconde écriture concurrente reçoit **409 nommant l'auteur de la version courante**. La séquence S2
du dossier d'analyse prévoit déjà `If-Match` sur l'enregistrement d'une intervention. Aucun agrégat livré ne porte de version :
la dernière écriture écrase silencieusement la précédente (« lost update »). Tous les modules à venir (`intervention`, notes,
listes de travail, règles de dépistage) auront le même besoin : le mécanisme doit être commun et appliqué de la même façon partout.

## Options
1. **Verrou pessimiste** (réservation d'un dossier à l'ouverture, libération à l'enregistrement ou à expiration) : bloque la
   lecture ou exige un état de réservation ; une session abandonnée garde le dossier ; contredit « la lecture reste possible ».
2. **Verrou optimiste, version dans le corps** de la requête : simple, mais chaque DTO de modification porte un champ technique
   et rien n'oblige un client à l'envoyer.
3. **Verrou optimiste, version en `ETag` à la lecture et `If-Match` à l'écriture** (RFC 9110 §13.1.1), contrôlé par le domaine et
   garanti par la base (`UPDATE … WHERE version = :lue`).
4. Verrou optimiste JPA `@Version` seul : ne couvre pas les adaptateurs `JdbcClient` livrés, et l'exception
   `OptimisticLockException` ne dit pas qui a écrit.

## Décision
**Option 3**, mécanisme transversal dans `commun` :

- **Domaine** (`commun.domaine.valeur`) : `VersionAgregat` (0 à la création, +1 à chaque modification), `Modification` (version
  lue, auteur, instant fourni par l'`Horloge`), `Revision` (version courante, auteur, instant) ; `Revision#succeder` refuse une
  modification préparée sur une autre version par `ModificationConcurrente` (code `commun.conflit.modification-concurrente`).
- **Persistance** : colonnes `version`, `modifie_par` (sujet), `modifie_le` ajoutées par un **nouveau** changeset ; l'écriture est
  conditionnelle (`WHERE version = :lue`) : deux transactions parties de la même version ne peuvent pas réussir toutes deux ; 0
  ligne modifiée ⇒ relecture de la révision courante et `ModificationConcurrente`.
- **HTTP** : la lecture d'une ressource rend `ETag: "<version>"` (et `version` dans le corps des listes) ; la modification exige
  `If-Match: "<version>"`. `VersionTraducteur` (commun) lit et écrit l'en-tête.
- **Statuts** : `If-Match` absent, vide ou `*` (« n'importe quelle version ») ⇒ **428** `commun.conflit.version-requise`
  (RFC 6585 : toute modification aveugle est refusée) ; en-tête illisible (étiquette faible `W/`, liste, texte) ⇒ **400** sur le
  champ `If-Match` ; version périmée ⇒ **409** (et non 412) ; catalogue absent du tenant ⇒ 404, même si l'écriture conditionnelle
  ne trouve aucune ligne.
  Le 412 de RFC 9110 suppose un échec de précondition sans corps métier ; le critère de l'appel d'offres (qui fait foi sur le
  besoin) exige 409 et un corps qui nomme l'auteur : il s'agit d'un **conflit d'état** au sens de RFC 9110 §15.5.10.
- **Corps du 409** (RFC 9457) : `code`, `auteur` (nom affiché de l'auteur de la version courante, résolu par le port commun
  `AnnuaireAuteurs`, implémenté par `identite` ; « une autre personne » si aucun compte ne porte ce sujet) et `modifieLe` (instant
  ISO 8601). Ni sujet, ni contenu de la version courante, ni numéro de version : le client relit la ressource (permission de
  lecture vérifiée) pour comparer.
- **Traduction centralisée** dans `TraitementErreursController` : aucun module n'écrit son propre traitement du conflit.
- **Journal de configuration** (MT-05) : la version lue est retirée du contenu journalisé, comme le tenant et l'acteur ;
  donnée technique du verrou, elle ferait apparaître un écart à chaque version. La version de l'agrégat reste lisible en base.
- `ModificationConcurrente` porte des types neutres (sujet, instant) : les exceptions du domaine commun ne dépendent pas de ses
  objets valeur (aucun cycle entre paquets).

## Conséquences
- Un module qui rend un agrégat modifiable ajoute la `Revision` à l'agrégat, les trois colonnes, l'écriture conditionnelle,
  l'`ETag` à la lecture et `If-Match` à la modification ; le reste est commun. Pilote : libellés d'un catalogue (VM-03).
- Les clients qui modifient sans `If-Match` reçoivent 428 : c'est voulu (aucune écriture aveugle). Les autres routes de
  modification du référentiel (valeurs) restent sans version tant que leur story ne les migre pas : écart connu, consigné dans VM-03.
- Le nom de l'auteur est divulgué à une personne qui a la permission d'écrire la même ressource : renseignement professionnel,
  nécessaire à la coordination (EF-03), jamais un renseignement de santé.
- Le contrôle reste sûr sous concurrence réelle (écriture conditionnelle en base), démontré par un test d'intégration Testcontainers.
