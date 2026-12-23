# Module `locataire`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

5 table(s), 30 opération(s) d'API.

## Exigences servies

Aucune exigence EF rattachée au carnet.

## Écrans

Aucun écran rattaché (module sans interface propre ou socle).

## Tables

### `locataire.locataire`

- Créée par le changeset `vinafood:locataire:001-registre` — ADR 0011, ADR 0017, ADR 0019, ADR 0020, ADR 0036, ADR 0189, VF-69
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid OR current_setting('app.portee', true) = 'plateforme')`, écriture `(current_setting('app.portee', true) = 'plateforme')`
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `code` | VARCHAR(40) | oui |  |
| `nom` | VARCHAR(150) | oui |  |
| `langues_actives` | VARCHAR(100) | oui |  |
| `fuseau_horaire` | VARCHAR(64) | oui |  |
| `administrateur_initial` | VARCHAR(200) | oui |  |
| `motif_suspension` | VARCHAR(500) | non |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |
| `modifie_le` | TIMESTAMPTZ | oui | now() |
| `destruction` | JSONB | non |  |
| `modules_inactifs` | TEXT[] | oui | '{}' |
| `offre_id` | UUID | non |  |
| `fournisseur_identite` | JSONB | non |  |
| `fournisseur_emetteur` | TEXT | non |  |
| `fournisseur_est_actif` | BOOLEAN | oui |  |
| `fournisseur_est_visible` | BOOLEAN | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `locataire_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `locataire_code_uk` | unicité | `UNIQUE (code)` |
| `locataire_offre_fk` | clé étrangère | `FOREIGN KEY (offre_id) REFERENCES plateforme.offre (offre_id)` |

Index : `locataire_emetteur_uk` unique ((fournisseur_identite ->> 'emetteur')) ; `locataire_fournisseur_emetteur_uk` unique (fournisseur_emetteur)

Opérations d'API qui la nomment : `GET /api/v1/plateforme/locataires` ; `POST /api/v1/plateforme/locataires` ; `GET /api/v1/plateforme/locataires/{id}` ; `GET /api/v1/plateforme/locataires/{id}/abonnement` ; `POST /api/v1/plateforme/locataires/{id}/abonnement` ; `GET /api/v1/plateforme/locataires/{id}/destruction` ; `POST /api/v1/plateforme/locataires/{id}/destruction` ; `POST /api/v1/plateforme/locataires/{id}/destruction/approbation` ; `GET /api/v1/plateforme/locataires/{id}/fournisseur-identite` ; `POST /api/v1/plateforme/locataires/{id}/fournisseur-identite` ; `GET /api/v1/plateforme/locataires/{id}/licences/releves` ; `GET /api/v1/plateforme/locataires/{id}/modules` ; `POST /api/v1/plateforme/locataires/{id}/modules` ; `POST /api/v1/plateforme/locataires/{id}/reactivation` ; `POST /api/v1/plateforme/locataires/{id}/suspension`

### `locataire.releve_licences`

- Créée par le changeset `vinafood:locataire:vf32-releves-licences` — ADR 0011, ADR 0114, ENF-16, VF-32
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `jour` | DATE | oui |  |
| `utilisateurs_actifs` | BIGINT | oui |  |
| `sites_actifs` | BIGINT | oui |  |
| `releve_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `releve_licences_pk` | clé primaire | `PRIMARY KEY (locataire_id, jour)` |
| `releve_licences_locataire_fk` | clé étrangère | `FOREIGN KEY (locataire_id) REFERENCES locataire.locataire (locataire_id)` |
| `releve_licences_decomptes_ck` | vérification | `CHECK (utilisateurs_actifs >= 0 AND sites_actifs >= 0)` |

### `plateforme.offre`

- Créée par le changeset `vinafood:locataire:006-offres` — ADR 0017, ADR 0020, ADR 0021
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_plateforme` : lecture `(current_setting('app.portee', true) = 'plateforme' OR offre_id IN (SELECT l.offre_id FROM locataire.locataire l))`, écriture `(current_setting('app.portee', true) = 'plateforme')`
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `offre_id` | UUID | oui |  |
| `code` | VARCHAR(40) | oui |  |
| `nom` | VARCHAR(150) | oui |  |
| `modules_inclus` | TEXT[] | oui | '{}' |
| `modules_optionnels` | TEXT[] | oui | '{}' |
| `licences_incluses` | INTEGER | oui |  |
| `plafond_licences` | INTEGER | non |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |
| `prix_abonnement` | NUMERIC(12, 2) | oui | 0 |
| `prix_licence_sus` | NUMERIC(12, 2) | oui | 0 |
| `prix_modules_codes` | TEXT[] | oui | '{}' |
| `prix_modules_montants` | NUMERIC(12, 2)[] | oui | '{}' |

| Contrainte | Nature | Définition |
|---|---|---|
| `offre_pk` | clé primaire | `PRIMARY KEY (offre_id)` |
| `offre_code_uk` | unicité | `UNIQUE (code)` |
| `offre_licences_ck` | vérification | `CHECK (licences_incluses >= 0 AND (plafond_licences IS NULL OR plafond_licences >= licences_incluses))` |
| `offre_prix_ck` | vérification | `CHECK (prix_abonnement >= 0 AND prix_licence_sus >= 0 AND cardinality(prix_modules_codes) = cardinality(prix_modules_montants))` |

Opérations d'API qui la nomment : `GET /api/v1/plateforme/offres` ; `POST /api/v1/plateforme/offres` ; `POST /api/v1/plateforme/offres/{id}` ; `POST /api/v1/plateforme/offres/{id}/tarif`

### `plateforme.prefacture`

- Créée par le changeset `vinafood:locataire:007-facturation` — ADR 0017, ADR 0021
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_plateforme` : lecture `(current_setting('app.portee', true) = 'plateforme')`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `prefacture_id` | UUID | oui |  |
| `periode` | CHAR(7) | oui |  |
| `locataire_facture` | UUID | oui |  |
| `code_locataire` | VARCHAR(40) | oui |  |
| `nom_locataire` | VARCHAR(150) | oui |  |
| `lignes` | JSONB | oui |  |
| `taxes` | JSONB | oui |  |
| `sous_total` | NUMERIC(14, 2) | oui |  |
| `total` | NUMERIC(14, 2) | oui |  |
| `validee_par` | VARCHAR(200) | non |  |
| `validee_le` | TIMESTAMPTZ | non |  |
| `calculee_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `prefacture_pk` | clé primaire | `PRIMARY KEY (prefacture_id)` |
| `prefacture_periode_uk` | unicité | `UNIQUE (locataire_facture, periode)` |

Opérations d'API qui la nomment : `GET /api/v1/plateforme/prefactures` ; `POST /api/v1/plateforme/prefactures/calcul` ; `GET /api/v1/plateforme/prefactures/export` ; `POST /api/v1/plateforme/prefactures/{id}/validation`

### `plateforme.taxe`

- Créée par le changeset `vinafood:locataire:007-facturation` — ADR 0017, ADR 0021
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_plateforme` : lecture `(current_setting('app.portee', true) = 'plateforme')`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `taxe_id` | UUID | oui |  |
| `code` | VARCHAR(20) | oui |  |
| `libelle` | VARCHAR(100) | oui |  |
| `taux` | NUMERIC(6, 3) | oui |  |
| `ordre` | INTEGER | oui |  |
| `active` | BOOLEAN | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `taxe_pk` | clé primaire | `PRIMARY KEY (taxe_id)` |
| `taxe_code_uk` | unicité | `UNIQUE (code)` |
| `taxe_taux_ck` | vérification | `CHECK (taux >= 0 AND taux <= 100)` |

Opérations d'API qui la nomment : `GET /api/v1/plateforme/taxes` ; `POST /api/v1/plateforme/taxes` ; `POST /api/v1/plateforme/taxes/{id}`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/connexion/organisations` | `lister_28` |
| GET | `/api/v1/connexion/organisations/{code}` | `lire_17` |
| GET | `/api/v1/licences/releves` | `listerRelevesLicences` |
| GET | `/api/v1/plateforme/locataires` | `lister_11` |
| POST | `/api/v1/plateforme/locataires` | `inscrire` |
| GET | `/api/v1/plateforme/locataires/{id}` | `lire_15` |
| GET | `/api/v1/plateforme/locataires/{id}/abonnement` | `lire_5` |
| POST | `/api/v1/plateforme/locataires/{id}/abonnement` | `attribuer` |
| GET | `/api/v1/plateforme/locataires/{id}/destruction` | `lire_4` |
| POST | `/api/v1/plateforme/locataires/{id}/destruction` | `demander_1` |
| POST | `/api/v1/plateforme/locataires/{id}/destruction/approbation` | `approuver_1` |
| GET | `/api/v1/plateforme/locataires/{id}/fournisseur-identite` | `lire_3` |
| POST | `/api/v1/plateforme/locataires/{id}/fournisseur-identite` | `definir_4` |
| GET | `/api/v1/plateforme/locataires/{id}/licences/releves` | `listerRelevesLicencesLocataire` |
| GET | `/api/v1/plateforme/locataires/{id}/modules` | `lire_2` |
| POST | `/api/v1/plateforme/locataires/{id}/modules` | `definir_3` |
| POST | `/api/v1/plateforme/locataires/{id}/reactivation` | `reactiver` |
| POST | `/api/v1/plateforme/locataires/{id}/suspension` | `suspendre` |
| GET | `/api/v1/plateforme/modules` | `lister_26` |
| GET | `/api/v1/plateforme/offres` | `lister_10` |
| POST | `/api/v1/plateforme/offres` | `creer_8` |
| POST | `/api/v1/plateforme/offres/{id}` | `modifier_2` |
| POST | `/api/v1/plateforme/offres/{id}/tarif` | `definir_2` |
| GET | `/api/v1/plateforme/prefactures` | `lister_25` |
| POST | `/api/v1/plateforme/prefactures/calcul` | `calculer` |
| GET | `/api/v1/plateforme/prefactures/export` | `exporter_2` |
| POST | `/api/v1/plateforme/prefactures/{id}/validation` | `valider` |
| GET | `/api/v1/plateforme/taxes` | `lister_9` |
| POST | `/api/v1/plateforme/taxes` | `creer_7` |
| POST | `/api/v1/plateforme/taxes/{id}` | `modifier_1` |
