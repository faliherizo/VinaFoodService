# Module `incident`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

2 table(s), 6 opération(s) d'API.

## Exigences servies

Aucune exigence EF rattachée au carnet.

## Écrans

Aucun écran rattaché (module sans interface propre ou socle).

## Tables

### `incident.evenement_securite`

- Créée par le changeset `vinafood:incident:001-evenements-et-seuils` — ADR 0040, ADR 0104, ADR 0196
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `nature` | VARCHAR(40) | oui |  |
| `acteur_en_cause` | VARCHAR(255) | oui |  |
| `signale_le` | TIMESTAMPTZ | oui |  |
| `rubriques` | JSONB | oui |  |
| `rapport` | JSONB | non |  |
| `clos_le` | TIMESTAMPTZ | non |  |
| `nombre_constate` | BIGINT | non |  |
| `seuil_applique` | INTEGER | non |  |
| `fenetre_minutes` | INTEGER | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `evenement_securite_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `evenement_securite_cloture_ck` | vérification | `CHECK ((rapport IS NULL) = (clos_le IS NULL))` |
| `evenement_securite_facteurs_ck` | vérification | `CHECK ((nombre_constate IS NULL AND seuil_applique IS NULL AND fenetre_minutes IS NULL) OR (nombre_constate >= 0 AND seuil_applique IS NOT NULL AND fenetre_minutes IS NOT NULL))` |

Index : `evenement_securite_recents_ix` (locataire_id, signale_le DESC) ; `evenement_securite_ouverts_ix` (locataire_id, acteur_en_cause, signale_le) WHERE clos_le IS NULL ; `evenement_securite_ouverts_ix` (locataire_id, acteur_en_cause, nature, signale_le) WHERE clos_le IS NULL

### `incident.seuils_detection`

- Créée par le changeset `vinafood:incident:001-evenements-et-seuils` — ADR 0040, ADR 0104, ADR 0196
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `echecs_seuil` | INTEGER | oui |  |
| `echecs_fenetre_minutes` | INTEGER | oui |  |
| `exports_seuil` | INTEGER | oui |  |
| `exports_fenetre_minutes` | INTEGER | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `seuils_detection_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `seuils_detection_echecs_seuil_ck` | vérification | `CHECK (echecs_seuil BETWEEN 1 AND 1000)` |
| `seuils_detection_echecs_fenetre_ck` | vérification | `CHECK (echecs_fenetre_minutes BETWEEN 1 AND 1440)` |
| `seuils_detection_exports_seuil_ck` | vérification | `CHECK (exports_seuil BETWEEN 1 AND 1000)` |
| `seuils_detection_exports_fenetre_ck` | vérification | `CHECK (exports_fenetre_minutes BETWEEN 1 AND 1440)` |
| `seuils_detection_version_ck` | vérification | `CHECK (version >= 1)` |

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/securite/evenements` | `lister_22` |
| GET | `/api/v1/securite/evenements/{id}` | `lire_14` |
| POST | `/api/v1/securite/evenements/{id}/cloture` | `clore` |
| POST | `/api/v1/securite/evenements/{id}/rubriques` | `completer` |
| GET | `/api/v1/securite/seuils` | `lireSeuilsDetection` |
| PUT | `/api/v1/securite/seuils` | `remplacerSeuilsDetection` |
