# Module `configuration`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

5 table(s), 14 opération(s) d'API.

## Exigences servies

- EF-43 — VF-84
- EF-47 — VF-56, VF-84
- EF-51 — VF-52
- EF-52 — VF-52
- EF-53 — VF-52
- EF-60 — VF-25, VF-52, VF-56

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [01 — Tableau de bord et alertes](../maquettes/ecrans/01-tableau-de-bord.md) | `/`, `/alertes` | oui |

## Tables

### `configuration.complement_aide`

- Créée par le changeset `vinafood:configuration:003-complement-aide` — ADR 0029
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `cle_ecran` | VARCHAR(60) | oui |  |
| `blocs` | JSONB | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `complement_aide_pk` | clé primaire | `PRIMARY KEY (locataire_id, cle_ecran)` |

### `configuration.formulaire`

- Créée par le changeset `vinafood:configuration:002-formulaires`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `code` | VARCHAR(40) | oui |  |
| `libelles` | JSONB | oui |  |
| `versions` | JSONB | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `formulaire_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `formulaire_code_uk` | unicité | `UNIQUE (locataire_id, code)` |

Opérations d'API qui la nomment : `GET /api/v1/configuration/formulaires` ; `POST /api/v1/configuration/formulaires` ; `POST /api/v1/configuration/formulaires/{id}/brouillon` ; `POST /api/v1/configuration/formulaires/{id}/publication`

### `configuration.profil_tableau`

- Créée par le changeset `vinafood:configuration:004-profils-tableau-de-bord` — ADR 0040, ADR 0180, EF-60, VF-52
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `nom` | VARCHAR(80) | oui |  |
| `priorite` | SMALLINT | oui |  |
| `indicateurs` | JSONB | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(200) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `profil_tableau_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `profil_tableau_nom_ck` | vérification | `CHECK (char_length(btrim(nom)) BETWEEN 1 AND 80)` |
| `profil_tableau_priorite_ck` | vérification | `CHECK (priorite BETWEEN 1 AND 99)` |
| `profil_tableau_indicateurs_ck` | vérification | `CHECK (jsonb_typeof(indicateurs) = 'array')` |
| `profil_tableau_version_ck` | vérification | `CHECK (version >= 0)` |

Index : `profil_tableau_nom_uk` unique (locataire_id, lower(nom))

### `configuration.profil_tableau_role`

- Créée par le changeset `vinafood:configuration:004-profils-tableau-de-bord` — ADR 0040, ADR 0180, EF-60, VF-52
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `role_id` | UUID | oui |  |
| `profil_id` | UUID | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `profil_tableau_role_pk` | clé primaire | `PRIMARY KEY (locataire_id, role_id)` |
| `profil_tableau_role_profil_fk` | clé étrangère | `FOREIGN KEY (locataire_id, profil_id) REFERENCES configuration.profil_tableau (locataire_id, id) ON DELETE CASCADE` |

Index : `profil_tableau_role_profil_ix` (locataire_id, profil_id)

### `configuration.tableau_de_bord`

- Créée par le changeset `vinafood:configuration:001-tableau-de-bord`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `indicateurs` | JSONB | oui | '[]'::jsonb |

| Contrainte | Nature | Définition |
|---|---|---|
| `tableau_de_bord_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |

Opérations d'API qui la nomment : `GET /api/v1/configuration/tableau-de-bord` ; `POST /api/v1/configuration/tableau-de-bord` ; `POST /api/v1/configuration/tableau-de-bord/profils` ; `PUT /api/v1/configuration/tableau-de-bord/profils/{id}` ; `POST /api/v1/configuration/tableau-de-bord/profils/{id}/retrait`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/configuration/aides` | `lister_29` |
| GET | `/api/v1/configuration/aides/{cle}` | `lire_9` |
| POST | `/api/v1/configuration/aides/{cle}` | `definir_8` |
| POST | `/api/v1/configuration/aides/{cle}/retrait` | `retirer_1` |
| GET | `/api/v1/configuration/formulaires` | `lister_16` |
| POST | `/api/v1/configuration/formulaires` | `creer_12` |
| POST | `/api/v1/configuration/formulaires/{id}/brouillon` | `rediger` |
| POST | `/api/v1/configuration/formulaires/{id}/publication` | `publier` |
| GET | `/api/v1/configuration/session` | `lire_18` |
| GET | `/api/v1/configuration/tableau-de-bord` | `lire_8` |
| POST | `/api/v1/configuration/tableau-de-bord` | `definir_7` |
| POST | `/api/v1/configuration/tableau-de-bord/profils` | `creerProfilTableauDeBord` |
| PUT | `/api/v1/configuration/tableau-de-bord/profils/{id}` | `modifierProfilTableauDeBord` |
| POST | `/api/v1/configuration/tableau-de-bord/profils/{id}/retrait` | `retirerProfilTableauDeBord` |
