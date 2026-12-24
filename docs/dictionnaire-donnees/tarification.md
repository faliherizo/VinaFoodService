# Module `tarification`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

8 table(s), 14 opération(s) d'API.

## Exigences servies

- EF-08 — VF-87
- EF-09 — VF-03, VF-03b, VF-03c
- EF-10 — VF-87
- EF-13 — VF-81, VF-87
- EF-14 — VF-81
- EF-15 — VF-81
- EF-16 — VF-81, VF-87
- EF-32 — VF-87
- EF-33 — VF-87
- EF-43 — VF-03, VF-21
- EF-52 — VF-03b, VF-87
- EF-55 — VF-81
- EF-60 — VF-81

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [05 — Prix fournisseurs et contrats d'approvisionnement](../maquettes/ecrans/05-prix-et-contrats.md) | `/approvisionnement/prix` | oui |
| [22 — Espace fournisseur](../maquettes/ecrans/22-espace-fournisseur.md) | `/fournisseur/commandes`, `/fournisseur/articles`, `/fournisseur/prix`, `/fournisseur/credits` | oui |

## Tables

### `tarification.contrat`

- Créée par le changeset `vinafood:tarification:001-prix-listes-contrats` — ADR 0112, EF-09, EF-43, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `numero` | VARCHAR(40) | oui |  |
| `debut` | DATE | oui |  |
| `fin` | DATE | oui |  |
| `version` | BIGINT | oui | 0 |
| `cree_par` | VARCHAR(255) | oui |  |
| `cree_le` | TIMESTAMPTZ | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `contrat_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `contrat_numero_uk` | unicité | `UNIQUE (locataire_id, numero)` |
| `contrat_periode_ck` | vérification | `CHECK (fin >= debut)` |
| `contrat_version_ck` | vérification | `CHECK (version >= 0)` |

Index : `contrat_recents_ix` (locataire_id, debut DESC, numero) ; `contrat_fournisseur_ix` (locataire_id, fournisseur_id)

Opérations d'API qui la nomment : `GET /api/v1/tarification/contrats` ; `POST /api/v1/tarification/contrats` ; `GET /api/v1/tarification/contrats/{id}` ; `POST /api/v1/tarification/contrats/{id}/prix-convenus`

### `tarification.erreur_ligne_prix`

- Créée par le changeset `vinafood:tarification:001-prix-listes-contrats` — ADR 0112, EF-09, EF-43, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `liste_id` | UUID | oui |  |
| `numero` | INTEGER | oui |  |
| `rang` | INTEGER | oui |  |
| `colonne` | VARCHAR(20) | non |  |
| `code` | VARCHAR(80) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `erreur_ligne_prix_pk` | clé primaire | `PRIMARY KEY (locataire_id, liste_id, numero, rang)` |
| `erreur_ligne_prix_ligne_fk` | clé étrangère | `FOREIGN KEY (locataire_id, liste_id, numero) REFERENCES tarification.ligne_liste_prix (locataire_id, liste_id, numero)` |

### `tarification.ligne_liste_prix`

- Créée par le changeset `vinafood:tarification:001-prix-listes-contrats` — ADR 0112, EF-09, EF-43, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (statut, motif, examine_par, examine_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `liste_id` | UUID | oui |  |
| `numero` | INTEGER | oui |  |
| `code_produit` | VARCHAR(40) | oui |  |
| `prix_saisi` | VARCHAR(40) | oui |  |
| `article_id` | UUID | non |  |
| `denree_id` | UUID | non |  |
| `designation` | VARCHAR(150) | non |  |
| `format` | VARCHAR(100) | non |  |
| `prix` | NUMERIC(14, 4) | non |  |
| `ancien_prix` | NUMERIC(14, 4) | non |  |
| `variation` | NUMERIC(16, 1) | non |  |
| `statut` | VARCHAR(15) | oui |  |
| `motif` | VARCHAR(200) | non |  |
| `examine_par` | VARCHAR(255) | non |  |
| `examine_le` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ligne_liste_prix_pk` | clé primaire | `PRIMARY KEY (locataire_id, liste_id, numero)` |
| `ligne_liste_prix_liste_fk` | clé étrangère | `FOREIGN KEY (locataire_id, liste_id) REFERENCES tarification.liste_prix (locataire_id, id)` |
| `ligne_liste_prix_statut_ck` | vérification | `CHECK (statut IN ('APPLIQUEE', 'EN_QUARANTAINE', 'ACCEPTEE', 'REJETEE', 'EN_ERREUR'))` |
| `ligne_liste_prix_reconnue_ck` | vérification | `CHECK ((statut = 'EN_ERREUR') = (article_id IS NULL))` |
| `ligne_liste_prix_prix_ck` | vérification | `CHECK (prix > 0 AND prix <= 1000000 AND ancien_prix > 0)` |

Index : `ligne_liste_prix_statut_ix` (locataire_id, statut)

### `tarification.liste_prix`

- Créée par le changeset `vinafood:tarification:001-prix-listes-contrats` — ADR 0112, EF-09, EF-43, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (etat, en_quarantaine, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `en_vigueur_le` | DATE | oui |  |
| `source` | VARCHAR(10) | oui |  |
| `etat` | VARCHAR(10) | oui |  |
| `nombre_lignes` | INTEGER | oui |  |
| `en_quarantaine` | INTEGER | oui |  |
| `en_erreur` | INTEGER | oui |  |
| `charge_par` | VARCHAR(255) | oui |  |
| `charge_le` | TIMESTAMPTZ | oui |  |
| `version` | BIGINT | oui | 0 |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `liste_prix_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `liste_prix_source_ck` | vérification | `CHECK (source IN ('FICHIER', 'API'))` |
| `liste_prix_etat_ck` | vérification | `CHECK (etat IN ('APPLIQUEE', 'EN_EXAMEN', 'REJETEE'))` |
| `liste_prix_compteurs_ck` | vérification | `CHECK (nombre_lignes BETWEEN 0 AND 5000 AND en_quarantaine >= 0 AND en_erreur >= 0)` |
| `liste_prix_version_ck` | vérification | `CHECK (version >= 0)` |

Index : `liste_prix_recentes_ix` (locataire_id, en_vigueur_le DESC, charge_le DESC) ; `liste_prix_fournisseur_ix` (locataire_id, fournisseur_id, en_vigueur_le) ; `liste_prix_etat_ix` (locataire_id, etat)

Opérations d'API qui la nomment : `GET /api/v1/tarification/listes-prix` ; `POST /api/v1/tarification/listes-prix` ; `GET /api/v1/tarification/listes-prix/{id}` ; `GET /api/v1/tarification/listes-prix/{id}/lignes` ; `POST /api/v1/tarification/listes-prix/{id}/lignes/{numero}/acceptation` ; `POST /api/v1/tarification/listes-prix/{id}/lignes/{numero}/rejet`

### `tarification.parametres_tarification`

- Créée par le changeset `vinafood:tarification:001-prix-listes-contrats` — ADR 0112, EF-09, EF-43, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (seuil_variation, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `seuil_variation` | INTEGER | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_tarification_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_tarification_seuil_ck` | vérification | `CHECK (seuil_variation BETWEEN 1 AND 1000)` |
| `parametres_tarification_version_ck` | vérification | `CHECK (version >= 0)` |

### `tarification.prix`

Prix en ajout seul : le prix en vigueur d'un article à un jour est le dernier entré en vigueur au plus tard ce jour, et à date égale le dernier ajouté (rang croissant).

- Créée par le changeset `vinafood:tarification:001-prix-listes-contrats` — ADR 0112, EF-09, EF-43, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `rang` | BIGINT | non | identité générée |
| `article_id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `montant` | NUMERIC(14, 4) | oui |  |
| `en_vigueur_le` | DATE | oui |  |
| `source` | VARCHAR(10) | oui |  |
| `liste_id` | UUID | oui |  |
| `numero_ligne` | INTEGER | oui |  |
| `cree_par` | VARCHAR(255) | oui |  |
| `cree_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `prix_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `prix_ligne_uk` | unicité | `UNIQUE (locataire_id, liste_id, numero_ligne)` |
| `prix_ligne_fk` | clé étrangère | `FOREIGN KEY (locataire_id, liste_id, numero_ligne) REFERENCES tarification.ligne_liste_prix (locataire_id, liste_id, numero)` |
| `prix_montant_ck` | vérification | `CHECK (montant > 0 AND montant <= 1000000)` |
| `prix_source_ck` | vérification | `CHECK (source IN ('FICHIER', 'API'))` |

Index : `prix_en_vigueur_ix` (locataire_id, article_id, en_vigueur_le DESC, rang DESC)

### `tarification.prix_convenu`

- Créée par le changeset `vinafood:tarification:001-prix-listes-contrats` — ADR 0112, EF-09, EF-43, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `contrat_id` | UUID | oui |  |
| `article_id` | UUID | oui |  |
| `rang` | INTEGER | oui |  |
| `denree_id` | UUID | oui |  |
| `code_produit` | VARCHAR(40) | oui |  |
| `designation` | VARCHAR(150) | oui |  |
| `format` | VARCHAR(100) | oui |  |
| `prix` | NUMERIC(14, 4) | oui |  |
| `tolerance` | NUMERIC(5, 2) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `prix_convenu_pk` | clé primaire | `PRIMARY KEY (locataire_id, contrat_id, article_id)` |
| `prix_convenu_contrat_fk` | clé étrangère | `FOREIGN KEY (locataire_id, contrat_id) REFERENCES tarification.contrat (locataire_id, id)` |
| `prix_convenu_prix_ck` | vérification | `CHECK (prix > 0 AND prix <= 1000000)` |
| `prix_convenu_tolerance_ck` | vérification | `CHECK (tolerance BETWEEN 0 AND 100)` |

Opérations d'API qui la nomment : `POST /api/v1/tarification/contrats/{id}/prix-convenus`

### `tarification.site_contrat`

- Créée par le changeset `vinafood:tarification:001-prix-listes-contrats` — ADR 0112, EF-09, EF-43, VF-03
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `contrat_id` | UUID | oui |  |
| `site_id` | UUID | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `site_contrat_pk` | clé primaire | `PRIMARY KEY (locataire_id, contrat_id, site_id)` |
| `site_contrat_contrat_fk` | clé étrangère | `FOREIGN KEY (locataire_id, contrat_id) REFERENCES tarification.contrat (locataire_id, id)` |

Index : `site_contrat_site_ix` (locataire_id, site_id)

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/tarification/contrats` | `listerContrats` |
| POST | `/api/v1/tarification/contrats` | `creerContrat` |
| GET | `/api/v1/tarification/contrats/{id}` | `lireContrat` |
| POST | `/api/v1/tarification/contrats/{id}/prix-convenus` | `convenirPrix` |
| GET | `/api/v1/tarification/listes-prix` | `listerListesPrix` |
| POST | `/api/v1/tarification/listes-prix` | `chargerListePrix` |
| GET | `/api/v1/tarification/listes-prix/{id}` | `lireListePrix` |
| GET | `/api/v1/tarification/listes-prix/{id}/lignes` | `listerLignesPrix` |
| POST | `/api/v1/tarification/listes-prix/{id}/lignes/{numero}/acceptation` | `accepterLignePrix` |
| POST | `/api/v1/tarification/listes-prix/{id}/lignes/{numero}/rejet` | `rejeterLignePrix` |
| GET | `/api/v1/tarification/parametres` | `lireParametresTarification` |
| PUT | `/api/v1/tarification/parametres` | `remplacerParametresTarification` |
| GET | `/api/v1/tarification/quarantaine` | `lireResumeQuarantaine` |
| GET | `/api/v1/tarification/references` | `lireReferencesTarification` |
