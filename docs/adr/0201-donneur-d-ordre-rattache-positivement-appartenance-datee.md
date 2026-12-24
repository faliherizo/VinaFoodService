# ADR 0201 — Donneur d'ordre rattaché positivement ; appartenance aux organisations datée

- **Statut :** Accepté · **Date :** 2026-12-23 · **Story :** [VF-85](../stories/VF-85.md) · **Exigences :** ENF-11, ENF-24, EF-52
- **Complète, sans les réécrire :** [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (« Rattachement » :
  le donneur d'ordre n'est plus l'absence d'organisation partenaire), [ADR 0195](0195-portee-publie-le-prestataire-rattache-part-du-budget.md)
  (« Résolution » : `Aucun` devient `DonneurDOrdre`, positif ; point ouvert R1 et premier pas de la « portée datée »)

## Contexte

Depuis VF-01c, un utilisateur sans ligne dans `identite.appartenance_organisation` relève du donneur d'ordre : ses rôles valent sur
tout le tenant et, depuis VF-75, il lit le site entier des budgets. L'ADR 0195 a fait de la part du budget une valeur positive, mais
le donneur d'ordre reste **déduit d'une absence** : la lecture de l'appartenance a eu lieu et n'a rien trouvé. Une appartenance
perdue (ligne retirée, reprise incomplète, compte provisionné par SCIM que personne n'a rattaché) donne donc la vue la plus large.

L'appartenance n'est pas non plus datée : une ligne par utilisateur, remplacée sur place. On ne sait ni depuis quand une personne
travaille pour un prestataire, ni pour qui elle travaillait avant ; la portée ne peut suivre que l'état du moment.

## Options

**Marqueur du donneur d'ordre :**
1. Une **organisation de nature « donneur d'ordre »** dans `organisation.partenaire`, une par tenant, créée à l'inscription : le
   tenant apparaîtrait dans sa propre liste de partenaires, il faudrait l'exclure des affectations, des listes de prestataires et de
   fournisseurs, de la création par l'écran, et garantir son unicité ; la résolution lirait un module de plus pour reconnaître le cas
   le plus large.
2. Un drapeau sur l'utilisateur (`identite.utilisateur.donneur_ordre`) : positif, mais non daté, et distinct de l'appartenance qu'il
   doit exclure (deux sources à tenir exclusives).
3. **Une appartenance au donneur d'ordre** : une ligne de la même table que les appartenances aux partenaires, sans partenaire,
   marquée `donneur_ordre`. Le donneur d'ordre est le tenant lui-même (ADR 0004) : nul besoin d'une organisation pour le désigner.

**Absence d'appartenance :**
- (a) portée des rôles restreinte à aucun site (comme une organisation qui ne dessert rien) ;
- (b) **aucune permission** : la personne n'est d'aucune organisation, elle ne fait rien.

**Datation :**
- (i) dates saisies par l'administratrice (passées ou futures) ;
- (ii) **dates posées par le serveur au jour de l'horloge** : on ne réécrit jamais le passé.

**Lecture d'une date passée** (portée et part selon l'appartenance de cette date) :
- (α) la livrer maintenant ;
- (β) **livrer l'appartenance datée et la résolution au jour, différer la lecture passée**.

## Décision

**Option 3, (b), (ii) et (β).**

**Rattachement positif.**
- `identite.appartenance_organisation` devient l'historique des appartenances : clé `(locataire_id, id)`, `donneur_ordre` (défaut
  `false`), `partenaire_id` nul si et seulement si `donneur_ordre`, période `[debut, fin)`, au plus une période sans fin par
  utilisateur (index unique partiel), jamais de période vide.
- `PermissionsEffectivesVue.Rattachement` : `DonneurDOrdre` (remplace `Aucun`), `Fournisseur`, `Prestataire`, `SansAppartenance`,
  `NonResolu`. Seul `DonneurDOrdre` donne `PartBudget.SiteEntier`. `AccesLectureAdaptateur` (attributions) ne pose plus aucun
  rattachement ; seul `ResoudrePermissionsGestionnaire` le pose, d'après l'appartenance **en vigueur au jour**.
- **Sans appartenance en vigueur** (jamais rattaché, rattachement terminé, pas encore commencé) : `SansAppartenance`, **aucune
  permission**, part `Aucune`. L'administrateur initial (MT-01) garde `identite.lire` et `identite.administrer`, et eux seuls : il peut
  toujours rattacher les comptes, **le sien compris** — il peut donc se rattacher lui-même au donneur d'ordre, comme il peut déjà
  s'attribuer un rôle tant qu'il est seul (MT-01) ; ce pouvoir est antérieur à cette décision et reste journalisé.
- Une appartenance à un partenaire garde la règle de l'ADR 0101/0107/0139/0195 : rôles restreints aux sites desservis au jour, sans
  `identite.*`, fournisseur ou prestataire selon la nature.
- Un compte inscrit par l'administratrice ou provisionné par SCIM naît **sans appartenance** : on le rattache explicitement.
  L'inscription d'un tenant (ADR 0106) ne crée ni compte ni organisation : rien à ajouter au gabarit.

**Datation.**
- Les dates sont celles du **jour de l'horloge** (`Horloge.aujourdhui`, comme les affectations publiées par `organisation`) :
  - un changement de cible termine la période en cours ce jour et en ouvre une nouvelle ce jour ;
  - une période ouverte le jour même est **corrigée** (même ligne, nouvelle cible) ;
  - la même cible ne change rien ;
  - la fin du rattachement (`DELETE`) termine la période en cours ce jour, ou retire celle ouverte ce jour.
- Ces règles sont celles du domaine (`SuccessionAppartenances`). La base garde les invariants (unicité de la période en cours,
  `fin > debut`, cible exclusive) ; une écriture qui trouve la période en cours déjà changée est refusée (409
  `identite.appartenance.modifiee`).
- La demande ne porte aucune date : aucun rattachement rétroactif ni anticipé, aucune assignation de masse.

**Migration.** Deux changesets nouveaux, avec retour arrière, sans toucher aux changesets publiés :
- `vf85-appartenance-datee` date les appartenances existantes (début = jour civil de la plateforme de leur dernière modification :
  seul fait connu ; avant, rien n'est affirmé) ;
- `vf85-reprise-donneur-ordre` rattache **explicitement** au donneur d'ordre chaque utilisateur qui n'avait aucune appartenance
  (début = jour civil de la plateforme de son inscription) : c'est l'état que le code supposait, désormais écrit.
- Les jours sont lus dans le **fuseau de l'horloge de la plateforme** (paramètre Liquibase `fuseau_plateforme`, valeur de
  `vinafood.fuseau-horaire`, ADR 0198), comme le jour de résolution : un compte inscrit le soir n'est pas daté du lendemain, ce qui
  le priverait de tout accès jusqu'à minuit.
- La reprise des lignes existantes lève la RLS forcée le temps de sa transaction (`NO FORCE`, puis `FORCE`) pour dater **toutes**
  les lignes, même celles d'un tenant absent du registre : sans quoi la nouvelle clé primaire échouerait sur un identifiant nul. Le
  rattachement des autres utilisateurs au donneur d'ordre s'exécute tenant par tenant, sous la portée RLS de chaque tenant inscrit
  (le propriétaire d'une base gérée n'est pas dispensé de la RLS forcée). Les jeux publiés qui écrivent la table sans les nouvelles colonnes restent valides par les défauts
  (`gen_random_uuid()`, jour civil de la plateforme, `donneur_ordre = false`, côté fermé).
- Le retour arrière d'un SQL formaté est découpé par Liquibase à chaque point-virgule, bloc `DO` compris : il lève la RLS forcée
  le temps de sa transaction (`NO FORCE`, puis `FORCE`), au lieu de boucler sur les tenants.
- **Déploiement : arrêt puis redémarrage**, pas de déploiement progressif : la clé `(locataire_id, utilisateur_id)` disparaît, et une
  instance de l'ancienne version échouerait (500, côté fermé) sur l'historique. Le compte de démonstration inscrit plus tard par
  `traiteur` est rattaché par un changeset du contexte `demo`.

**Lecture d'une date passée : non livrée (β).** La portée et la part publiées sont celles **du jour** ; une appartenance qui commence
ou finit change la portée ce jour-là, exactement. Lire une semaine passée selon l'appartenance de cette semaine demande encore :
- des **attributions de rôles datées** (elles ne le sont pas : `identite.attribution`) ;
- une **portée datée au socle** (`PorteeUtilisateur`, `PartBudgetUtilisateur` « à une date », partagés par tous les modules et par
  l'émission des avis) ;
- la règle d'un budget dont la période chevauche le début de l'appartenance (montant annuel non découpé).

Les dates enregistrées par cette décision en sont la première donnée.

## Conséquences

- (+) Refus par défaut : le site entier exige un fait positif, daté et journalisé ; la perte d'une ligne ferme l'accès au lieu de
  l'élargir.
- (+) Historique des appartenances : on sait pour qui une personne a travaillé et quand ; la portée change au jour exact.
- (+) Aucun nouveau module lu à la résolution du donneur d'ordre ; une seule lecture indexée de l'appartenance par requête.
- (−) **Comptes nouveaux** (écran, SCIM, invitation) : sans aucune permission avant leur rattachement ; l'administratrice doit le
  faire, l'écran le dit. Un réglage « rattachement par défaut des comptes provisionnés » reste à décider si un client le demande.
- (−) `DELETE …/organisation` change de sens : il ne rend plus le donneur d'ordre, il retire tout accès (outillage e2e et pentest
  adapté).
- (−) Le début des appartenances reprises est le jour de leur dernière modification, et celui des donneurs d'ordre repris le jour de
  l'inscription du compte : approximations assumées, sans effet tant que la lecture passée n'est pas livrée.
- (−) Deux changements simultanés du rattachement d'une même personne : l'un est refusé (409), à reprendre — sauf deux
  corrections de la période ouverte le jour même, où la dernière l'emporte (une seule période, état cohérent).
- **Si la lecture passée est demandée** : dater les attributions de rôles, publier une portée « à une date » au socle, puis borner la
  part du prestataire à ses jours d'appartenance (nouvel ADR).
