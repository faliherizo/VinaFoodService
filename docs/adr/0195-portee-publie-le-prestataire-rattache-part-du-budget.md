# ADR 0195 — La portée publie le prestataire rattaché : lectures du budget restreintes à la part du prestataire

- **Statut :** Accepté (hypothèse de travail, Q-34 ouverte) · **Date :** 2026-12-22 · **Story :** [VF-75](../stories/VF-75.md) ·
  **Exigences :** EF-51, EF-52, EF-53, ENF-24
- **Amende, sans les réécrire :** [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (la portée publie
  aussi la part du budget), [ADR 0173](0173-budget-par-prestataire-borne-a-sa-periode-de-service.md) (« Non livré dans VF-45 » :
  le filtre par prestataire est livré, la portée datée ne l'est pas)
- **Suit le modèle de :** [ADR 0139](0139-perimetre-de-la-tarification-fournisseur-et-sites.md) (fournisseur rattaché)

## Contexte

Depuis VF-45, un site peut avoir plusieurs budgets dans un exercice, un par prestataire, chacun borné à sa période de service, et
chaque écriture est attribuée au budget dont la période couvre sa date (ADR 0173). La portée d'un utilisateur rattaché à un
prestataire ne publie pourtant que des **sites** (ADR 0101) : elle ne dit pas **quel** prestataire. Sur un site de sa portée, une
personne du prestataire B voit donc :
- le budget et les écritures de son prédécesseur A ;
- la consommation du site entier, toutes attributions comprises ;
- les saisies du prévisionnel hebdomadaire de A (la dernière saisie d'une semaine l'emporte, quel qu'en soit l'auteur) ;
- l'indicateur `BUDGET` du tableau de bord et les alertes de budget calculés sur le site entier (VF-41, VF-52).

C'est une fuite entre organisations (ENF-24) et un écart à EF-52 (« donner au prestataire **son** budget »).

## Options

**Où résoudre le prestataire :**
1. Un paramètre du client (`?prestataire=`) imposé par l'écran : refusé, le client choisirait sa portée.
2. Un port de l'organisation de l'utilisateur appelé par la finance à chaque lecture : une lecture de plus, et un second chemin de
   résolution à tenir cohérent avec celui des permissions.
3. **Porter le rattachement dans les permissions effectives**, résolues une fois par requête par `identite`, comme le fournisseur
   (ADR 0139).

**Comment le publier :**
- (i) une méthode facultative de `PorteeUtilisateur` qui rend le prestataire ou rien : refusé, l'absence (jamais résolue, ou
  implémentation qui l'oublie) ouvrirait le site entier ;
- (ii) **une part positive à trois états, publiée par un port dédié sans implémentation par défaut**.

**Ce qu'est la part du prestataire :**
- (a) les jours de ses affectations datées au site ;
- (b) **les jours couverts par les périodes de ses propres budgets** : l'attribution de VF-45, déjà celle de la consommation filtrée.

**Saisies du prévisionnel :** une saisie n'a pas d'auteur organisationnel ; deux prestataires d'une semaine de transition lisent la
même dernière saisie.
- (s1) restreindre les saisies aux semaines où il dessert le site : la semaine de transition reste partagée ;
- (s2) **attribuer chaque saisie au prestataire qui l'écrit**, et ne lui rendre que les siennes.

**Lecture publiée au pilotage :**
- (α) **la part est un paramètre explicite du port publié par la finance**, résolue par l'adaptateur du pilotage ;
- (β) l'adaptateur publié de la finance lit lui-même la portée de la requête : la dépendance est cachée, et un appel hors requête
  rendrait le site entier.

## Décision

**Option 3, (ii), (b), (s2) et (α).**

**Résolution (identite, commun).**
- `PermissionsEffectivesVue.rattachement` est un type scellé : `NonResolu` (appartenance non lue), `Aucun` (appartenance lue,
  aucune organisation partenaire : le donneur d'ordre), `Fournisseur(organisation)` ou `Prestataire(organisation)`. Les rattachements
  sont **exclusifs** par construction.
- Les permissions construites sans rattachement, et `PermissionsEffectivesVue.aucune()`, sont `NonResolu` : utilisateur inconnu ou
  inactif, jeton de la plateforme, abonné désactivé, administrateur initial sans attribution. `Aucun` n'est posé que par une
  donnée positive : la lecture des attributions (`AccesLectureAdaptateur`) puis celle de l'appartenance, vide
  (`ResoudrePermissionsGestionnaire`), par `duDonneurDOrdre()`.
- Un utilisateur rattaché à une organisation partenaire qui **n'est pas un fournisseur** est rattaché comme prestataire. La nature
  d'un partenaire n'a que deux valeurs (`PRESTATAIRE`, `FOURNISSEUR`) ; une organisation inconnue est donc traitée en prestataire,
  sans site desservi : échec fermé.
- Le rattachement est résolu en base à chaque requête, jamais lu du jeton ni d'un paramètre.
- La **part du budget** (`PartBudget`) en dérive : `SiteEntier` (rattachement `Aucun`), `DuPrestataire(id)` ou `Aucune`
  (fournisseur, `NonResolu`). Elle est publiée par `PartBudgetUtilisateur.partBudget()`, méthode **abstraite** : l'adaptateur du
  jeton rend `Aucune` sans permissions dans l'authentification, et les permissions non résolues mènent aussi à `Aucune`.
- `PartBudget` est une valeur du domaine partagé (`commun.domaine.valeur`) et non une vue : elle porte une règle (`voit`), la
  finance et le pilotage la reçoivent, et `commun.application.vue` n'admet que des records alors qu'elle est un type scellé.
- Deux règles ArchUnit : `partDuBudgetSansDefautOuvert` refuse toute méthode d'interface rendant une `PartBudget` avec une
  implémentation par défaut ; `siteEntierCreeParDesClassesNommees` limite toute création de `SiteEntier` (appel ou référence de
  constructeur) à `PermissionsEffectivesVue`, `ConfigurationComptabilite` (compte de service des pièces comptables) et
  `CriteresBudgets.pourControleInterne` ; un essai montre qu'elle signale une classe hors de cette liste.
- Les permissions effectives étant la clé de regroupement de l'émission des avis d'alertes, deux prestataires aux mêmes sites ne
  partagent plus un même calcul ; chaque calcul s'exécute sous ses permissions et résout donc sa part.

**Part du prestataire (finance).**

| Lecture | Ce qu'il voit | Autre prestataire du même site |
|---|---|---|
| Liste des budgets | ses budgets seulement | absents |
| Détail, révision, approbation d'un budget | le sien | 404 `finance.budget.introuvable` (règle existante d'un budget hors portée) |
| Saisie d'un budget | pour son prestataire seulement | 400 `finance.budget.prestataire-non-affecte` (même réponse qu'un prestataire non affecté) |
| Consommation (écran des budgets) | ses budgets, et les seules écritures que leurs périodes couvrent ; ni le non attribué, ni le total du site ; un site sans budget à lui a un réalisé et un engagé nuls | un filtre `prestataire` qui le désigne rend une liste vide |
| Journal des écritures, comptes à payer | les écritures et factures datées dans la période d'un de ses budgets du site | absentes |
| Prévisionnel hebdomadaire, lecture | le réalisé des jours couverts par ses budgets ; **ses propres saisies** (la dernière des siennes pour chaque semaine) | absentes, même pour la semaine de transition |
| Prévisionnel hebdomadaire, saisie | une semaine qui touche l'une de ses affectations au site ; la saisie porte son prestataire, fixé par le serveur | 404 `finance.site.introuvable` pour une semaine hors de ses affectations |
| Références de l'écran | lui seul comme prestataire, sur ses sites | absent |
| Consommation publiée (indicateur `BUDGET`, alertes et avis de budget) | la somme de ses budgets approuvés et des écritures qu'ils couvrent ; facteurs `BUDGET_ANNUEL`, `BUDGET_AU_JOUR`, `REALISE`, `ENGAGE`, `DISPONIBLE` de sa part ; `SITES_SANS_BUDGET` compte les sites de sa portée sans budget approuvé à lui | absent |

- Le **donneur d'ordre** garde la vue du site entier, toutes attributions, y compris son filtre facultatif par prestataire. Ses
  propres saisies du prévisionnel ne portent aucun prestataire. Pour chaque site et semaine, il lit :
  - sa propre dernière saisie, si elle est plus récente que celles de tous les prestataires : elle vaut pour le site entier ;
  - sinon, la **somme de la dernière saisie de chaque prestataire** : en semaine de transition, chacun prévoit ses jours de service,
    et la saisie de l'un ne cache plus celle de l'autre. Une saisie du donneur d'ordre plus ancienne que l'une d'elles est écartée :
    un prestataire a parlé depuis, et additionner un total de site à des parts compterait deux fois.
  - Les saisies antérieures à VF-75 (sans prestataire) se lisent comme les siennes.
- **Sans part** (`Aucune`) : toute lecture du budget est refusée en amont (`finance.budget.hors-portee`), les adaptateurs lient un
  prestataire nul qui ne retient rien, et la consommation publiée rend une liste vide. Un fournisseur n'atteint pas ces lectures :
  il n'en détient pas les permissions (403), la part n'est qu'une défense de plus.
- La restriction s'écrit en base pour les listes paginées (condition sur le prestataire du budget, `exists` corrélé sur
  `finance.budget` pour les écritures et les factures, condition sur `prestataire_id` pour les saisies), et en mémoire pour les
  lectures agrégées déjà composées (attribution de VF-45).
- Les lectures du donneur d'ordre gardent leurs requêtes : la condition ajoutée est court-circuitée par un drapeau lié
  (`:toutPrestataire = true or …`).
- Le contrôle interne (pièces comptables, import du budget comptable, chevauchement des périodes à la saisie) lit le site entier
  par une fabrique nommée (`Criteres….pourControleInterne`).

**Saisies existantes du prévisionnel.** La colonne `finance.previsionnel_saisi.prestataire_id` est ajoutée par un nouveau
changeset, sans reprise : les saisies antérieures n'ont aucun prestataire et ne sont plus lues que par le donneur d'ordre. Les
reprendre d'après les affectations de leur date attribuerait la semaine de transition au hasard. La clé primaire
`(locataire_id, site_id, lundi, saisi_le)` ne comprend pas le prestataire : deux saisies de la même semaine, par deux prestataires, à
la même microseconde, se heurteraient (refus d'écriture, aucune fuite).

**Accusés des alertes de budget.** La clé d'un accusé (`type:BUDGET:budget:repère`) couvrait la mesure du site entier ; la mesure de
la part d'un prestataire en est une autre. Le repère d'une alerte de la part porte donc son prestataire (`2026-07/<prestataire>`) ;
celui du donneur d'ordre est inchangé.

**Portée datée (site quitté, budgets passés) : non livrée.** Elle demanderait d'établir qu'une personne **détenait** la lecture des
budgets sur un site à une date passée. Or :
- les attributions de rôles (`identite.attribution`) ne sont pas datées : une attribution limitée à une installation peut avoir été
  retirée ou changée depuis, et rien ne dit ce qu'elle était alors ;
- le rattachement d'un utilisateur à son organisation n'est pas daté non plus : une personne passée de A à B verrait les budgets de A ;
- la portée est un instantané « au jour » partagé par tous les modules et par l'émission des avis. Une portée datée change ce contrat
  au socle.

Ouvrir les budgets passés sur la seule foi du rattachement d'aujourd'hui pourrait donc fuir des données ; rien de partiel n'est livré.
Un site quitté sort toujours de la portée avec ses budgets passés (comportement de VF-45, inchangé).

## Conséquences

- (+) EF-52 est servie au sens strict : le prestataire voit son budget, son écart et son réalisé. Les essais établissent qu'il ne voit
  ni le budget, ni les écritures de la période, ni les saisies du prévisionnel de son prédécesseur sur le même site, y compris la
  semaine de transition.
- (+) Le fournisseur et le prestataire suivent le même modèle de portée : une seule résolution par requête, des rattachements
  exclusifs.
- (+) Refus par défaut : le site entier exige que l'appartenance ait été lue ; des permissions non résolues (utilisateur inconnu,
  jeton de la plateforme, abonné désactivé, administrateur initial sans attribution) ne donnent aucune part. Une implémentation qui
  oublie la part ne compile pas ; une implémentation par défaut, ou une création de `SiteEntier` hors des classes nommées, est
  refusée par l'essai d'architecture.
- (+) Les alertes et avis de budget suivent la même part sans toucher au calcul des alertes : le pilotage passe la part à la finance.
- (−) **Accusés** : un accusé du prestataire ne tait pas l'alerte du donneur d'ordre, ni l'inverse ; un accusé donné par une
  personne d'un prestataire avant VF-75 (mesure du site entier) ne vaut pas pour sa part, dont l'alerte réapparaît une fois.
- (−) Sans budget à lui sur un site, un prestataire ne voit aucune écriture de ce site, même celles de ses propres jours de service :
  l'attribution de VF-45 passe par les budgets. Hypothèse de travail consignée (Q-34) : la saisie d'un budget, même en brouillon,
  ouvre sa part.
- (−) **Oracle résiduel** : à la saisie de son budget, un prestataire dont la période chevauche celle du budget d'un autre
  prestataire du même site reçoit `finance.budget.periodes-chevauchantes` (400). Il apprend qu'un budget couvre ces dates, sans
  montant ni auteur ; accepté, le contrôle d'intégrité du site (ADR 0173) l'exige.
- (−) La consommation publiée d'un prestataire lit les cumuls par jour au lieu des cumuls par site (une requête agrégée plus fine,
  bornée à 200 sites × 366 jours) ; la lecture du donneur d'ordre est inchangée.
- (−) Les saisies du prévisionnel antérieures à VF-75 ne sont plus visibles du prestataire qui les a écrites (aucune reprise).
- (−) Au prévisionnel, le donneur d'ordre qui veut fixer le total d'une semaine où des prestataires ont saisi doit saisir après eux ;
  une saisie de prestataire postérieure remplace son total par la somme des parts.
- (−) Une période de budget saisie au-delà des jours réellement servis attribue au prestataire les écritures de ces jours : la
  période fait foi (ADR 0173).
- **Point ouvert (R1, hors périmètre)** : le site entier se déduit de l'absence de rattachement à une organisation partenaire. Un
  marqueur positif du donneur d'ordre (organisation du tenant) pour toute la portée relève du socle (ADR 0101) ; il est consigné en
  Q-34 (suite).
- **Si le client répond autrement** :
  - part selon les affectations plutôt que les budgets : seule la condition de la restriction change (affectations au lieu des
    périodes) ;
  - saisies du prévisionnel partagées entre prestataires d'une semaine : lire la dernière saisie sans condition d'auteur ;
  - consultation des sites quittés exigée : dater les attributions de rôles et le rattachement, puis publier une portée datée au
    socle (nouvel ADR).
