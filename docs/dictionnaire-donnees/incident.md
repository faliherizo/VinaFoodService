# Module `incident`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

2 table(s), 6 opération(s) d'API.

## Exigences servies

Aucune exigence EF rattachée au carnet.

## Écrans

Aucun écran rattaché (module sans interface propre ou socle).

## Tables

### `incident.evenement_securite`

- Créée par le changeset `vinafood:incident:001-evenements-et-seuils`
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

| Contrainte | Nature | Définition |
|---|---|---|
| `evenement_securite_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `evenement_securite_cloture_ck` | vérification | `CHECK ((rapport IS NULL) = (clos_le IS NULL))` |

Index : `evenement_securite_recents_ix` (locataire_id, signale_le DESC) ; `evenement_securite_ouverts_ix` (locataire_id, acteur_en_cause, signale_le) WHERE clos_le IS NULL

### `incident.seuils_detection`

- Créée par le changeset `vinafood:incident:001-evenements-et-seuils`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `seuil` | INTEGER | oui |  |
| `fenetre_minutes` | INTEGER | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `seuils_detection_seuil_ck` | vérification | `CHECK (seuil BETWEEN 1 AND 1000)` |
| `seuils_detection_fenetre_ck` | vérification | `CHECK (fenetre_minutes BETWEEN 1 AND 1440)` |
| `seuils_detection_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/securite/evenements` | `lister_22` |
| GET | `/api/v1/securite/evenements/{id}` | `lire_15` |
| POST | `/api/v1/securite/evenements/{id}/cloture` | `clore` |
| POST | `/api/v1/securite/evenements/{id}/rubriques` | `completer` |
| GET | `/api/v1/securite/seuils` | `lire_1` |
| POST | `/api/v1/securite/seuils` | `definir_1` |
