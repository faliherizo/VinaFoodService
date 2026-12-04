# VF-01a — Régions, sites et lieux de stockage

| | |
|---|---|
| Exigences | EF-61 (paramètres de l'organisation), ENF-35 (aucune référence statique), ENF-11 (moindre privilège), ENF-24 (isolement entre tenants) ; prépare EF-52 (VF-01c) |
| Modules | `organisation` (serveur et client) |
| Dépend de | VF-00b |
| Suite | VF-01b (organisations partenaires, affectations), VF-01c (portée d'organisation) |

## Récit

En tant qu'**administratrice du donneur d'ordre**, je décris où l'on nourrit les travailleurs : les **régions**, les **sites** qu'elles
regroupent (camp, résidence, cafétéria, cuisine centrale), leur fuseau horaire et leur capacité, et les **lieux de stockage** de
chaque site (sec, réfrigéré, congélateur). Les commandes, l'inventaire et les menus s'appuieront sur cette structure.

Le code garde le nom technique « installation » (API `/api/v1/installations`) ; l'interface dit « site ». L'**unité de soins**
héritée de VinaMedic devient le **lieu de stockage**, seule subdivision d'un site prévue par le MCD.

## Critères d'acceptation

| # | Critère |
|---|---|
| CA-1 | L'administratrice crée une région (code unique dans le tenant, nom) ; toute personne qui lit l'organisation liste les régions, triées par code. |
| CA-2 | Un site se crée avec une région facultative (qui doit exister dans le tenant), un **fuseau horaire** IANA (sinon le fuseau par défaut de la plateforme, `vinafood.organisation.fuseau-par-defaut`) et une **capacité** facultative (entier > 0, couverts par repas). La liste des sites rend ces trois éléments. |
| CA-3 | Un lieu de stockage s'ouvre dans un site ouvert : code unique dans le site, nom, **type** facultatif choisi parmi les valeurs en vigueur du catalogue que le tenant a désigné pour les types de lieu de stockage. |
| CA-4 | Les paramètres de l'organisation désignent deux catalogues : types de site et types de lieu de stockage ; aucun nom de catalogue n'est connu du logiciel (ADR 0005). Une désignation remplace les deux. |
| CA-5 | Chaque création et chaque désignation est consignée au journal de configuration. |
| CA-6 | Une région, un site ou un lieu d'un autre tenant est introuvable (RLS forcée, 404) ; une région d'un autre tenant est refusée à la création d'un site. |
| CA-7 | Écran « Sites » : régions (liste et création), colonnes région, fuseau et capacité, lieux de stockage par site avec leur type ; WCAG 2.2 AA, 4 largeurs, cibles ≥ 44 px. |
| CA-8 | Le tenant de démonstration (`demo`) a une région, deux sites typés, des lieux de stockage typés et ses deux catalogues désignés. |

Hors périmètre :
- modification d'un site (renommer, changer de région) : VF-01b, avec les affectations ;
- désignation automatique des catalogues par le gabarit à l'inscription (suggestion S3 de VF-00b, à reprendre).

## Conception

### Séquence — créer un site

```mermaid
sequenceDiagram
  actor A as Administratrice
  participant C as InstallationController
  participant G as CreerInstallationGestionnaire
  participant R as RegionRepository
  participant T as TypesStructure (catalogue désigné)
  participant I as InstallationRepository
  A->>C: POST /api/v1/installations {code, nom, regionId?, fuseau?, capacite?, typeId?}
  C->>G: traiter(CreerInstallationCommande)
  G->>G: valider code, nom, fuseau, capacité (erreurs par champ)
  G->>R: existe(tenant, regionId)
  G->>T: typesSite(tenant) — type en vigueur ?
  G->>I: ajouter(installation) [portée du tenant]
  C-->>A: 201 Created + Location
```

### Données

```mermaid
erDiagram
  REGION ||--o{ INSTALLATION : regroupe
  INSTALLATION ||--o{ LIEU_STOCKAGE : possede
  REGION { uuid locataire_id uuid id string code string nom }
  INSTALLATION { uuid locataire_id uuid id string code string nom uuid region_id string fuseau int capacite uuid type_installation_id date active_du date active_au }
  LIEU_STOCKAGE { uuid locataire_id uuid id uuid installation_id string code string nom uuid type_lieu_id }
  PARAMETRE_ORGANISATION { uuid locataire_id uuid catalogue_types_installation_id uuid catalogue_types_lieu_id }
```

Fichier `organisation/structure-sites.sql`, inclus **après** `demo.sql` et `volume.sql` : leurs changesets publiés écrivent
dans l'ancienne table `unite` et restent intacts. Il contient `006-regions-lieux-stockage`, puis `demo-004-structure-sites` et
`volume-003-regions`, qui complètent les jeux existants. Changeset `006` :
- table `region` (clé `(locataire_id, id)`, code unique, RLS forcée) ;
- `installation.region_id` (clé étrangère composite vers `region`), `fuseau` (NOT NULL), `capacite` (> 0) ;
- `unite` renommée `lieu_stockage`, avec `type_lieu_id` ;
- `parametre_organisation.catalogue_types_lieu_id`.

Les types restent des références logiques vers `referentiel`, sans clé étrangère entre modules.

### Contrat

| Route | Permission | Corps / réponse |
|---|---|---|
| `GET /api/v1/regions` | `organisation.lire` | `[{id, code, nom}]` (référentiel borné à 200) |
| `POST /api/v1/regions` | `organisation.administrer` | `{code, nom}` → 201 `{id}` ; 409 code déjà utilisé |
| `GET /api/v1/installations` | `organisation.lire` | ajoute `regionId`, `fuseau`, `capacite` |
| `POST /api/v1/installations` | `organisation.administrer` | ajoute `regionId`, `fuseau`, `capacite` ; 400 par champ |
| `GET /api/v1/installations/types-lieux` | `organisation.lire` | valeurs du catalogue désigné |
| `GET, POST /api/v1/installations/{id}/lieux-stockage` | lire / administrer | `{code, nom, typeId?}` ; remplace `/unites` |
| `GET, POST /api/v1/installations/parametres` | lire / administrer | ajoute `catalogueTypesLieuxId` |

### Grille OWASP

| Risque | Réponse |
|---|---|
| A01 Contrôle d'accès | Routes déclarées dans `ReglesAccesOrganisation`, refus par défaut ; RLS forcée sur `region` ; région, site et type vérifiés dans le tenant. |
| A03 Injection | Requêtes paramétrées ; fuseau validé par `ZoneId` (liste IANA, décalages fixes `UTC`, `Etc/`, `SystemV/` refusés), codes par expression régulière bornée ; un décimal reçu pour un entier est refusé (400), jamais tronqué. |
| A04 Conception | Types de site et de lieu = catalogues désignés par le tenant ; aucun type figé. |
| A05 Configuration | Fuseau par défaut validé au démarrage (un fuseau invalide empêche le démarrage). |
| A09 Journalisation | Créations et désignations au journal de configuration ; aucun renseignement personnel. |

## Essais

| Niveau | Essai |
|---|---|
| Unitaire | `OrganisationDomaineTest` : fuseau et capacité (bornes), lieu de stockage seulement dans un site ouvert, région. |
| Unitaire | `CommandesOrganisationTest` : région créée et listée ; site avec région inconnue, fuseau invalide, capacité nulle ou négative (erreurs par champ) ; fuseau par défaut ; lieu de stockage typé, type retiré refusé ; double désignation. |
| Contrat | `InstallationRepositoryContrat` étendu aux régions et aux lieux de stockage, contre la doublure et PostgreSQL. |
| Intégration (PostgreSQL) | `InstallationControllerTest`, `RegionControllerTest` : routes, 403, 404 d'un autre tenant, 409. |
| BDD | `17-structure-sites.md` : région, site, lieu de stockage, isolement. |
| E2E | Écran « Sites » dans `ecrans.json` (axe-core, 4 largeurs), états : modale de site, régions, lieux de stockage. |
