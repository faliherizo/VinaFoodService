# Module `recette`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

8 table(s), 18 opération(s) d'API.

## Exigences servies

- EF-01 — VF-04
- EF-02 — VF-05, VF-05b, VF-88, VF-89
- EF-03 — VF-04, VF-42
- EF-04 — VF-04
- EF-05 — VF-04, VF-88
- EF-06 — VF-04
- EF-07 — VF-04b
- EF-08 — VF-88
- EF-11 — VF-89
- EF-23 — VF-42
- EF-25 — VF-42
- EF-27 — VF-89
- EF-28 — VF-42
- EF-30 — VF-05b
- EF-58 — VF-42
- EF-64 — VF-42

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [06 — Bottin de recettes, fiche recette, recette en cuisine](../maquettes/ecrans/06-recettes.md) | `/planification/recettes`, `/planification/recettes/:id`, `/planification/recettes/:id/cuisine` | oui |
| [20 — Espace résident (menu du jour, traiteur) et examen des demandes](../maquettes/ecrans/20-espace-resident-traiteur.md) | `/resident/menu-du-jour`, `/resident/traiteur`, `/resident/traiteur/nouvelle`, `/site/traiteur` | oui |

## Tables

### `recette.etape`

- Créée par le changeset `vinafood:recette:001-recettes-versions` — ADR 0113, EF-01, EF-03, EF-06, VF-04
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE
- Déclencheur `etape_immuable` before insert or update or delete

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `recette_id` | UUID | oui |  |
| `numero_version` | INTEGER | oui |  |
| `numero` | INTEGER | oui |  |
| `texte` | VARCHAR(1000) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `etape_pk` | clé primaire | `PRIMARY KEY (locataire_id, recette_id, numero_version, numero)` |
| `etape_version_fk` | clé étrangère | `FOREIGN KEY (locataire_id, recette_id, numero_version) REFERENCES recette.version_recette (locataire_id, recette_id, numero)` |
| `etape_numero_ck` | vérification | `CHECK (numero BETWEEN 1 AND 40)` |

### `recette.ingredient`

- Créée par le changeset `vinafood:recette:001-recettes-versions` — ADR 0113, EF-01, EF-03, EF-06, VF-04
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE
- Déclencheur `ingredient_immuable` before insert or update or delete

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `recette_id` | UUID | oui |  |
| `numero_version` | INTEGER | oui |  |
| `rang` | INTEGER | oui |  |
| `denree_id` | UUID | oui |  |
| `quantite` | NUMERIC(9, 3) | oui |  |
| `unite_id` | UUID | oui |  |
| `precision_saisie` | VARCHAR(100) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ingredient_pk` | clé primaire | `PRIMARY KEY (locataire_id, recette_id, numero_version, rang)` |
| `ingredient_version_fk` | clé étrangère | `FOREIGN KEY (locataire_id, recette_id, numero_version) REFERENCES recette.version_recette (locataire_id, recette_id, numero)` |
| `ingredient_rang_ck` | vérification | `CHECK (rang BETWEEN 1 AND 60)` |
| `ingredient_quantite_ck` | vérification | `CHECK (quantite > 0 AND quantite <= 100000)` |

Index : `ingredient_denree_ix` (locataire_id, denree_id)

### `recette.parametres_nutrition`

- Créée par le changeset `vinafood:recette:006-parametres-nutrition` — ADR 0040, ADR 0118, EF-30, VF-05b
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (unite_masse_id, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `unite_masse_id` | UUID | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_nutrition_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_nutrition_version_ck` | vérification | `CHECK (version >= 1)` |

### `recette.photo`

- Créée par le changeset `vinafood:recette:005-photos` — ADR 0040, ADR 0117, EF-07, VF-04b
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE (texte_remplacement, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `recette_id` | UUID | oui |  |
| `rang` | INTEGER | oui |  |
| `texte_remplacement` | VARCHAR(250) | oui |  |
| `type_media` | VARCHAR(20) | oui |  |
| `largeur` | INTEGER | oui |  |
| `hauteur` | INTEGER | oui |  |
| `octets` | INTEGER | oui |  |
| `version` | BIGINT | oui |  |
| `ajoutee_par` | VARCHAR(255) | oui |  |
| `ajoutee_le` | TIMESTAMPTZ | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `photo_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `photo_recette_fk` | clé étrangère | `FOREIGN KEY (locataire_id, recette_id) REFERENCES recette.recette (locataire_id, id)` |
| `photo_rang_uk` | unicité | `UNIQUE (locataire_id, recette_id, rang)` |
| `photo_rang_ck` | vérification | `CHECK (rang >= 1)` |
| `photo_texte_ck` | vérification | `CHECK (char_length(btrim(texte_remplacement)) >= 1)` |
| `photo_type_ck` | vérification | `CHECK (type_media IN ('image/jpeg', 'image/png'))` |
| `photo_dimensions_ck` | vérification | `CHECK (largeur BETWEEN 1 AND 2048 AND hauteur BETWEEN 1 AND 2048)` |
| `photo_octets_ck` | vérification | `CHECK (octets >= 1)` |
| `photo_version_ck` | vérification | `CHECK (version >= 0)` |

Opérations d'API qui la nomment : `GET /api/v1/recette/recettes/{id}/photos` ; `POST /api/v1/recette/recettes/{id}/photos` ; `DELETE /api/v1/recette/recettes/{id}/photos/{photoId}` ; `PUT /api/v1/recette/recettes/{id}/photos/{photoId}` ; `GET /api/v1/recette/recettes/{id}/photos/{photoId}/contenu`

### `recette.recette`

- Créée par le changeset `vinafood:recette:001-recettes-versions` — ADR 0113, EF-01, EF-03, EF-06, VF-04
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (nom, nom_normalise, type_plat_id, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `nom` | VARCHAR(120) | oui |  |
| `nom_normalise` | VARCHAR(120) | oui |  |
| `type_plat_id` | UUID | oui |  |
| `version` | BIGINT | oui | 0 |
| `modifie_par` | VARCHAR(255) | non |  |
| `modifie_le` | TIMESTAMPTZ | oui | now() |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `recette_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `recette_mets_uk` | unicité | `UNIQUE (locataire_id, nom_normalise)` |
| `recette_version_ck` | vérification | `CHECK (version >= 0)` |

Index : `recette_type_plat_ix` (locataire_id, type_plat_id)

Opérations d'API qui la nomment : `GET /api/v1/recette/denrees` ; `GET /api/v1/recette/nutrition/parametres` ; `PUT /api/v1/recette/nutrition/parametres` ; `GET /api/v1/recette/recettes` ; `POST /api/v1/recette/recettes` ; `GET /api/v1/recette/recettes/{id}` ; `PUT /api/v1/recette/recettes/{id}` ; `PUT /api/v1/recette/recettes/{id}/brouillon` ; `POST /api/v1/recette/recettes/{id}/brouillon/activation` ; `GET /api/v1/recette/recettes/{id}/photos` ; `POST /api/v1/recette/recettes/{id}/photos` ; `DELETE /api/v1/recette/recettes/{id}/photos/{photoId}` ; `PUT /api/v1/recette/recettes/{id}/photos/{photoId}` ; `GET /api/v1/recette/recettes/{id}/photos/{photoId}/contenu` ; `POST /api/v1/recette/recettes/{id}/versions` ; `GET /api/v1/recette/recettes/{id}/versions/{numero}` ; `GET /api/v1/recette/recettes/{id}/versions/{numero}/nutrition` ; `GET /api/v1/recette/references`

### `recette.substitut`

- Créée par le changeset `vinafood:recette:004-substituts` — EF-02, VF-05
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE
- Déclencheur `substitut_immuable` before insert or update or delete

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `recette_id` | UUID | oui |  |
| `numero_version` | INTEGER | oui |  |
| `rang` | INTEGER | oui |  |
| `ordre` | INTEGER | oui |  |
| `denree_id` | UUID | oui |  |
| `quantite` | NUMERIC(9, 3) | oui |  |
| `unite_id` | UUID | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `substitut_pk` | clé primaire | `PRIMARY KEY (locataire_id, recette_id, numero_version, rang, ordre)` |
| `substitut_ingredient_fk` | clé étrangère | `FOREIGN KEY (locataire_id, recette_id, numero_version, rang) REFERENCES recette.ingredient (locataire_id, recette_id, numero_version, rang) DEFERRABLE INITIALLY DEFERRED` |
| `substitut_denree_uk` | unicité | `UNIQUE (locataire_id, recette_id, numero_version, rang, denree_id)` |
| `substitut_ordre_ck` | vérification | `CHECK (ordre BETWEEN 1 AND 10)` |
| `substitut_quantite_ck` | vérification | `CHECK (quantite > 0 AND quantite <= 100000)` |

Index : `substitut_denree_ix` (locataire_id, denree_id)

### `recette.ustensile_version`

- Créée par le changeset `vinafood:recette:001-recettes-versions` — ADR 0113, EF-01, EF-03, EF-06, VF-04
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE
- Déclencheur `ustensile_version_immuable` before insert or update or delete

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `recette_id` | UUID | oui |  |
| `numero_version` | INTEGER | oui |  |
| `rang` | INTEGER | oui |  |
| `ustensile_id` | UUID | oui |  |
| `nombre` | INTEGER | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ustensile_version_pk` | clé primaire | `PRIMARY KEY (locataire_id, recette_id, numero_version, rang)` |
| `ustensile_version_version_fk` | clé étrangère | `FOREIGN KEY (locataire_id, recette_id, numero_version) REFERENCES recette.version_recette (locataire_id, recette_id, numero)` |
| `ustensile_version_rang_ck` | vérification | `CHECK (rang BETWEEN 1 AND 10)` |
| `ustensile_version_nombre_ck` | vérification | `CHECK (nombre BETWEEN 1 AND 20)` |

### `recette.version_recette`

- Créée par le changeset `vinafood:recette:001-recettes-versions` — ADR 0113, EF-01, EF-03, EF-06, VF-04
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (etat, portions_base, portion_valeur, portion_unite_id, perte_preparation, perte_cuisson, mode_cuisson_id, temps_preparation, temps_cuisson, temperature_cuisson, consigne_maintien, temperature_maintien, duree_maintien, activee_le, remplacee_le)
- Déclencheur `version_recette_immuable` before update

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `recette_id` | UUID | oui |  |
| `numero` | INTEGER | oui |  |
| `etat` | VARCHAR(10) | oui |  |
| `portions_base` | INTEGER | oui |  |
| `portion_valeur` | NUMERIC(9, 3) | non |  |
| `portion_unite_id` | UUID | non |  |
| `perte_preparation` | NUMERIC(4, 1) | oui | 0 |
| `perte_cuisson` | NUMERIC(4, 1) | oui | 0 |
| `mode_cuisson_id` | UUID | non |  |
| `temps_preparation` | INTEGER | non |  |
| `temps_cuisson` | INTEGER | non |  |
| `temperature_cuisson` | NUMERIC(4, 1) | non |  |
| `consigne_maintien` | VARCHAR(500) | non |  |
| `temperature_maintien` | NUMERIC(4, 1) | non |  |
| `duree_maintien` | INTEGER | non |  |
| `creee_le` | TIMESTAMPTZ | oui |  |
| `activee_le` | TIMESTAMPTZ | non |  |
| `remplacee_le` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `version_recette_pk` | clé primaire | `PRIMARY KEY (locataire_id, recette_id, numero)` |
| `version_recette_recette_fk` | clé étrangère | `FOREIGN KEY (locataire_id, recette_id) REFERENCES recette.recette (locataire_id, id)` |
| `version_recette_numero_ck` | vérification | `CHECK (numero BETWEEN 1 AND 99)` |
| `version_recette_etat_ck` | vérification | `CHECK (etat IN ('BROUILLON', 'ACTIVE', 'REMPLACEE'))` |
| `version_recette_portions_ck` | vérification | `CHECK (portions_base BETWEEN 1 AND 10000)` |
| `version_recette_portion_ck` | vérification | `CHECK ((portion_valeur IS NULL) = (portion_unite_id IS NULL) AND (portion_valeur IS NULL OR portion_valeur > 0 AND portion_valeur <= 10000))` |
| `version_recette_pertes_ck` | vérification | `CHECK (perte_preparation BETWEEN 0 AND 95 AND perte_cuisson BETWEEN 0 AND 95)` |
| `version_recette_durees_ck` | vérification | `CHECK (temps_preparation BETWEEN 0 AND 1440 AND temps_cuisson BETWEEN 0 AND 1440 AND duree_maintien BETWEEN 0 AND 1440)` |
| `version_recette_temperatures_ck` | vérification | `CHECK (temperature_cuisson BETWEEN -50 AND 350 AND temperature_maintien BETWEEN -50 AND 350)` |
| `version_active_ux` | exclusion | `EXCLUDE USING btree (locataire_id WITH =, recette_id WITH =) WHERE (etat = 'ACTIVE') DEFERRABLE INITIALLY DEFERRED` |
| `version_brouillon_ux` | exclusion | `EXCLUDE USING btree (locataire_id WITH =, recette_id WITH =) WHERE (etat = 'BROUILLON') DEFERRABLE INITIALLY DEFERRED` |

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/recette/denrees` | `rechercherDenreesRecette` |
| GET | `/api/v1/recette/nutrition/parametres` | `lireParametresNutrition` |
| PUT | `/api/v1/recette/nutrition/parametres` | `designerUniteMasse` |
| GET | `/api/v1/recette/recettes` | `listerRecettes` |
| POST | `/api/v1/recette/recettes` | `creerRecette` |
| GET | `/api/v1/recette/recettes/{id}` | `lireRecette` |
| PUT | `/api/v1/recette/recettes/{id}` | `modifierFicheRecette` |
| PUT | `/api/v1/recette/recettes/{id}/brouillon` | `modifierBrouillonRecette` |
| POST | `/api/v1/recette/recettes/{id}/brouillon/activation` | `activerBrouillonRecette` |
| GET | `/api/v1/recette/recettes/{id}/photos` | `listerPhotosRecette` |
| POST | `/api/v1/recette/recettes/{id}/photos` | `ajouterPhotoRecette` |
| DELETE | `/api/v1/recette/recettes/{id}/photos/{photoId}` | `retirerPhotoRecette` |
| PUT | `/api/v1/recette/recettes/{id}/photos/{photoId}` | `modifierTextePhotoRecette` |
| GET | `/api/v1/recette/recettes/{id}/photos/{photoId}/contenu` | `lireContenuPhotoRecette` |
| POST | `/api/v1/recette/recettes/{id}/versions` | `ouvrirVersionRecette` |
| GET | `/api/v1/recette/recettes/{id}/versions/{numero}` | `lireVersionRecette` |
| GET | `/api/v1/recette/recettes/{id}/versions/{numero}/nutrition` | `lireNutritionVersion` |
| GET | `/api/v1/recette/references` | `lireReferencesRecette` |
