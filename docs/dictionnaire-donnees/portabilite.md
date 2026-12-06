# Module `portabilite`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

1 table(s), 2 opération(s) d'API.

## Exigences servies

Aucune exigence EF rattachée au carnet.

## Écrans

Aucun écran rattaché (module sans interface propre ou socle).

## Tables

### `portabilite.export`

- Créée par le changeset `vinafood:portabilite:001-registre-des-exports` — ADR 0016
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `acteur` | VARCHAR(255) | oui |  |
| `motif` | VARCHAR(500) | oui |  |
| `demandee_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `export_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |

Index : `export_recents_ix` (locataire_id, demandee_le DESC)

Opérations d'API qui la nomment : `GET /api/v1/portabilite/exports` ; `POST /api/v1/portabilite/exports`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/portabilite/exports` | `lister_8` |
| POST | `/api/v1/portabilite/exports` | `exporter` |
