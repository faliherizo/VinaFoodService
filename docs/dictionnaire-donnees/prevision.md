# Module `prevision`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

7 table(s), 17 opération(s) d'API.

## Exigences servies

- EF-08 — VF-87
- EF-10 — VF-87
- EF-13 — VF-51, VF-81, VF-87
- EF-14 — VF-51, VF-81
- EF-15 — VF-51, VF-81
- EF-16 — VF-51, VF-81, VF-87
- EF-17 — VF-07
- EF-19 — VF-07
- EF-23 — VF-17
- EF-24 — VF-17
- EF-25 — VF-18
- EF-28 — VF-20
- EF-32 — VF-87
- EF-33 — VF-87
- EF-52 — VF-87
- EF-55 — VF-16, VF-81
- EF-60 — VF-81
- EF-62 — VF-39
- EF-63 — VF-39
- EF-64 — VF-18

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [02 — Ma journée (chef cuisinier, tablette)](../maquettes/ecrans/02-journee-du-site.md) | `/site/journee` | oui |
| [08 — Contingents, cédules et présences](../maquettes/ecrans/08-contingents-presences.md) | `/planification/contingents` | oui |
| [09 — Cycle de menus et règles de composition](../maquettes/ecrans/09-cycles-et-menus.md) | `/planification/cycles`, `/planification/cycles/:id`, `/planification/regles` | oui |
| [10 — Recommandations de menus et simulation](../maquettes/ecrans/10-recommandations-simulation.md) | `/planification/recommandations` | oui |
| [11 — Prévisions de présence et quantités recommandées](../maquettes/ecrans/11-previsions.md) | `/planification/previsions` | oui |
| [23 — Administration : référentiels, paramètres, rôles, connecteurs et reprise](../maquettes/ecrans/23-administration.md) | `/administration/catalogues`, `/administration/parametres`, `/administration/acces`, `/administration/connecteurs` | oui |

## Tables

### `prevision.cedule`

- Créée par le changeset `vinafood:prevision:001-contingents-cedules` — EF-17, VF-07a
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `contingent_id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `jours_presents` | INTEGER | oui |  |
| `jours_absents` | INTEGER | oui |  |
| `premiere_arrivee` | DATE | oui |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `cedule_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `cedule_arrivee_uk` | unicité | `UNIQUE (locataire_id, contingent_id, site_id, premiere_arrivee)` |
| `cedule_contingent_fk` | clé étrangère | `FOREIGN KEY (locataire_id, contingent_id) REFERENCES prevision.contingent (locataire_id, id)` |
| `cedule_presents_ck` | vérification | `CHECK (jours_presents BETWEEN 1 AND 60)` |
| `cedule_absents_ck` | vérification | `CHECK (jours_absents BETWEEN 0 AND 60)` |

Index : `cedule_site_ix` (locataire_id, site_id, premiere_arrivee)

Opérations d'API qui la nomment : `POST /api/v1/prevision/contingents/{id}/cedules`

### `prevision.contingent`

- Créée par le changeset `vinafood:prevision:001-contingents-cedules` — EF-17, VF-07a
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `nom` | VARCHAR(150) | oui |  |
| `effectif` | INTEGER | oui |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `contingent_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `contingent_nom_uk` | unicité | `UNIQUE (locataire_id, nom)` |
| `contingent_effectif_ck` | vérification | `CHECK (effectif BETWEEN 1 AND 100000)` |

Opérations d'API qui la nomment : `GET /api/v1/prevision/contingents` ; `POST /api/v1/prevision/contingents` ; `POST /api/v1/prevision/contingents/{id}/cedules`

### `prevision.facteur`

- Créée par le changeset `vinafood:prevision:002-presences-facteurs-parametres` — ADR 0040, EF-55, VF-16
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `nature` | VARCHAR(20) | oui |  |
| `type_id` | UUID | oui |  |
| `du` | DATE | oui |  |
| `au` | DATE | oui |  |
| `effet_pourcentage` | INTEGER | oui |  |
| `description` | VARCHAR(200) | oui |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `facteur_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `facteur_nature_ck` | vérification | `CHECK (nature IN ('TRAVAUX', 'EVENEMENT'))` |
| `facteur_periode_ck` | vérification | `CHECK (au >= du AND au - du < 366)` |
| `facteur_effet_ck` | vérification | `CHECK (effet_pourcentage BETWEEN -100 AND 200)` |

Index : `facteur_site_ix` (locataire_id, site_id, du)

Opérations d'API qui la nomment : `GET /api/v1/prevision/facteurs` ; `POST /api/v1/prevision/facteurs` ; `DELETE /api/v1/prevision/facteurs/{id}`

### `prevision.parametres`

- Créée par le changeset `vinafood:prevision:002-presences-facteurs-parametres` — ADR 0040, EF-55, VF-16
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `strategie` | VARCHAR(40) | oui |  |
| `fenetre_jours` | INTEGER | oui |  |
| `minimum_observations` | INTEGER | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(200) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_fenetre_ck` | vérification | `CHECK (fenetre_jours BETWEEN 7 AND 90)` |
| `parametres_minimum_ck` | vérification | `CHECK (minimum_observations BETWEEN 1 AND 60 AND minimum_observations <= fenetre_jours)` |
| `parametres_version_ck` | vérification | `CHECK (version >= 1)` |

Opérations d'API qui la nomment : `GET /api/v1/prevision/parametres` ; `PUT /api/v1/prevision/parametres` ; `GET /api/v1/prevision/popularite/parametres` ; `PUT /api/v1/prevision/popularite/parametres` ; `GET /api/v1/prevision/quantites/parametres` ; `PUT /api/v1/prevision/quantites/parametres`

### `prevision.parametres_popularite`

- Créée par le changeset `vinafood:prevision:003-parametres-popularite` — ADR 0040, EF-23, EF-24, VF-17
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `strategie` | VARCHAR(40) | oui |  |
| `fenetre_jours` | INTEGER | oui |  |
| `ecart_saison_jours` | INTEGER | oui |  |
| `minimum_observations` | INTEGER | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(200) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_popularite_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_popularite_fenetre_ck` | vérification | `CHECK (fenetre_jours BETWEEN 28 AND 730)` |
| `parametres_popularite_saison_ck` | vérification | `CHECK (ecart_saison_jours BETWEEN 7 AND 91)` |
| `parametres_popularite_minimum_ck` | vérification | `CHECK (minimum_observations BETWEEN 1 AND 60)` |
| `parametres_popularite_version_ck` | vérification | `CHECK (version >= 1)` |

### `prevision.parametres_quantites`

- Créée par le changeset `vinafood:prevision:004-parametres-quantites` — ADR 0040, EF-25, EF-64, VF-18
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `strategie` | VARCHAR(40) | oui |  |
| `fenetre_jours` | INTEGER | oui |  |
| `minimum_observations` | INTEGER | oui |  |
| `deduire_surplus` | BOOLEAN | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(200) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_quantites_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_quantites_fenetre_ck` | vérification | `CHECK (fenetre_jours BETWEEN 7 AND 365)` |
| `parametres_quantites_minimum_ck` | vérification | `CHECK (minimum_observations BETWEEN 1 AND 60)` |
| `parametres_quantites_version_ck` | vérification | `CHECK (version >= 1)` |

### `prevision.presence_reelle`

- Créée par le changeset `vinafood:prevision:002-presences-facteurs-parametres` — ADR 0040, EF-55, VF-16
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
| `nombre` | INTEGER | oui |  |
| `saisie_par` | VARCHAR(200) | oui |  |
| `saisie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `presence_reelle_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `presence_reelle_repas_uk` | unicité | `UNIQUE (locataire_id, site_id, jour, type_repas_id)` |
| `presence_reelle_nombre_ck` | vérification | `CHECK (nombre BETWEEN 0 AND 100000)` |

Opérations d'API qui la nomment : `PUT /api/v1/prevision/presences-reelles`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/prevision/contingents` | `listerContingents` |
| POST | `/api/v1/prevision/contingents` | `creerContingent` |
| POST | `/api/v1/prevision/contingents/{id}/cedules` | `definirCedule` |
| GET | `/api/v1/prevision/facteurs` | `listerFacteurs` |
| POST | `/api/v1/prevision/facteurs` | `declarerFacteur` |
| DELETE | `/api/v1/prevision/facteurs/{id}` | `retirerFacteur` |
| GET | `/api/v1/prevision/parametres` | `lireParametresPrevision` |
| PUT | `/api/v1/prevision/parametres` | `remplacerParametresPrevision` |
| GET | `/api/v1/prevision/popularite/parametres` | `lireParametresPopularite` |
| PUT | `/api/v1/prevision/popularite/parametres` | `remplacerParametresPopularite` |
| GET | `/api/v1/prevision/popularites` | `estimerPopularite` |
| PUT | `/api/v1/prevision/presences-reelles` | `enregistrerPresenceReelle` |
| GET | `/api/v1/prevision/previsions` | `prevoirPresences` |
| GET | `/api/v1/prevision/quantites` | `recommanderQuantites` |
| GET | `/api/v1/prevision/quantites/parametres` | `lireParametresQuantites` |
| PUT | `/api/v1/prevision/quantites/parametres` | `remplacerParametresQuantites` |
| GET | `/api/v1/prevision/types` | `listerTypesPrevision` |
