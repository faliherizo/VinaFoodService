# VF-01b — Organisations partenaires et affectations aux sites

| | |
|---|---|
| Exigences | EF-52 (données propres au prestataire, préparé), ENF-11 (moindre privilège, préparé), ENF-24 (isolement entre tenants), ENF-35 (aucune référence statique) |
| Modules | `organisation` (serveur et client) |
| Dépend de | VF-01a |
| Suite | VF-01c (rattachement des utilisateurs et portée d'organisation, ADR 0101), VF-01d (modification d'un site sous verrou optimiste, ADR 0040) |

## Récit

En tant qu'**administratrice du donneur d'ordre**, j'inscris les **organisations partenaires** qui travaillent pour nous :
- les **prestataires** de services alimentaires, que j'**affecte** aux sites qu'ils desservent, pour une période ;
- les **fournisseurs** de denrées.

La portée d'organisation (VF-01c) s'appuiera sur ces affectations : un chef ou un gérant d'un prestataire ne verra que les sites de
son organisation.

## Critères d'acceptation

| # | Critère |
|---|---|
| CA-1 | L'administratrice inscrit une organisation partenaire : code unique dans le tenant, nom, **nature** (`PRESTATAIRE` ou `FOURNISSEUR`, valeur du domaine, ADR 0101) et numéro externe facultatif (ex. numéro d'entreprise, 50 caractères au plus). Toute personne qui lit l'organisation liste les partenaires, triés par code. |
| CA-2 | Un **prestataire** s'affecte à un site du tenant pour une période (début inclus, fin exclue facultative, fin après le début). Le site doit être actif au début de l'affectation. Un **fournisseur** ne s'affecte pas à un site (422). |
| CA-3 | Deux affectations d'un même prestataire au même site ne se chevauchent pas (409). |
| CA-4 | Une affectation ouverte (sans fin fixée) se termine à une date postérieure à son début, une seule fois, même si deux fins arrivent en même temps (422 sinon) ; seulement sur un site que l'utilisateur administre (404 sinon). |
| CA-5 | Les affectations d'un partenaire se listent avec leur site, leur période et leur **état au jour de la lecture** (à venir, en cours, terminée), les plus récentes d'abord ; seules celles des sites que l'utilisateur peut lire sont rendues. |
| CA-6 | Chaque inscription, affectation et fin d'affectation est consignée au journal de configuration. |
| CA-7 | Un partenaire, une affectation ou un site d'un autre tenant est introuvable (404) ; RLS forcée sur les nouvelles tables. |
| CA-8 | Écran « Organisations partenaires » : liste, inscription, affectations d'un prestataire (ajout, fin) ; WCAG 2.2 AA, 4 largeurs, cibles ≥ 44 px. |
| CA-9 | Le tenant de démonstration a un prestataire affecté au camp et un fournisseur ; le jeu « volume » a 3 prestataires et 5 fournisseurs par tenant de mesure. |

Hors périmètre :
- rattachement d'un utilisateur à une organisation partenaire et filtrage des lectures par la portée : VF-01c ;
- modification d'un site (nom, région, fuseau, capacité) : VF-01d, sous verrou optimiste (ADR 0040), qui exige le même
  mécanisme de révision que les catalogues ;
- unicité des affectations garantie par la base (contrainte d'exclusion `daterange`, extension `btree_gist`) : la règle est
  vérifiée par l'application ; une course entre deux administratrices sur le même prestataire et le même site reste possible.

## Conception

### Séquence — affecter un prestataire à un site

```mermaid
sequenceDiagram
  actor A as Administratrice
  participant C as AffectationController
  participant G as AffecterPartenaireGestionnaire
  participant P as PartenaireRepository
  participant I as InstallationRepository
  participant R as AffectationRepository
  A->>C: POST /api/v1/organisations-partenaires/{id}/affectations {installationId, debut, fin?}
  C->>G: traiter(AffecterPartenaireCommande)
  G->>G: valider la période (erreurs par champ)
  G->>P: charger(tenant, partenaire) — 404 sinon
  G->>I: charger(tenant, site) — 404 sinon
  G->>R: duPartenaireAuSite(tenant, partenaire, site)
  G->>G: partenaire.affecter(...) : prestataire, site actif, sans chevauchement
  G->>R: ajouter(affectation)
  C-->>A: 201 Created + Location
```

### Données

```mermaid
erDiagram
  PARTENAIRE ||--o{ AFFECTATION_SITE : dessert
  INSTALLATION ||--o{ AFFECTATION_SITE : "est desservi"
  PARTENAIRE { uuid locataire_id uuid id string nature string code string nom string numero_externe }
  AFFECTATION_SITE { uuid locataire_id uuid id uuid partenaire_id uuid installation_id date debut date fin }
```

Fichier Liquibase `organisation/partenaires.sql` (changesets `007-partenaires-affectations`, `demo-005-partenaires`,
`volume-004-partenaires`) :
- tables `partenaire` (code unique, `nature` contrainte aux deux valeurs du domaine) et `affectation_site` (clés étrangères
  composites vers `partenaire` et `installation`, `fin > debut`) ;
- clé `(locataire_id, id)`, RLS forcée ; l'application lit et insère ; seule `affectation_site` se met à jour (fin).

### Contrat

| Route | Permission | Corps / réponse |
|---|---|---|
| `GET /api/v1/organisations-partenaires` | `organisation.lire` | `[{id, code, nom, nature, numeroExterne?}]` (référentiel borné à 200) |
| `POST /api/v1/organisations-partenaires` | `organisation.administrer` | `{code, nom, nature, numeroExterne?}` → 201 `{id}` ; 400 par champ ; 409 code déjà utilisé |
| `GET /api/v1/organisations-partenaires/{partenaire}/affectations` | `organisation.lire` | `[{id, installationId, debut, fin?, etat, estOuverte}]` (`etat` : `A_VENIR`, `EN_COURS` ou `TERMINEE` au jour de l'horloge ; `estOuverte` : aucune fin fixée) ; filtrée par la portée de lecture ; 404 partenaire inconnu |
| `POST /api/v1/organisations-partenaires/{partenaire}/affectations` | `organisation.administrer` | `{installationId, debut, fin?}` → 201 ; 400 par champ ; 404 ; 409 chevauchement ; 422 fournisseur ou site inactif |
| `POST /api/v1/organisations-partenaires/{partenaire}/affectations/{affectation}/fin` | `organisation.administrer` | `{date}` → 204 ; 400 ; 404 ; 422 déjà terminée ou date avant le début |

### Écran — maquette `03-organisations`

Route `/administration/partenaires` (groupe « Administration », permission `organisation.lire`), conforme à la maquette
`docs/maquettes/svg/03-organisations-portable.svg` (mise à jour dans ce changement avec les écarts ci-dessous) : bascule Prestataires / Fournisseurs avec leur nombre, bouton « Nouvelle
organisation », tableau des organisations, puis carte « Affectations de … » du prestataire choisi (« Affecter à un site »,
colonnes Site / Du / Au (exclu) / État, action « Terminer »). Écarts, à reporter dans la maquette :

| Maquette | Écran livré | Motif |
|---|---|---|
| Onglets | Boutons à bascule (`aria-pressed`, style `.choix-listes`) | Même rendu ; évite le motif `tablist`, qui exige la navigation aux flèches, pour deux choix. |
| Colonnes « Sites affectés » et « État » de l'organisation | Colonne « Sites desservis » : bouton « Affectations de … » (prestataire) ou « Ne dessert pas de site » (fournisseur) | L'API ne résume pas les sites par organisation (une lecture par partenaire) ; une organisation n'a pas d'état dans cette story. |
| Action « Modifier » d'une affectation | Absente | Hors périmètre (CA-4 : seule la fin d'une affectation se saisit). |
| Route `/administration/organisations` | `/administration/partenaires` | Le terme du domaine est « organisation partenaire » ; « organisations » se confond avec le tenant (donneur d'ordre). |
| Groupe « Structure » de la navigation | Groupe « Administration », à côté de « Sites et lieux de stockage » | La navigation par groupes métier de la maquette sera restructurée d'un bloc par la première story d'interface métier (point ouvert 4 des maquettes). |
| Colonne « Type » | Colonne « Nature » | Terme du domaine (glossaire) : « type » désigne les catalogues du tenant (types de site, de lieu). |
| « Terminer » sur une affectation dont la fin future est déjà fixée | « Terminer » seulement sans fin fixée | CA-4 : la fin se fixe une fois ; l'avancer relève de la modification (hors périmètre). |
| Note « chevauchement de deux affectations d'un même site par deux prestataires refusé » | Règle : deux affectations d'un **même** prestataire au même site ne se chevauchent pas | Deux prestataires peuvent desservir un même site (ex. cuisine et entretien du service) ; l'exclusivité éventuelle est une décision du donneur d'ordre, à reprendre si l'appel l'exige. |

### Grille OWASP

| Risque | Réponse |
|---|---|
| A01 Contrôle d'accès | Routes déclarées dans `ReglesAccesOrganisation`, refus par défaut ; RLS forcée ; partenaire, affectation et site chargés dans le tenant (404 sinon) ; l'affectation est chargée **sous** son partenaire (un identifiant d'affectation d'un autre partenaire rend 404) ; portée par site (MT-07) : affecter et terminer exigent d'administrer le site (404 sinon), la liste ne rend que les affectations des sites lisibles. |
| A03 Injection | Requêtes paramétrées ; nature lue dans une énumération fermée ; codes par expression régulière bornée ; numéro externe borné. |
| A04 Conception | Fin unique garantie aussi par la base (`UPDATE … WHERE fin IS NULL`, 0 ligne → 422) ; règles d'affectation dans le domaine (`OrganisationPartenaire.affecter`, `AffectationSite.terminer`) ; la nature est une valeur du domaine, pas un référentiel (elle détermine l'accès). |
| A09 Journalisation | Inscriptions, affectations et fins au journal de configuration ; aucun renseignement personnel (une organisation n'est pas une personne). |

## Essais

| Niveau | Essai |
|---|---|
| Unitaire | `PartenairesDomaineTest` : nature, numéro externe, période (fin après début, chevauchement), affectation refusée à un fournisseur ou à un site inactif, fin unique. |
| Unitaire | `CommandesPartenairesTest` : inscription (erreurs par champ), affectation (404, 409, 422), fin, listes. |
| Contrat | `PartenaireRepositoryContrat` (dont la double fin concurrente) et `PartenaireLectureContrat` (tri, borne de 200, état daté, isolement) contre la doublure et PostgreSQL. |
| Intégration (PostgreSQL) | `PartenaireControllerTest` : routes, 403, 404 d'un autre tenant, 409, 422, journal. |
| BDD | `18-partenaires.md` : inscription, affectation, chevauchement, fin, isolement. |
| E2E | Écran « Organisations partenaires » dans `ecrans.json` (axe-core, 4 largeurs), spec `vf01b-partenaires.spec.ts`. |
