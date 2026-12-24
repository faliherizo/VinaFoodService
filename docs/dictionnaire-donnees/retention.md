# Module `retention`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

4 table(s), 8 opération(s) d'API.

## Exigences servies

- EF-47 — VF-56
- EF-60 — VF-56
- EF-62 — VF-83
- EF-63 — VF-83

## Écrans

Aucun écran rattaché (module sans interface propre ou socle).

## Tables

### `archive.document`

- Créée par le changeset `vinafood:retention:003-archive-et-disposition` — ADR 0031, ADR 0105
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui | gen_random_uuid() |
| `famille` | VARCHAR(20) | oui |  |
| `categorie` | VARCHAR(40) | oui |  |
| `source_id` | UUID | oui |  |
| `reference_le` | TIMESTAMPTZ | oui |  |
| `archive_le` | TIMESTAMPTZ | oui |  |
| `contenu` | JSONB | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `document_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `document_famille_ck` | vérification | `CHECK (famille IN ('SECURITE', 'ADMINISTRATIVE', 'AUDIT'))` |

Index : `document_categorie_ix` (locataire_id, categorie, archive_le)

### `retention.disposition`

- Créée par le changeset `vinafood:retention:003-archive-et-disposition` — ADR 0031
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `categorie` | VARCHAR(40) | oui |  |
| `demandee_par` | VARCHAR(255) | oui |  |
| `demandee_le` | TIMESTAMPTZ | oui |  |
| `approuvee_par` | VARCHAR(255) | non |  |
| `approuvee_le` | TIMESTAMPTZ | non |  |
| `volume` | INTEGER | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `disposition_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `disposition_approbation_ck` | vérification | `CHECK ((approuvee_par IS NULL) = (approuvee_le IS NULL) AND (approuvee_par IS NULL OR approuvee_par <> demandee_par))` |

Index : `disposition_recentes_ix` (locataire_id, demandee_le DESC)

Opérations d'API qui la nomment : `GET /api/v1/retention/dispositions` ; `POST /api/v1/retention/dispositions` ; `POST /api/v1/retention/dispositions/{id}/approbation`

### `retention.politique`

- Créée par le changeset `vinafood:retention:001-politique-et-registre` — ADR 0015, ADR 0031
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `durees` | JSONB | oui | '{}'::jsonb |
| `archivages` | JSONB | oui | '{}'::jsonb |

| Contrainte | Nature | Définition |
|---|---|---|
| `politique_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |

Opérations d'API qui la nomment : `GET /api/v1/retention/politique` ; `POST /api/v1/retention/politique`

### `retention.purge`

- Créée par le changeset `vinafood:retention:001-politique-et-registre` — ADR 0015, ADR 0031
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `categorie` | VARCHAR(40) | oui |  |
| `avant` | TIMESTAMPTZ | oui |  |
| `detruites` | INTEGER | oui |  |
| `executee_le` | TIMESTAMPTZ | oui |  |
| `operation` | VARCHAR(20) | oui | 'DESTRUCTION' |
| `acteur` | VARCHAR(255) | oui | 'tache-planifiee' |

| Contrainte | Nature | Définition |
|---|---|---|
| `purge_detruites_ck` | vérification | `CHECK (detruites > 0)` |
| `purge_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `purge_operation_ck` | vérification | `CHECK (operation IN ('ARCHIVAGE', 'DESTRUCTION', 'DISPOSITION'))` |

Index : `purge_recentes_ix` (locataire_id, executee_le DESC)

Opérations d'API qui la nomment : `GET /api/v1/retention/purges`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/retention/archives` | `lister_24` |
| GET | `/api/v1/retention/archives/{id}` | `consulter` |
| GET | `/api/v1/retention/dispositions` | `lister_2` |
| POST | `/api/v1/retention/dispositions` | `demander` |
| POST | `/api/v1/retention/dispositions/{id}/approbation` | `approuver` |
| GET | `/api/v1/retention/politique` | `lire_1` |
| POST | `/api/v1/retention/politique` | `definir_1` |
| GET | `/api/v1/retention/purges` | `lister_23` |
