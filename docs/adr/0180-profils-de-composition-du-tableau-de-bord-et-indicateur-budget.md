# ADR 0180 — Profils de composition du tableau de bord, données du tenant rattachées à ses rôles, et indicateur budget

- **Statut :** Accepté · **Date :** 2026-12-20 · **Story :** VF-52 · **Exigences :** EF-60, EF-51, EF-52, ENF-11, ENF-24, ENF-35
- **Précise :** [ADR 0141](0141-tableaux-de-bord-par-profil-indicateurs-strategies-composition-du-tenant.md) (tableaux de bord par profil, registre de
  sources), [ADR 0163](0163-lectures-composees-du-pilotage-multi-sites-en-une-transaction.md) (lectures composées),
  [ADR 0172](0172-devise-de-tenue-et-taux-de-change-dates.md) (devise de tenue),
  [ADR 0173](0173-budget-par-prestataire-borne-a-sa-periode-de-service.md) (budget par prestataire)

## Contexte

VF-25 livre des tableaux de bord à quatre **horizons** (terrain : le site du jour ; gestionnaire : la semaine ; direction : le
mois comparé ; organisation : le tenant). Le tenant y retient les indicateurs **une seule fois pour tous**
(`configuration.tableau_de_bord`). L'appel demande des tableaux de bord « personnalisés selon les profils ». Deux points restaient
ouverts : une composition par profil, et la comparaison au budget.

Deux contraintes s'appliquent. Aucune référence fonctionnelle n'est figée (ADR 0005), donc les profils du client ne sont pas une
énumération. La personne ne choisit pas son profil : il découle de ce qu'elle est dans l'organisation, c'est-à-dire de ses rôles.

## Options

### Que désigne « profil » ?
1. **Étendre les horizons** (`ProfilTableau` : TERRAIN, GESTIONNAIRE…) d'une composition chacun. Écarté : les horizons sont des
   **stratégies de période** du code, offertes selon la portée. Une composition par horizon fige quatre profils, et elle ne dit
   pas qui voit quoi : le chef qui ouvre l'onglet « direction » verrait la composition de la direction.
2. **Profils de composition, données du tenant**, rattachés à ses rôles. **Retenu.** Le profil (nom, priorité, indicateurs
   ordonnés) décide **quels indicateurs** une personne voit et **dans quel ordre**. Les horizons décident **sur quelle période**.
   Les deux axes restent indépendants. Terrain, gestionnaires, direction et organisation ne sont que des données de démonstration.

### Rattachement et choix déterministe
1. Profil choisi par la personne. Écarté : ce serait une préférence, pas un profil de l'organisation.
2. **Rôle → au plus un profil** (clé `(locataire_id, role_id)`). Une personne qui porte plusieurs rôles relève de plusieurs
   profils : on retient la **priorité la plus forte** (1 avant 99), puis le **nom** (sans égard à la casse), puis l'**identifiant**.
   **Retenu** : `PolitiqueChoixProfil`, pure et testée à 100 %. Sans profil, la composition du tenant s'applique, sinon celle du
   code.

### Migration
La composition existante du tenant **reste la composition par défaut**. Elle s'applique à toute personne qu'aucun profil ne
concerne. Rien n'est repris ni réécrit : le changeset `configuration:004` ne crée que les deux tables (`profil_tableau`,
`profil_tableau_role`, RLS forcée). Le comportement d'un tenant qui ne crée aucun profil est inchangé.

### Indicateur budget
1. Montant restant. Écarté : on ne peut pas le comparer d'un site à l'autre, et il dépend de la devise.
2. **Taux de consommation** : réalisé ÷ budget au prorata du jour × 100, en `POURCENTAGE`, une décimale, arrondi au plus proche.
   **Retenu.** La valeur se lit par le port déjà publié `BudgetsPilotage` (VF-41, une lecture pour tous les sites examinés, ADR
   0163). Ce port donne la consommation **du site**, toutes attributions par prestataire comprises (VF-45). Les facteurs publient
   le budget annuel, le budget au jour, le réalisé, l'engagé, le disponible, les sites avec et sans budget (ADR 0104). Leurs
   montants sont exprimés dans la **devise de tenue**, lue par un nouveau port publié de `finance`, `DeviseTenuePubliee`.
3. Budget absent pour tous les sites permis : `BudgetIndisponible` (`pilotage.indicateur.budget-absent`). La carte est annoncée
   indisponible, jamais à 0 %.

### Budget non lisible
1. Cacher l'indicateur (règle de VF-25 pour toute lecture manquante). Écarté pour le budget : un profil « direction » qui le
   retient semblerait incomplet sans explication.
2. **Annoncer** l'indicateur indisponible, motif `pilotage.indicateur.non-permis`, sans aucune valeur. **Retenu**, par un drapeau
   du code `estAnnonceSansLecture` (seul `BUDGET` le porte). Aucune donnée budgétaire ne fuit.

### Composition par défaut du code
`BUDGET` est **exclu** de la composition par défaut du code (`IndicateurTableau.parDefaut()`). Sinon, tout tenant sans
composition verrait apparaître une carte « non permis » chez chaque personne qui n'a pas `finance.budget.lire`. Le tenant
l'ajoute à sa composition ou à un profil.

## Conséquences

- La session (`/configuration/session`) rend les indicateurs **du profil** de la personne. La composition retenue est lue par le
  port publié `CompositionTableauPubliee.composition(locataire, acteur)`, qui rend aussi le nom du profil. Le tableau de bord
  le publie (`composition`).
- Les rôles d'un acteur sont lus par le port commun `RolesAttribues.rolesDe`. Seuls les comptes actifs sont pris en compte.
- Écritures versionnées (ADR 0040) : `If-Match` est exigé (428), une version dépassée rend 409. Chaque écriture est inscrite au
  journal de configuration (`configuration.tableau-de-bord-profil.{creer,modifier,retirer}`).
- Bornes : 20 profils par tenant, 50 rôles par profil, 12 indicateurs par composition. Le nom (1 à 80 caractères) est unique sans
  égard à la casse. La priorité va de 1 à 99.
- Une suppression de rôle laisse une ligne de rattachement orpheline, sans effet : aucune personne ne porte plus ce rôle, et
  l'écran l'affiche « rôle retiré ». Il n'y a pas de clé étrangère entre modules.
- Non livré : un budget filtré **par prestataire** de la personne. La consommation reste celle du site ; la part du prestataire
  sera servie quand la portée datée de VF-45 sera publiée.
