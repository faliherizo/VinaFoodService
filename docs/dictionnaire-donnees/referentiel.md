# Module `referentiel`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

5 table(s), 19 opération(s) d'API.

## Exigences servies

- EF-14 — VF-98
- EF-50 — VF-98
- EF-61 — VF-00b

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [23 — Administration : référentiels, paramètres, rôles, connecteurs et reprise](../maquettes/ecrans/23-administration.md) | `/administration/catalogues`, `/administration/parametres`, `/administration/acces`, `/administration/connecteurs` | oui |

## Tables

### `referentiel.catalogue`

- Créée par le changeset `vinafood:referentiel:004-catalogue` — ADR 0005, ADR 0040, EF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (libelles), UPDATE (version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `code` | VARCHAR(40) | oui |  |
| `libelles` | JSONB | oui |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |
| `version` | BIGINT | oui | 0 |
| `modifie_par` | VARCHAR(200) | non |  |
| `modifie_le` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `catalogue_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `catalogue_code_uk` | unicité | `UNIQUE (locataire_id, code)` |
| `catalogue_version_ck` | vérification | `CHECK (version >= 0)` |

Opérations d'API qui la nomment : `GET /api/v1/referentiels/catalogues` ; `POST /api/v1/referentiels/catalogues` ; `GET /api/v1/referentiels/catalogues/{id}` ; `PUT /api/v1/referentiels/catalogues/{id}` ; `GET /api/v1/referentiels/catalogues/{id}/correspondances` ; `POST /api/v1/referentiels/catalogues/{id}/correspondances` ; `POST /api/v1/referentiels/catalogues/{id}/correspondances/{correspondanceId}/remplacement` ; `GET /api/v1/referentiels/catalogues/{id}/valeurs` ; `POST /api/v1/referentiels/catalogues/{id}/valeurs` ; `PUT /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}` ; `POST /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}/reactivation` ; `POST /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}/retrait` ; `POST /api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}/suspension`

### `referentiel.correspondance_code`

- Créée par le changeset `vinafood:referentiel:004-catalogue` — ADR 0005
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `catalogue_id` | UUID | oui |  |
| `systeme_source` | VARCHAR(30) | oui |  |
| `code_source` | VARCHAR(100) | oui |  |
| `valeur_catalogue_id` | UUID | oui |  |
| `effet_du` | DATE | oui |  |
| `effet_au` | DATE | non |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `correspondance_code_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `correspondance_code_cible_fk` | clé étrangère | `FOREIGN KEY (locataire_id, catalogue_id, valeur_catalogue_id) REFERENCES referentiel.valeur_catalogue (locataire_id, catalogue_id, id)` |
| `correspondance_code_periode_ck` | vérification | `CHECK (effet_au IS NULL OR effet_au >= effet_du)` |

Index : `correspondance_code_en_vigueur_uk` unique (locataire_id, catalogue_id, systeme_source, code_source) WHERE effet_au IS NULL ; `correspondance_code_resolution_ix` (locataire_id, catalogue_id, systeme_source, code_source, effet_du)

### `referentiel.designation_catalogue`

- Créée par le changeset `vinafood:referentiel:007-designation-catalogue`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `role` | VARCHAR(70) | oui |  |
| `catalogue_id` | UUID | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `designation_catalogue_pk` | clé primaire | `PRIMARY KEY (locataire_id, role)` |
| `designation_catalogue_catalogue_fk` | clé étrangère | `FOREIGN KEY (locataire_id, catalogue_id) REFERENCES referentiel.catalogue (locataire_id, id)` |

### `referentiel.type_identifiant`

- Créée par le changeset `vinafood:referentiel:001-type-identifiant` — ADR 0006
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `code` | VARCHAR(30) | oui |  |
| `libelles` | JSONB | oui |  |
| `portee` | VARCHAR(20) | oui |  |
| `algorithme_validation` | VARCHAR(30) | oui |  |
| `parametre_validation` | VARCHAR(120) | non |  |
| `sensibilite` | VARCHAR(10) | oui |  |
| `caracteres_visibles` | SMALLINT | oui |  |
| `est_unique` | BOOLEAN | oui |  |
| `exige_motif_demasquage` | BOOLEAN | oui |  |
| `est_actif` | BOOLEAN | oui |  |
| `justification_activation` | VARCHAR(500) | non |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `type_identifiant_portee_ck` | vérification | `CHECK (portee IN ('LOCATAIRE', 'INSTALLATION'))` |
| `type_identifiant_sensibilite_ck` | vérification | `CHECK (sensibilite IN ('FAIBLE', 'MODEREE', 'ELEVEE'))` |
| `type_identifiant_visibles_ck` | vérification | `CHECK (caracteres_visibles BETWEEN 0 AND 4)` |
| `type_identifiant_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `type_identifiant_code_uk` | unicité | `UNIQUE (locataire_id, code)` |
| `type_identifiant_justification_ck` | vérification | `CHECK (sensibilite <> 'ELEVEE' OR NOT est_actif OR justification_activation IS NOT NULL)` |

Opérations d'API qui la nomment : `GET /api/v1/referentiels/types-identifiant` ; `POST /api/v1/referentiels/types-identifiant` ; `POST /api/v1/referentiels/types-identifiant/{id}/activation` ; `POST /api/v1/referentiels/types-identifiant/{id}/desactivation`

### `referentiel.valeur_catalogue`

- Créée par le changeset `vinafood:referentiel:004-catalogue` — ADR 0005
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `catalogue_id` | UUID | oui |  |
| `code` | VARCHAR(40) | oui |  |
| `libelles` | JSONB | oui |  |
| `ordre` | INTEGER | oui |  |
| `effet_du` | DATE | oui |  |
| `effet_au` | DATE | non |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |
| `est_suspendue` | BOOLEAN | oui | false |

| Contrainte | Nature | Définition |
|---|---|---|
| `valeur_catalogue_ordre_ck` | vérification | `CHECK (ordre BETWEEN 0 AND 9999)` |
| `valeur_catalogue_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `valeur_catalogue_catalogue_fk` | clé étrangère | `FOREIGN KEY (locataire_id, catalogue_id) REFERENCES referentiel.catalogue (locataire_id, id)` |
| `valeur_catalogue_code_uk` | unicité | `UNIQUE (locataire_id, catalogue_id, code)` |
| `valeur_catalogue_periode_ck` | vérification | `CHECK (effet_au IS NULL OR effet_au >= effet_du)` |
| `valeur_catalogue_cible_uk` | unicité | `UNIQUE (locataire_id, catalogue_id, id)` |

Index : `valeur_catalogue_liste_ix` (locataire_id, catalogue_id, ordre, code)

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/referentiels/catalogues` | `lister_5` |
| POST | `/api/v1/referentiels/catalogues` | `creer_4` |
| GET | `/api/v1/referentiels/catalogues/{id}` | `lireCatalogue` |
| PUT | `/api/v1/referentiels/catalogues/{id}` | `modifierCatalogue` |
| GET | `/api/v1/referentiels/catalogues/{id}/correspondances` | `lister_7` |
| POST | `/api/v1/referentiels/catalogues/{id}/correspondances` | `creer_6` |
| POST | `/api/v1/referentiels/catalogues/{id}/correspondances/{correspondanceId}/remplacement` | `remplacer` |
| GET | `/api/v1/referentiels/catalogues/{id}/valeurs` | `lister_6` |
| POST | `/api/v1/referentiels/catalogues/{id}/valeurs` | `creer_5` |
| PUT | `/api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}` | `modifier` |
| POST | `/api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}/reactivation` | `reactiverValeur` |
| POST | `/api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}/retrait` | `retirer` |
| POST | `/api/v1/referentiels/catalogues/{id}/valeurs/{valeurId}/suspension` | `suspendreValeur` |
| POST | `/api/v1/referentiels/designations` | `designer` |
| GET | `/api/v1/referentiels/resolutions` | `resoudre` |
| GET | `/api/v1/referentiels/types-identifiant` | `lister_4` |
| POST | `/api/v1/referentiels/types-identifiant` | `creer_3` |
| POST | `/api/v1/referentiels/types-identifiant/{id}/activation` | `activer` |
| POST | `/api/v1/referentiels/types-identifiant/{id}/desactivation` | `desactiver` |
