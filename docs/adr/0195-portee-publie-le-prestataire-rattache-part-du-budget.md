# ADR 0195 — La portée publie le prestataire rattaché : lectures du budget restreintes à la part du prestataire

- **Statut :** Accepté (hypothèse de travail, Q-34 ouverte) · **Date :** 2026-12-22 · **Story :** [VF-75](../stories/VF-75.md) ·
  **Exigences :** EF-51, EF-52, EF-53, ENF-24
- **Amende, sans les réécrire :** [ADR 0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) (la portée publie
  aussi le prestataire), [ADR 0173](0173-budget-par-prestataire-borne-a-sa-periode-de-service.md) (« Non livré dans VF-45 » :
  le filtre par prestataire est livré, la portée datée ne l'est pas)
- **Suit le modèle de :** [ADR 0139](0139-perimetre-de-la-tarification-fournisseur-et-sites.md) (fournisseur rattaché)

## Contexte

Depuis VF-45, un site peut avoir plusieurs budgets dans un exercice, un par prestataire, chacun borné à sa période de service, et
chaque écriture est attribuée au budget dont la période couvre sa date (ADR 0173). La portée d'un utilisateur rattaché à un
prestataire ne publie pourtant que des **sites** (ADR 0101) : elle ne dit pas **quel** prestataire. Sur un site de sa portée, une
personne du prestataire B voit donc :
- le budget et les écritures de son prédécesseur A ;
- la consommation du site entier, toutes attributions comprises ;
- l'indicateur `BUDGET` du tableau de bord et les alertes de budget calculés sur le site entier (VF-41, VF-52).

C'est une fuite entre organisations (ENF-24) et un écart à EF-52 (« donner au prestataire **son** budget »).

## Options

**Où résoudre le prestataire :**
1. Un paramètre du client (`?prestataire=`) imposé par l'écran : refusé, le client choisirait sa portée.
2. Un port de l'organisation de l'utilisateur appelé par la finance à chaque lecture : une lecture de plus, et un second chemin de
   résolution à tenir cohérent avec celui des permissions.
3. **Porter le prestataire rattaché dans les permissions effectives**, résolues une fois par requête par `identite`, et le publier par
   `PorteeUtilisateur.prestataireRattache()`, exactement comme le fournisseur (ADR 0139).

**Ce qu'est la part du prestataire :**
- (a) les jours de ses affectations datées au site ;
- (b) **les jours couverts par les périodes de ses propres budgets** : l'attribution de VF-45, déjà celle de la consommation filtrée.

**Lecture publiée au pilotage :**
- (α) chaque appelant (indicateur, alertes, avis) passe le prestataire ;
- (β) **l'adaptateur publié de la finance lit lui-même la portée de la requête** : aucun appelant ne peut l'oublier.

## Décision

**Option 3, (b) et (β).**

**Résolution (identite).**
- Un utilisateur rattaché à une organisation partenaire qui **n'est pas un fournisseur** porte cette organisation comme prestataire
  rattaché (`PermissionsEffectivesVue.prestataire`). La nature d'un partenaire n'a que deux valeurs (`PRESTATAIRE`, `FOURNISSEUR`) ;
  une organisation inconnue est donc traitée en prestataire, sans site desservi : échec fermé.
- Le prestataire est résolu en base à chaque requête, jamais lu du jeton ni d'un paramètre. Le donneur d'ordre n'en porte aucun.
- Les permissions effectives étant la clé de regroupement de l'émission des avis d'alertes, deux prestataires aux mêmes sites ne
  partagent plus un même calcul.

**Part du prestataire (finance).** Pour un utilisateur qui porte un prestataire rattaché :

| Lecture | Ce qu'il voit | Autre prestataire du même site |
|---|---|---|
| Liste des budgets | ses budgets seulement | absents |
| Détail, révision, approbation d'un budget | le sien | 404 `finance.budget.introuvable` (règle existante d'un budget hors portée) |
| Saisie d'un budget | pour son prestataire seulement | 400 `finance.budget.prestataire-non-affecte` (même réponse qu'un prestataire non affecté : aucun oracle) |
| Consommation (écran des budgets) | ses budgets, et les seules écritures que leurs périodes couvrent ; ni le non attribué, ni le total du site ; un site sans budget à lui a un réalisé et un engagé nuls | un filtre `prestataire` qui le désigne rend une liste vide |
| Journal des écritures, comptes à payer | les écritures et factures datées dans la période d'un de ses budgets du site | absentes |
| Prévisionnel hebdomadaire | le réalisé des jours couverts par ses budgets ; les saisies des semaines où il desservait le site (ses affectations : une saisie est l'acte du prestataire qui dessert, même sans budget) | absentes |
| Références de l'écran | lui seul comme prestataire, sur ses sites | absent |
| Consommation publiée (indicateur `BUDGET`, alertes et avis de budget) | la somme de ses budgets approuvés et des écritures qu'ils couvrent ; facteurs `BUDGET_ANNUEL`, `BUDGET_AU_JOUR`, `REALISE`, `ENGAGE`, `DISPONIBLE` de sa part ; `SITES_SANS_BUDGET` compte les sites de sa portée sans budget approuvé à lui | absent |

- Le **donneur d'ordre** garde la vue du site entier, toutes attributions, y compris son filtre facultatif par prestataire, inchangé.
- La restriction s'écrit en base pour les listes paginées (`exists` corrélé sur `finance.budget` : même site, même prestataire, date
  dans la période), et en mémoire pour les lectures agrégées déjà composées (attribution de VF-45).
- Les lectures du donneur d'ordre gardent leurs requêtes : la condition ajoutée est court-circuitée par un drapeau lié
  (`:toutPrestataire = true or exists …`).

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

- (+) EF-52 est servie au sens strict : le prestataire voit son budget, son écart et son réalisé, et rien de son prédécesseur.
- (+) Le fournisseur et le prestataire suivent le même modèle de portée : une seule résolution par requête, un seul port.
- (+) Les alertes et avis de budget suivent la même part sans toucher au calcul des alertes : la finance restreint sa publication.
- (−) Sans budget à lui sur un site, un prestataire ne voit aucune écriture de ce site, même celles de ses propres jours de service :
  l'attribution de VF-45 passe par les budgets. Hypothèse de travail consignée (Q-34) : la saisie d'un budget, même en brouillon,
  ouvre sa part.
- (−) La consommation publiée d'un prestataire lit les cumuls par jour au lieu des cumuls par site (une requête agrégée plus fine,
  bornée à 200 sites × 366 jours) ; la lecture du donneur d'ordre est inchangée.
- (−) `PorteeUtilisateur.prestataireRattache()` a une implémentation par défaut vide, comme `fournisseurRattache()` : une
  implémentation qui l'oublie ouvre la vue du site. Seul l'adaptateur du jeton est en production ; un essai d'architecture n'est pas
  ajouté.
- (−) Une période de budget saisie au-delà des jours réellement servis attribue au prestataire les écritures de ces jours : la
  période fait foi (ADR 0173).
- **Si le client répond autrement** :
  - part selon les affectations plutôt que les budgets : seule la condition de la restriction change (affectations au lieu des
    périodes) ;
  - consultation des sites quittés exigée : dater les attributions de rôles et le rattachement, puis publier une portée datée au
    socle (nouvel ADR).
