# Module `catalogue`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

5 table(s), 10 opération(s) d'API.

## Exigences servies

- EF-02 — VF-05, VF-05b
- EF-08 — VF-87
- EF-10 — VF-87
- EF-13 — VF-87
- EF-16 — VF-87
- EF-29 — VF-02
- EF-30 — VF-02, VF-05b
- EF-32 — VF-87
- EF-33 — VF-87
- EF-43 — VF-41
- EF-47 — VF-41
- EF-51 — VF-41
- EF-52 — VF-87
- EF-56 — VF-41

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [06 — Bottin de recettes, fiche recette, recette en cuisine](../maquettes/ecrans/06-recettes.md) | `/planification/recettes`, `/planification/recettes/:id`, `/planification/recettes/:id/cuisine` | oui |

## Tables

### `catalogue.allergene_denree`

- Créée par le changeset `vinafood:catalogue:001-denrees-articles` — ADR 0040, ADR 0103, EF-29, EF-30, VF-02, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `allergene_id` | UUID | oui |  |
| `presence` | VARCHAR(10) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `allergene_denree_pk` | clé primaire | `PRIMARY KEY (locataire_id, denree_id, allergene_id)` |
| `allergene_denree_denree_fk` | clé étrangère | `FOREIGN KEY (locataire_id, denree_id) REFERENCES catalogue.denree (locataire_id, id)` |
| `allergene_denree_presence_ck` | vérification | `CHECK (presence IN ('CONTIENT', 'TRACES'))` |

Index : `allergene_denree_allergene_ix` (locataire_id, allergene_id)

### `catalogue.article_fournisseur`

- Créée par le changeset `vinafood:catalogue:001-denrees-articles` — ADR 0040, ADR 0103, EF-29, EF-30, VF-02, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (format, unite_commande_id, facteur, est_actif)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `code_produit` | VARCHAR(40) | oui |  |
| `format` | VARCHAR(100) | oui |  |
| `unite_commande_id` | UUID | oui |  |
| `facteur` | NUMERIC(13, 6) | oui |  |
| `est_actif` | BOOLEAN | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `article_fournisseur_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `article_fournisseur_denree_fk` | clé étrangère | `FOREIGN KEY (locataire_id, denree_id) REFERENCES catalogue.denree (locataire_id, id)` |
| `article_fournisseur_facteur_ck` | vérification | `CHECK (facteur > 0 AND facteur <= 1000000)` |

Index : `article_fournisseur_code_uk` unique (locataire_id, fournisseur_id, code_produit) WHERE est_actif ; `article_fournisseur_denree_ix` (locataire_id, denree_id)

### `catalogue.conversion_unite`

- Créée par le changeset `vinafood:catalogue:001-denrees-articles` — ADR 0040, ADR 0103, EF-29, EF-30, VF-02, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `unite_id` | UUID | oui |  |
| `facteur` | NUMERIC(13, 6) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `conversion_unite_pk` | clé primaire | `PRIMARY KEY (locataire_id, denree_id, unite_id)` |
| `conversion_unite_denree_fk` | clé étrangère | `FOREIGN KEY (locataire_id, denree_id) REFERENCES catalogue.denree (locataire_id, id)` |
| `conversion_unite_facteur_ck` | vérification | `CHECK (facteur > 0 AND facteur <= 1000000)` |

### `catalogue.denree`

- Créée par le changeset `vinafood:catalogue:001-denrees-articles` — ADR 0040, ADR 0103, EF-29, EF-30, VF-02, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (code, nom, categorie_id, est_active, base_nutritive, portion_valeur, portion_unite_id, source_valeurs, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `code` | VARCHAR(40) | oui |  |
| `nom` | VARCHAR(150) | oui |  |
| `categorie_id` | UUID | oui |  |
| `unite_principale_id` | UUID | oui |  |
| `est_active` | BOOLEAN | oui | TRUE |
| `base_nutritive` | VARCHAR(12) | non |  |
| `portion_valeur` | NUMERIC(9, 3) | non |  |
| `portion_unite_id` | UUID | non |  |
| `source_valeurs` | VARCHAR(200) | non |  |
| `version` | BIGINT | oui | 0 |
| `modifie_par` | VARCHAR(255) | non |  |
| `modifie_le` | TIMESTAMPTZ | oui | now() |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `denree_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `denree_code_uk` | unicité | `UNIQUE (locataire_id, code)` |
| `denree_base_ck` | vérification | `CHECK (base_nutritive IN ('CENT_GRAMMES', 'PORTION'))` |
| `denree_portion_ck` | vérification | `CHECK ((base_nutritive = 'PORTION') = (portion_valeur IS NOT NULL AND portion_unite_id IS NOT NULL) OR (base_nutritive IS NULL AND portion_valeur IS NULL AND portion_unite_id IS NULL))` |
| `denree_portion_valeur_ck` | vérification | `CHECK (portion_valeur > 0)` |
| `denree_version_ck` | vérification | `CHECK (version >= 0)` |

Index : `denree_nom_ix` (locataire_id, lower(nom), code) ; `denree_categorie_ix` (locataire_id, categorie_id)

Opérations d'API qui la nomment : `GET /api/v1/catalogue/denrees` ; `POST /api/v1/catalogue/denrees` ; `GET /api/v1/catalogue/denrees/{id}` ; `PUT /api/v1/catalogue/denrees/{id}` ; `POST /api/v1/catalogue/denrees/{id}/articles` ; `POST /api/v1/catalogue/denrees/{id}/articles/{articleId}/retrait` ; `PUT /api/v1/catalogue/denrees/{id}/conversions` ; `POST /api/v1/catalogue/denrees/{id}/retrait` ; `PUT /api/v1/catalogue/denrees/{id}/valeurs-nutritives`

### `catalogue.nutriment_denree`

- Créée par le changeset `vinafood:catalogue:001-denrees-articles` — ADR 0040, ADR 0103, EF-29, EF-30, VF-02, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `nutriment` | VARCHAR(30) | oui |  |
| `quantite` | NUMERIC(9, 3) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `nutriment_denree_pk` | clé primaire | `PRIMARY KEY (locataire_id, denree_id, nutriment)` |
| `nutriment_denree_denree_fk` | clé étrangère | `FOREIGN KEY (locataire_id, denree_id) REFERENCES catalogue.denree (locataire_id, id)` |
| `nutriment_denree_quantite_ck` | vérification | `CHECK (quantite BETWEEN 0 AND 100000)` |

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/catalogue/denrees` | `listerDenrees` |
| POST | `/api/v1/catalogue/denrees` | `creerDenree` |
| GET | `/api/v1/catalogue/denrees/{id}` | `lireDenree` |
| PUT | `/api/v1/catalogue/denrees/{id}` | `modifierDenree` |
| POST | `/api/v1/catalogue/denrees/{id}/articles` | `ajouterArticle` |
| POST | `/api/v1/catalogue/denrees/{id}/articles/{articleId}/retrait` | `retirerArticle` |
| PUT | `/api/v1/catalogue/denrees/{id}/conversions` | `definirConversions` |
| POST | `/api/v1/catalogue/denrees/{id}/retrait` | `retirerDenree` |
| PUT | `/api/v1/catalogue/denrees/{id}/valeurs-nutritives` | `definirValeursNutritives` |
| GET | `/api/v1/catalogue/references` | `lireReferencesCatalogue` |
