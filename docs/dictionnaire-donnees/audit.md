# Module `audit`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

4 table(s), 8 opération(s) d'API.

## Exigences servies

- EF-62 — VF-31
- EF-63 — VF-31

## Écrans

Aucun écran rattaché (module sans interface propre ou socle).

## Tables

### `audit.consultation_sensible`

- Créée par le changeset `vinafood:audit:001-consultation-sensible` — ADR 0100, VF-54
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `acteur` | VARCHAR(255) | oui |  |
| `nature` | VARCHAR(40) | oui |  |
| `personne_id` | UUID | oui |  |
| `element_id` | UUID | oui |  |
| `motif` | VARCHAR(500) | non |  |
| `horodatage` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `consultation_sensible_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |

Index : `consultation_sensible_patient_idx` (locataire_id, patient_id, horodatage) ; `consultation_sensible_acteur_idx` (locataire_id, acteur, horodatage)

### `audit.entree_journal_configuration`

- Créée par le changeset `vinafood:audit:004-journal-configuration` — ADR 0013
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `rang` | BIGINT | oui |  |
| `horodatage` | TIMESTAMPTZ | oui |  |
| `acteur` | VARCHAR(255) | oui |  |
| `domaine` | VARCHAR(120) | oui |  |
| `famille` | VARCHAR(120) | oui |  |
| `objet` | VARCHAR(100) | oui |  |
| `version` | INTEGER | oui |  |
| `contenu` | JSONB | oui |  |
| `empreinte_precedente` | VARCHAR(64) | oui |  |
| `empreinte` | VARCHAR(64) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `entree_journal_configuration_pk` | clé primaire | `PRIMARY KEY (locataire_id, rang)` |
| `entree_journal_configuration_version_uk` | unicité | `UNIQUE (locataire_id, famille, objet, version)` |

Index : `entree_journal_configuration_horodatage_ix` (locataire_id, horodatage) ; `entree_journal_configuration_acteur_ix` (locataire_id, acteur, horodatage)

### `audit.tete_journal_configuration`

- Créée par le changeset `vinafood:audit:004-journal-configuration` — ADR 0013
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `rang` | BIGINT | oui |  |
| `empreinte` | VARCHAR(64) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `tete_journal_configuration_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |

### `audit.trace_saisie`

- Créée par le changeset `vinafood:audit:005-traces-saisies` — ADR 0156, EF-62, VF-31
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `nature` | VARCHAR(80) | oui |  |
| `objet` | VARCHAR(300) | oui |  |
| `site_id` | UUID | non |  |
| `jour` | DATE | non |  |
| `valeur` | NUMERIC(14, 3) | non |  |
| `contenu` | JSONB | oui |  |
| `auteur` | VARCHAR(255) | oui |  |
| `saisie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `trace_saisie_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `trace_saisie_nature_ck` | vérification | `CHECK (nature ~ '^[a-z][a-z-]*\.[a-z][a-z-]*$')` |

Index : `trace_saisie_site_ix` (locataire_id, site_id, saisie_le) ; `trace_saisie_recentes_ix` (locataire_id, saisie_le DESC, id DESC) ; `trace_saisie_objet_ix` (locataire_id, objet, saisie_le)

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/audit/configuration` | `lister_31` |
| POST | `/api/v1/audit/configuration/exports` | `exporter_1` |
| GET | `/api/v1/audit/configuration/verification` | `verifier_1` |
| GET | `/api/v1/audit/configuration/versions` | `versions` |
| GET | `/api/v1/audit/consultations` | `lister_30` |
| GET | `/api/v1/audit/isolement` | `attester` |
| POST | `/api/v1/audit/preuves` | `produire` |
| GET | `/api/v1/audit/saisies` | `listerJournalSaisies` |
