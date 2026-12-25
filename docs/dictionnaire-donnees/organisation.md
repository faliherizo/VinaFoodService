# Module `organisation`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

6 table(s), 18 opération(s) d'API.

## Exigences servies

- EF-14 — VF-98
- EF-18 — VF-90
- EF-20 — VF-90
- EF-21 — VF-90
- EF-22 — VF-90
- EF-27 — VF-90
- EF-50 — VF-98
- EF-51 — VF-45
- EF-52 — VF-01b, VF-01c, VF-45
- EF-53 — VF-45
- EF-61 — VF-01a, VF-01d

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [03 — Structure : sites, lieux de stockage, organisations partenaires](../maquettes/ecrans/03-structure.md) | `/administration/installations`, `/administration/partenaires` | oui |

## Tables

### `organisation.affectation_site`

- Créée par le changeset `vinafood:organisation:007-partenaires-affectations`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (fin, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `partenaire_id` | UUID | oui |  |
| `installation_id` | UUID | oui |  |
| `debut` | DATE | oui |  |
| `fin` | DATE | non |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |
| `modifie_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `affectation_site_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `affectation_site_partenaire_fk` | clé étrangère | `FOREIGN KEY (locataire_id, partenaire_id) REFERENCES organisation.partenaire (locataire_id, id)` |
| `affectation_site_installation_fk` | clé étrangère | `FOREIGN KEY (locataire_id, installation_id) REFERENCES organisation.installation (locataire_id, id)` |
| `affectation_site_periode_ck` | vérification | `CHECK (fin IS NULL OR fin > debut)` |

Index : `affectation_site_partenaire_ix` (locataire_id, partenaire_id, installation_id) ; `affectation_site_installation_ix` (locataire_id, installation_id)

### `organisation.installation`

- Créée par le changeset `vinafood:organisation:001-installation-unite` — VF-01a
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `code` | VARCHAR(30) | oui |  |
| `nom` | VARCHAR(150) | oui |  |
| `active_du` | DATE | oui |  |
| `active_au` | DATE | non |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |
| `type_installation_id` | UUID | non |  |
| `region_id` | UUID | non |  |
| `fuseau` | VARCHAR(64) | oui |  |
| `capacite` | INTEGER | non |  |
| `version` | BIGINT | oui | 0 |
| `modifie_par` | VARCHAR(200) | non |  |
| `modifie_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `installation_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `installation_code_uk` | unicité | `UNIQUE (locataire_id, code)` |
| `installation_periode_ck` | vérification | `CHECK (active_au IS NULL OR active_au >= active_du)` |
| `installation_region_fk` | clé étrangère | `FOREIGN KEY (locataire_id, region_id) REFERENCES organisation.region (locataire_id, id)` |
| `installation_capacite_ck` | vérification | `CHECK (capacite IS NULL OR capacite BETWEEN 1 AND 100000)` |
| `installation_version_ck` | vérification | `CHECK (version >= 0)` |

Opérations d'API qui la nomment : `GET /api/v1/installations` ; `POST /api/v1/installations` ; `GET /api/v1/installations/parametres` ; `POST /api/v1/installations/parametres` ; `GET /api/v1/installations/types` ; `GET /api/v1/installations/types-lieux` ; `GET /api/v1/installations/{id}` ; `PUT /api/v1/installations/{id}` ; `POST /api/v1/installations/{id}/fermeture` ; `GET /api/v1/installations/{id}/lieux-stockage` ; `POST /api/v1/installations/{id}/lieux-stockage`

### `organisation.lieu_stockage`

- Créée par le changeset `vinafood:organisation:001-installation-unite` — VF-01a
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `installation_id` | UUID | oui |  |
| `code` | VARCHAR(30) | oui |  |
| `nom` | VARCHAR(150) | oui |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |
| `type_lieu_id` | UUID | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `lieu_stockage_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `lieu_stockage_code_uk` | unicité | `UNIQUE (locataire_id, installation_id, code)` |
| `lieu_stockage_installation_fk` | clé étrangère | `FOREIGN KEY (locataire_id, installation_id) REFERENCES organisation.installation (locataire_id, id)` |

Opérations d'API qui la nomment : `GET /api/v1/installations/{id}/lieux-stockage` ; `POST /api/v1/installations/{id}/lieux-stockage`

### `organisation.parametre_organisation`

- Créée par le changeset `vinafood:organisation:005-parametre-organisation` — VF-01a
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `catalogue_types_installation_id` | UUID | non |  |
| `modifie_le` | TIMESTAMPTZ | oui | now() |
| `catalogue_types_lieu_id` | UUID | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametre_organisation_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |

### `organisation.partenaire`

- Créée par le changeset `vinafood:organisation:007-partenaires-affectations`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `nature` | VARCHAR(20) | oui |  |
| `code` | VARCHAR(30) | oui |  |
| `nom` | VARCHAR(150) | oui |  |
| `numero_externe` | VARCHAR(50) | non |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `partenaire_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `partenaire_code_uk` | unicité | `UNIQUE (locataire_id, code)` |
| `partenaire_nature_ck` | vérification | `CHECK (nature IN ('PRESTATAIRE', 'FOURNISSEUR'))` |

### `organisation.region`

- Créée par le changeset `vinafood:organisation:006-regions-lieux-stockage` — VF-01a
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `code` | VARCHAR(30) | oui |  |
| `nom` | VARCHAR(150) | oui |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `region_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `region_code_uk` | unicité | `UNIQUE (locataire_id, code)` |

Opérations d'API qui la nomment : `GET /api/v1/regions` ; `POST /api/v1/regions`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/installations` | `lister_14` |
| POST | `/api/v1/installations` | `creer_10` |
| GET | `/api/v1/installations/parametres` | `lire_7` |
| POST | `/api/v1/installations/parametres` | `designer_1` |
| GET | `/api/v1/installations/types` | `typesSite` |
| GET | `/api/v1/installations/types-lieux` | `typesLieux` |
| GET | `/api/v1/installations/{id}` | `lireInstallation` |
| PUT | `/api/v1/installations/{id}` | `modifierInstallation` |
| POST | `/api/v1/installations/{id}/fermeture` | `fermer` |
| GET | `/api/v1/installations/{id}/lieux-stockage` | `lister_15` |
| POST | `/api/v1/installations/{id}/lieux-stockage` | `creer_11` |
| GET | `/api/v1/organisations-partenaires` | `lister_12` |
| POST | `/api/v1/organisations-partenaires` | `creer_9` |
| GET | `/api/v1/organisations-partenaires/{partenaire}/affectations` | `lister_13` |
| POST | `/api/v1/organisations-partenaires/{partenaire}/affectations` | `affecter` |
| POST | `/api/v1/organisations-partenaires/{partenaire}/affectations/{affectation}/fin` | `terminer` |
| GET | `/api/v1/regions` | `lister_3` |
| POST | `/api/v1/regions` | `creer_2` |
