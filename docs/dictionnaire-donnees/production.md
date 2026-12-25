# Module `production`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

4 table(s), 12 opération(s) d'API.

## Exigences servies

- EF-14 — VF-98
- EF-38 — VF-40
- EF-45 — VF-13
- EF-46 — VF-13
- EF-50 — VF-13, VF-98
- EF-58 — VF-40
- EF-62 — VF-39
- EF-63 — VF-39

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [02 — Ma journée (chef cuisinier, tablette)](../maquettes/ecrans/02-journee-du-site.md) | `/site/journee` | oui |
| [15 — Registres : congélation, surplus, pertes (tablette)](../maquettes/ecrans/15-registres.md) | `/site/registres` | oui |

## Tables

### `production.parametres`

- Créée par le changeset `vinafood:production:001-production-surplus-pertes` — ADR 0040, EF-45, EF-46, EF-50, VF-13
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `seuil_ecart` | INTEGER | oui |  |
| `duree_conservation` | INTEGER | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(200) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_seuil_ck` | vérification | `CHECK (seuil_ecart BETWEEN 0 AND 100)` |
| `parametres_duree_ck` | vérification | `CHECK (duree_conservation BETWEEN 1 AND 30)` |
| `parametres_version_ck` | vérification | `CHECK (version >= 1)` |

Opérations d'API qui la nomment : `GET /api/v1/production/parametres` ; `PUT /api/v1/production/parametres`

### `production.perte`

- Créée par le changeset `vinafood:production:001-production-surplus-pertes` — ADR 0040, EF-45, EF-46, EF-50, VF-13
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `jour` | DATE | oui |  |
| `type_repas_id` | UUID | non |  |
| `objet_nature` | VARCHAR(10) | oui |  |
| `objet_id` | UUID | oui |  |
| `objet_nom` | VARCHAR(200) | oui |  |
| `quantite` | NUMERIC(9, 3) | oui |  |
| `unite_id` | UUID | non |  |
| `categorie_id` | UUID | oui |  |
| `cause_id` | UUID | oui |  |
| `lieu_id` | UUID | non |  |
| `commentaire` | VARCHAR(500) | non |  |
| `valeur` | NUMERIC(12, 2) | non |  |
| `valeur_partielle` | BOOLEAN | oui |  |
| `depassement_confirme` | BOOLEAN | oui |  |
| `corrige_id` | UUID | non |  |
| `motif_correction` | VARCHAR(200) | non |  |
| `saisie_par` | VARCHAR(200) | oui |  |
| `saisie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `perte_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `perte_correction_uk` | unicité | `UNIQUE (locataire_id, corrige_id)` |
| `perte_nature_ck` | vérification | `CHECK (objet_nature IN ('METS', 'DENREE'))` |
| `perte_unite_ck` | vérification | `CHECK ((objet_nature = 'METS') = (unite_id IS NULL))` |
| `perte_quantite_ck` | vérification | `CHECK (quantite BETWEEN 0 AND 100000 AND (quantite > 0 OR corrige_id IS NOT NULL))` |
| `perte_correction_ck` | vérification | `CHECK ((corrige_id IS NULL) = (motif_correction IS NULL))` |
| `perte_valeur_ck` | vérification | `CHECK (valeur IS NULL OR valeur >= 0)` |

Index : `perte_site_ix` (locataire_id, site_id, jour)

Opérations d'API qui la nomment : `GET /api/v1/production/pertes` ; `POST /api/v1/production/pertes` ; `POST /api/v1/production/pertes/{id}/corrections`

### `production.production`

- Créée par le changeset `vinafood:production:001-production-surplus-pertes` — ADR 0040, EF-45, EF-46, EF-50, VF-13
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `jour` | DATE | oui |  |
| `type_repas_id` | UUID | oui |  |
| `recette_id` | UUID | oui |  |
| `nom_mets` | VARCHAR(200) | oui |  |
| `planifiee` | NUMERIC(9, 3) | oui |  |
| `produite` | NUMERIC(9, 3) | non |  |
| `servie` | NUMERIC(9, 3) | non |  |
| `motif_ecart` | VARCHAR(200) | non |  |
| `saisie_par` | VARCHAR(200) | oui |  |
| `saisie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `production_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `production_mets_uk` | unicité | `UNIQUE (locataire_id, site_id, jour, type_repas_id, recette_id)` |
| `production_quantites_ck` | vérification | `CHECK (planifiee BETWEEN 0 AND 100000 AND (produite IS NULL OR produite BETWEEN 0 AND 100000) AND (servie IS NULL OR (produite IS NOT NULL AND servie BETWEEN 0 AND produite)))` |

Opérations d'API qui la nomment : `GET /api/v1/production/denrees` ; `GET /api/v1/production/journee` ; `GET /api/v1/production/mets` ; `GET /api/v1/production/parametres` ; `PUT /api/v1/production/parametres` ; `GET /api/v1/production/pertes` ; `POST /api/v1/production/pertes` ; `POST /api/v1/production/pertes/{id}/corrections` ; `PUT /api/v1/production/productions` ; `GET /api/v1/production/references` ; `GET /api/v1/production/surplus` ; `POST /api/v1/production/surplus`

### `production.surplus`

- Créée par le changeset `vinafood:production:001-production-surplus-pertes` — ADR 0040, EF-45, EF-46, EF-50, VF-13
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `jour` | DATE | oui |  |
| `type_repas_id` | UUID | oui |  |
| `recette_id` | UUID | oui |  |
| `nom_mets` | VARCHAR(200) | oui |  |
| `portions` | NUMERIC(9, 3) | oui |  |
| `utiliser_au_plus_tard` | DATE | oui |  |
| `lieu_id` | UUID | oui |  |
| `nom_lieu` | VARCHAR(200) | oui |  |
| `production_id` | UUID | non |  |
| `saisie_par` | VARCHAR(200) | oui |  |
| `saisie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `surplus_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `surplus_production_fk` | clé étrangère | `FOREIGN KEY (locataire_id, production_id) REFERENCES production.production (locataire_id, id)` |
| `surplus_portions_ck` | vérification | `CHECK (portions > 0 AND portions <= 100000)` |
| `surplus_limite_ck` | vérification | `CHECK (utiliser_au_plus_tard BETWEEN jour AND jour + 30)` |

Index : `surplus_site_ix` (locataire_id, site_id, utiliser_au_plus_tard)

Opérations d'API qui la nomment : `GET /api/v1/production/surplus` ; `POST /api/v1/production/surplus`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/production/denrees` | `rechercherDenreesProduction` |
| GET | `/api/v1/production/journee` | `lireJourneeProduction` |
| GET | `/api/v1/production/mets` | `listerMetsProduction` |
| GET | `/api/v1/production/parametres` | `lireParametresProduction` |
| PUT | `/api/v1/production/parametres` | `remplacerParametresProduction` |
| GET | `/api/v1/production/pertes` | `listerPertes` |
| POST | `/api/v1/production/pertes` | `enregistrerPerte` |
| POST | `/api/v1/production/pertes/{id}/corrections` | `corrigerPerte` |
| PUT | `/api/v1/production/productions` | `enregistrerProduction` |
| GET | `/api/v1/production/references` | `lireReferencesProduction` |
| GET | `/api/v1/production/surplus` | `listerSurplus` |
| POST | `/api/v1/production/surplus` | `enregistrerSurplus` |
