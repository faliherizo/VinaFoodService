# Module `configuration`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

3 table(s), 11 opération(s) d'API.

## Exigences servies

- EF-60 — VF-25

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

Opérations d'API qui la nomment : `GET /api/v1/configuration/tableau-de-bord` ; `POST /api/v1/configuration/tableau-de-bord`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/configuration/aides` | `lister_29` |
| GET | `/api/v1/configuration/aides/{cle}` | `lire_10` |
| POST | `/api/v1/configuration/aides/{cle}` | `definir_9` |
| POST | `/api/v1/configuration/aides/{cle}/retrait` | `retirer_1` |
| GET | `/api/v1/configuration/formulaires` | `lister_16` |
| POST | `/api/v1/configuration/formulaires` | `creer_12` |
| POST | `/api/v1/configuration/formulaires/{id}/brouillon` | `rediger` |
| POST | `/api/v1/configuration/formulaires/{id}/publication` | `publier` |
| GET | `/api/v1/configuration/session` | `lire_19` |
| GET | `/api/v1/configuration/tableau-de-bord` | `lire_9` |
| POST | `/api/v1/configuration/tableau-de-bord` | `definir_8` |
