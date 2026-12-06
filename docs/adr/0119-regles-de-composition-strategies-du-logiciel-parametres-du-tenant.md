# ADR 0119 — Règles de composition : stratégies du logiciel, paramètres du tenant ; familles des mets tenues par le menu

- **Statut :** Accepté · **Date :** 2026-12-05 · **Story :** [VF-08](../stories/VF-08.md) · **Exigences :** EF-20, EF-21, EF-22 ;
  ENF-35
- **S'appuie sur :** [ADR 0104](0104-recommandations-explicables-par-strategies.md) (stratégies explicables),
  [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (aucune référence figée),
  [ADR 0116](0116-cout-de-revient-calcule-a-la-lecture-prix-du-fournisseur-du-site.md) (intervalles de coût)

## Contexte

L'appel demande des menus non redondants (« pas de poulet rôti, de vol-au-vent au poulet et de salade de poulet au même
repas »), harmonieux (féculents et accompagnements accordés au plat principal) et monétairement balancés (pas deux plats « plus
cher » ensemble). Les familles (poulet, bœuf…), les accords, les seuils et les types de repas sont propres à chaque client ; les
règles elles-mêmes sont des calculs que le logiciel doit offrir. Il faut aussi savoir à quelle **famille** appartient un mets :
le bottin (module `recette`) ne porte pas cette information, et il est modifié en parallèle (VF-05b).

## Options

1. Règles codées en dur, une par exigence, avec des constantes.
2. **Stratégies offertes par le logiciel** (un code, des paramètres exigés, une évaluation expliquée), instanciées par le tenant
   en **règles** : paramètres (familles, accords proscrits, seuil, types de repas, types de plat), sévérité, active.
3. Un langage de règles libre (expression saisie par le tenant).

Famille d'un mets : (a) déduite des catégories des denrées de la recette ; (b) ajoutée au bottin (`recette`) ; (c) **classement
des mets tenu par le module `menu`** (0 à 5 familles par mets, valeurs du catalogue désigné `menu.familles-aliments`).

## Décision

**Option 2 et famille (c).**
- Une stratégie est une `PolitiqueComposition` du domaine : `code()`, `parametresExiges()`, `verifier(parametres)` (erreurs par
  champ) et `evaluer(menus, mets, parametres)` → violations situées (jour, type de repas, mets) avec leurs **facteurs** (ADR
  0104). Cinq stratégies : `non-redondance`, `harmonie`, `equilibre-cout`, `repetition`, `couverture-types`. Elles sont
  injectées dans un `RegistreStrategies` par la configuration : une nouvelle stratégie s'ajoute par une classe et un bean, sans
  toucher les gestionnaires (OCP).
- Les paramètres sont un record typé (`ParametresRegle`) enregistré en **colonnes typées**, jamais en JSON libre : familles,
  types de repas et types de plat en `uuid[]`, seuil en `integer`, accords proscrits en deux tableaux parallèles
  (`accords_premiere`, `accords_seconde`) dont une contrainte impose la même cardinalité ; chaque stratégie n'en lit que ce
  qu'elle exige.
- Sévérité `BLOQUANTE` (empêche la soumission) ou `AVERTISSEMENT` ; une règle se désactive, elle ne se supprime pas.
- Au plus 30 règles par tenant ; écritures sur tout le tenant seulement, sous verrou de version (ADR 0040), journalisées. Le
  plafond est tenu **atomiquement** par le port d'écriture : l'adaptateur prend un verrou consultatif transactionnel par tenant
  (`pg_advisory_xact_lock`) avant de compter puis d'insérer, si bien que deux créations simultanées ne dépassent jamais 30.
- L'équilibre de coût lit l'intervalle du coût par portion **au site du cycle et à la date des prix** par le port publié
  `cout.CoutsPublies` ; un mets non classé ne compte pas et la règle le dit, **même sans violation** : chaque résultat de règle
  porte ses propres facteurs (`nonClasses`, nombre de mets non classés, et un facteur `metsNonClasse` par mets), en plus des
  facteurs de chaque violation.
- Chaque règle active reçoit un statut : `CONFORME`, `NON_CONFORME` ou `STRATEGIE_INDISPONIBLE`. Une règle dont la stratégie
  n'est plus offerte par le logiciel n'est **jamais ignorée en silence** : elle est rendue non évaluée et, si elle est
  bloquante, elle bloque la soumission jusqu'à ce que le tenant la désactive ou la remplace.

## Conséquences

- **Positives** : chaque client choisit ses règles, ses familles et ses seuils sans livraison ; chaque violation s'explique ;
  le module `recette` n'est pas touché.
- **Négatives** : le classement des mets est une saisie de plus (carte « Familles des mets ») ; un mets non classé échappe aux
  règles de famille. Les accords sont des **proscriptions** de paires de familles : un accord « exigé » demanderait une autre
  stratégie.
- **Suivi** : portée d'une règle par type de site ; règles figées à l'approbation d'un cycle ; famille portée par le bottin si
  le client le demande (migration du classement).

## Options écartées

- **Option 1** : contraire à ENF-35 ; les familles et les seuils changent d'un client à l'autre.
- **Option 3** : surface d'injection, erreurs illisibles pour la conseillère, résultat inexplicable.
- **Famille (a)** : « Protéines » ne distingue pas le poulet du bœuf ; la catégorie d'une denrée n'est pas la base d'un plat.
- **Famille (b)** : touche le module `recette`, modifié en parallèle, pour une notion propre à la composition des menus.
