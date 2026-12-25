# Module `approvisionnement`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

12 table(s), 27 opération(s) d'API.

## Exigences servies

- EF-13 — VF-51
- EF-14 — VF-51
- EF-15 — VF-51
- EF-16 — VF-51
- EF-33 — VF-10
- EF-34 — VF-55
- EF-36 — VF-09, VF-71, VF-92
- EF-37 — VF-09, VF-71, VF-92
- EF-38 — VF-55
- EF-39 — VF-10, VF-53, VF-55, VF-71, VF-91
- EF-40 — VF-10
- EF-41 — VF-10, VF-53, VF-55, VF-91
- EF-42 — VF-10, VF-71
- EF-62 — VF-39
- EF-63 — VF-39

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [12 — Commandes](../maquettes/ecrans/12-commandes.md) | `/approvisionnement/commandes`, `/approvisionnement/commandes/:id` | oui |
| [13 — Réception, retours et attestation (tablette)](../maquettes/ecrans/13-receptions.md) | `/approvisionnement/receptions`, `/approvisionnement/receptions/:commande` | oui |
| [22 — Espace fournisseur](../maquettes/ecrans/22-espace-fournisseur.md) | `/fournisseur/commandes`, `/fournisseur/articles`, `/fournisseur/prix`, `/fournisseur/credits` | oui |

## Tables

### `approvisionnement.article_attendu`

- Créée par le changeset `vinafood:approvisionnement:vf91-reception-par-livraison` — ADR 0203, EF-41, VF-91
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `reception_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `quantite` | NUMERIC(8, 3) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `article_attendu_pk` | clé primaire | `PRIMARY KEY (locataire_id, reception_id, denree_id)` |
| `article_attendu_reception_fk` | clé étrangère | `FOREIGN KEY (locataire_id, reception_id) REFERENCES approvisionnement.reception (locataire_id, id)` |
| `article_attendu_quantite_ck` | vérification | `CHECK (quantite > 0 AND quantite <= 99999)` |

### `approvisionnement.avenant_commande`

- Créée par le changeset `vinafood:approvisionnement:vf92-cycle-de-vie-commandes` — ADR 0206, EF-36, EF-37, VF-92
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `commande_id` | UUID | oui |  |
| `numero` | SMALLINT | oui |  |
| `motif` | VARCHAR(500) | oui |  |
| `emis_par` | VARCHAR(255) | oui |  |
| `emis_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `avenant_commande_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `avenant_commande_numero_uk` | unicité | `UNIQUE (locataire_id, commande_id, numero)` |
| `avenant_commande_commande_fk` | clé étrangère | `FOREIGN KEY (locataire_id, commande_id) REFERENCES approvisionnement.commande (locataire_id, id)` |
| `avenant_commande_numero_ck` | vérification | `CHECK (numero BETWEEN 1 AND 99 AND length(btrim(motif)) > 0)` |

### `approvisionnement.canal_fournisseur`

- Créée par le changeset `vinafood:approvisionnement:001-commandes` — ADR 0040, ADR 0122, EF-36, EF-37, VF-09
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (courriel, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `courriel` | VARCHAR(254) | non |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `canal_fournisseur_pk` | clé primaire | `PRIMARY KEY (locataire_id, fournisseur_id)` |
| `canal_fournisseur_version_ck` | vérification | `CHECK (version >= 1)` |

### `approvisionnement.commande`

- Créée par le changeset `vinafood:approvisionnement:001-commandes` — ADR 0040, ADR 0122, ADR 0206, EF-36, EF-37, VF-09, VF-92
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (avenant, confirmee_par, confirmee_le, confirmation_origine, annulee_par, annulee_le, motif_annulation, echec_courriel_le, echec_api_le), UPDATE (etat, version, modifie_par, modifie_le, soumis_par, soumis_le, decide_par, decide_le, commentaire_retour, envoyee_le)
- Déclencheur `commande_transition` before update

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `numero` | VARCHAR(20) | oui |  |
| `site_id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `periode_du` | DATE | oui |  |
| `periode_au` | DATE | oui |  |
| `livraison_le` | DATE | oui |  |
| `etat` | VARCHAR(20) | oui |  |
| `version` | BIGINT | oui |  |
| `prepare_par` | VARCHAR(255) | oui |  |
| `prepare_le` | TIMESTAMPTZ | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |
| `soumis_par` | VARCHAR(255) | non |  |
| `soumis_le` | TIMESTAMPTZ | non |  |
| `decide_par` | VARCHAR(255) | non |  |
| `decide_le` | TIMESTAMPTZ | non |  |
| `commentaire_retour` | VARCHAR(2000) | non |  |
| `envoyee_le` | TIMESTAMPTZ | non |  |
| `avenant` | SMALLINT | oui | 0 |
| `confirmee_par` | VARCHAR(255) | non |  |
| `confirmee_le` | TIMESTAMPTZ | non |  |
| `confirmation_origine` | VARCHAR(12) | non |  |
| `annulee_par` | VARCHAR(255) | non |  |
| `annulee_le` | TIMESTAMPTZ | non |  |
| `motif_annulation` | VARCHAR(500) | non |  |
| `echec_courriel_le` | TIMESTAMPTZ | non |  |
| `echec_api_le` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `commande_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `commande_numero_uk` | unicité | `UNIQUE (locataire_id, numero)` |
| `commande_periode_ck` | vérification | `CHECK (periode_au >= periode_du AND periode_au - periode_du < 31)` |
| `commande_version_ck` | vérification | `CHECK (version >= 0)` |
| `commande_etat_ck` | vérification | `CHECK (etat IN ('BROUILLON', 'A_VALIDER', 'ENVOYEE', 'CONFIRMEE', 'ANNULEE'))` |
| `commande_envoi_ck` | vérification | `CHECK (CASE WHEN etat IN ('ENVOYEE', 'CONFIRMEE') THEN envoyee_le IS NOT NULL WHEN etat IN ('BROUILLON', 'A_VALIDER') THEN envoyee_le IS NULL ELSE TRUE END)` |
| `commande_avenant_ck` | vérification | `CHECK (avenant BETWEEN 0 AND 99)` |
| `commande_confirmation_ck` | vérification | `CHECK ( (confirmee_par IS NULL) = (confirmee_le IS NULL) AND (confirmee_par IS NULL) = (confirmation_origine IS NULL) AND (confirmation_origine IS NULL OR confirmation_origine IN ('INTERNE', 'FOURNISSEUR')) AND (etat <> 'CONFIRMEE' OR confirmee_par IS NOT NULL) AND (confirmee_par IS NULL OR etat IN ('CONFIRMEE', 'ANNULEE')))` |
| `commande_annulation_ck` | vérification | `CHECK ( (etat = 'ANNULEE') = (annulee_par IS NOT NULL) AND (annulee_par IS NULL) = (annulee_le IS NULL) AND (annulee_par IS NULL) = (motif_annulation IS NULL))` |
| `commande_echec_envoi_ck` | vérification | `CHECK ( (echec_courriel_le IS NULL AND echec_api_le IS NULL) OR etat = 'ENVOYEE')` |

Index : `commande_recentes_ix` (locataire_id, prepare_le DESC, id) ; `commande_attente_ix` (locataire_id, site_id, etat, livraison_le) ; `commande_fournisseur_ix` (locataire_id, fournisseur_id, etat)

Opérations d'API qui la nomment : `GET /api/v1/approvisionnement/commandes` ; `POST /api/v1/approvisionnement/commandes` ; `GET /api/v1/approvisionnement/commandes/{id}` ; `POST /api/v1/approvisionnement/commandes/{id}/annulation` ; `POST /api/v1/approvisionnement/commandes/{id}/avenants` ; `GET /api/v1/approvisionnement/commandes/{id}/bon` ; `POST /api/v1/approvisionnement/commandes/{id}/confirmation` ; `PUT /api/v1/approvisionnement/commandes/{id}/lignes/{denreeId}` ; `GET /api/v1/approvisionnement/commandes/{id}/reception` ; `POST /api/v1/approvisionnement/commandes/{id}/reception` ; `POST /api/v1/approvisionnement/commandes/{id}/reception/attestation` ; `GET /api/v1/approvisionnement/commandes/{id}/reception/lieux` ; `PUT /api/v1/approvisionnement/commandes/{id}/reception/lignes/{denreeId}` ; `POST /api/v1/approvisionnement/commandes/{id}/reception/lignes/{denreeId}/photos` ; `GET /api/v1/approvisionnement/commandes/{id}/reception/photos/{photoId}/contenu` ; `POST /api/v1/approvisionnement/commandes/{id}/reception/reliquat/solde` ; `GET /api/v1/approvisionnement/commandes/{id}/reception/substituts` ; `POST /api/v1/approvisionnement/commandes/{id}/renvoi` ; `POST /api/v1/approvisionnement/commandes/{id}/retour` ; `POST /api/v1/approvisionnement/commandes/{id}/soumission` ; `POST /api/v1/approvisionnement/commandes/{id}/validation`

### `approvisionnement.compteur_commande`

- Créée par le changeset `vinafood:approvisionnement:001-commandes` — ADR 0040, ADR 0122, EF-36, EF-37, VF-09
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (dernier)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `annee` | INTEGER | oui |  |
| `dernier` | INTEGER | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `compteur_commande_pk` | clé primaire | `PRIMARY KEY (locataire_id, annee)` |
| `compteur_commande_ck` | vérification | `CHECK (annee BETWEEN 2000 AND 9999 AND dernier BETWEEN 1 AND 999999)` |

### `approvisionnement.constat_reception`

- Créée par le changeset `vinafood:approvisionnement:003-receptions` — ADR 0130, EF-39, EF-41, EF-42, VF-10, VF-55, VF-91
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT
- Déclencheur `constat_reception_ouverte` before insert

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `reception_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `rang` | INTEGER | oui |  |
| `quantite_livree` | NUMERIC(8, 3) | oui |  |
| `quantite_retournee` | NUMERIC(8, 3) | oui |  |
| `motif_retour_id` | UUID | non |  |
| `substitution` | VARCHAR(200) | non |  |
| `prix_substitution` | NUMERIC(14, 4) | non |  |
| `substitution_acceptee` | BOOLEAN | non |  |
| `peremption_le` | DATE | non |  |
| `saisi_par` | VARCHAR(255) | oui |  |
| `saisi_le` | TIMESTAMPTZ | oui |  |
| `numero_lot` | VARCHAR(40) | non |  |
| `lieu_id` | UUID | non |  |
| `substitut_denree_id` | UUID | non |  |
| `substitut_nom` | VARCHAR(150) | non |  |
| `substitut_unite_id` | UUID | non |  |
| `substitut_article_id` | UUID | non |  |
| `substitut_code_produit` | VARCHAR(60) | non |  |
| `substitut_format` | VARCHAR(120) | non |  |
| `substitut_facteur` | NUMERIC(14, 6) | non |  |
| `substitut_prix` | NUMERIC(14, 4) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `constat_reception_pk` | clé primaire | `PRIMARY KEY (locataire_id, reception_id, denree_id, rang)` |
| `constat_reception_reception_fk` | clé étrangère | `FOREIGN KEY (locataire_id, reception_id) REFERENCES approvisionnement.reception (locataire_id, id)` |
| `constat_reception_quantites_ck` | vérification | `CHECK (rang >= 1 AND quantite_livree BETWEEN 0 AND 99999 AND quantite_retournee >= 0 AND quantite_retournee <= quantite_livree)` |
| `constat_reception_retour_ck` | vérification | `CHECK ((quantite_retournee > 0) = (motif_retour_id IS NOT NULL))` |
| `constat_reception_substitution_ck` | vérification | `CHECK ((substitution IS NULL) = (substitution_acceptee IS NULL) AND (substitution IS NOT NULL OR prix_substitution IS NULL) AND (prix_substitution IS NULL OR prix_substitution > 0) AND (substitution_acceptee IS NOT FALSE OR quantite_retournee = quantite_livree))` |
| `constat_reception_numero_lot_ck` | vérification | `CHECK (numero_lot IS NULL OR numero_lot ~ '^[A-Za-z0-9][A-Za-z0-9 ._/-]{0,39}$')` |
| `constat_reception_lieu_ck` | vérification | `CHECK (lieu_id IS NULL OR peremption_le IS NOT NULL OR numero_lot IS NOT NULL)` |
| `constat_reception_substitut_ck` | vérification | `CHECK ((substitut_denree_id IS NULL) = (substitut_nom IS NULL) AND (substitut_denree_id IS NULL) = (substitut_unite_id IS NULL) AND (substitut_denree_id IS NULL) = (substitut_article_id IS NULL) AND (substitut_denree_id IS NULL) = (substitut_code_produit IS NULL) AND (substitut_denree_id IS NULL) = (substitut_format IS NULL) AND (substitut_denree_id IS NULL) = (substitut_facteur IS NULL) AND (substitut_denree_id IS NULL) = (substitut_prix IS NULL) AND (substitut_denree_id IS NULL OR substitution IS NOT NULL) AND (substitut_facteur IS NULL OR substitut_facteur > 0) AND (substitut_prix IS NULL OR substitut_prix > 0))` |

### `approvisionnement.demande_remboursement`

- Créée par le changeset `vinafood:approvisionnement:003-receptions` — ADR 0130, EF-39, EF-42, VF-10
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `reception_id` | UUID | oui |  |
| `numero` | VARCHAR(20) | oui |  |
| `montant` | NUMERIC(14, 2) | oui |  |
| `emise_par` | VARCHAR(255) | oui |  |
| `emise_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `demande_remboursement_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `demande_remboursement_reception_uk` | unicité | `UNIQUE (locataire_id, reception_id)` |
| `demande_remboursement_numero_uk` | unicité | `UNIQUE (locataire_id, numero)` |
| `demande_remboursement_reception_fk` | clé étrangère | `FOREIGN KEY (locataire_id, reception_id) REFERENCES approvisionnement.reception (locataire_id, id)` |
| `demande_remboursement_montant_ck` | vérification | `CHECK (montant > 0)` |

### `approvisionnement.ligne_avenant`

- Créée par le changeset `vinafood:approvisionnement:vf92-cycle-de-vie-commandes` — ADR 0206, EF-36, EF-37, VF-92
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `avenant_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `avant` | NUMERIC(8, 3) | oui |  |
| `apres` | NUMERIC(8, 3) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ligne_avenant_pk` | clé primaire | `PRIMARY KEY (locataire_id, avenant_id, denree_id)` |
| `ligne_avenant_avenant_fk` | clé étrangère | `FOREIGN KEY (locataire_id, avenant_id) REFERENCES approvisionnement.avenant_commande (locataire_id, id)` |
| `ligne_avenant_quantites_ck` | vérification | `CHECK (avant BETWEEN 0 AND 99999 AND apres BETWEEN 0 AND 99999 AND avant <> apres)` |

### `approvisionnement.ligne_commande`

- Créée par le changeset `vinafood:approvisionnement:001-commandes` — ADR 0040, ADR 0122, EF-36, EF-37, VF-09
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (commandee)
- Déclencheur `ligne_commande_figee` before update

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `commande_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `denree_nom` | VARCHAR(150) | oui |  |
| `unite_id` | UUID | oui |  |
| `article_id` | UUID | oui |  |
| `code_produit` | VARCHAR(40) | oui |  |
| `format` | VARCHAR(100) | oui |  |
| `facteur` | NUMERIC(13, 6) | oui |  |
| `besoin_menus` | NUMERIC(15, 3) | oui |  |
| `stock` | NUMERIC(15, 3) | oui |  |
| `en_attente` | NUMERIC(15, 3) | oui |  |
| `proposee` | NUMERIC(8, 3) | oui |  |
| `commandee` | NUMERIC(8, 3) | oui |  |
| `prix` | NUMERIC(14, 4) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ligne_commande_pk` | clé primaire | `PRIMARY KEY (locataire_id, commande_id, denree_id)` |
| `ligne_commande_commande_fk` | clé étrangère | `FOREIGN KEY (locataire_id, commande_id) REFERENCES approvisionnement.commande (locataire_id, id)` |
| `ligne_commande_quantites_ck` | vérification | `CHECK (facteur > 0 AND prix > 0 AND proposee >= 0 AND commandee >= 0 AND commandee <= 99999 AND besoin_menus >= 0 AND stock >= 0 AND en_attente >= 0)` |

### `approvisionnement.photo_constat`

- Créée par le changeset `vinafood:approvisionnement:vf91-photo-constat` — ADR 0203, EF-39, VF-91
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT
- Déclencheur `photo_constat_ouverte` before insert

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `reception_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `type_media` | VARCHAR(20) | oui |  |
| `taille` | INTEGER | oui |  |
| `empreinte` | CHAR(64) | oui |  |
| `deposee_par` | VARCHAR(255) | oui |  |
| `deposee_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `photo_constat_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `photo_constat_reception_fk` | clé étrangère | `FOREIGN KEY (locataire_id, reception_id) REFERENCES approvisionnement.reception (locataire_id, id)` |
| `photo_constat_type_ck` | vérification | `CHECK (type_media IN ('image/jpeg', 'image/png'))` |
| `photo_constat_taille_ck` | vérification | `CHECK (taille BETWEEN 1 AND 5242880)` |

Index : `photo_constat_article_ix` (locataire_id, reception_id, denree_id)

### `approvisionnement.reception`

- Créée par le changeset `vinafood:approvisionnement:003-receptions` — ADR 0130, ADR 0203, EF-39, EF-41, EF-42, VF-10, VF-91
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (etat, version, modifie_par, modifie_le, attestee_par, attestee_le), UPDATE (reliquat, reliquat_solde_par, reliquat_solde_le, motif_solde)
- Déclencheur `reception_transition` before update

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `commande_id` | UUID | oui |  |
| `bon_livraison` | VARCHAR(40) | oui |  |
| `livree_le` | DATE | oui |  |
| `etat` | VARCHAR(20) | oui |  |
| `version` | BIGINT | oui |  |
| `commencee_par` | VARCHAR(255) | oui |  |
| `commencee_le` | TIMESTAMPTZ | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |
| `attestee_par` | VARCHAR(255) | non |  |
| `attestee_le` | TIMESTAMPTZ | non |  |
| `rang` | SMALLINT | oui | 1 |
| `reliquat` | VARCHAR(10) | oui | 'AUCUN' |
| `reliquat_solde_par` | VARCHAR(255) | non |  |
| `reliquat_solde_le` | TIMESTAMPTZ | non |  |
| `motif_solde` | VARCHAR(500) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `reception_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `reception_commande_fk` | clé étrangère | `FOREIGN KEY (locataire_id, commande_id) REFERENCES approvisionnement.commande (locataire_id, id)` |
| `reception_etat_ck` | vérification | `CHECK (etat IN ('EN_COURS', 'ATTESTEE'))` |
| `reception_version_ck` | vérification | `CHECK (version >= 0)` |
| `reception_attestation_ck` | vérification | `CHECK ((etat = 'ATTESTEE') = (attestee_le IS NOT NULL AND attestee_par IS NOT NULL))` |
| `reception_commande_rang_uk` | unicité | `UNIQUE (locataire_id, commande_id, rang)` |
| `reception_rang_ck` | vérification | `CHECK (rang >= 1)` |
| `reception_reliquat_ck` | vérification | `CHECK (reliquat IN ('AUCUN', 'ATTENDU', 'SOLDE') AND (reliquat = 'AUCUN' OR etat = 'ATTESTEE') AND ((reliquat = 'SOLDE') = (reliquat_solde_par IS NOT NULL AND reliquat_solde_le IS NOT NULL AND motif_solde IS NOT NULL)) AND (reliquat_solde_par IS NOT NULL OR (reliquat_solde_le IS NULL AND motif_solde IS NULL)))` |

Opérations d'API qui la nomment : `GET /api/v1/approvisionnement/commandes/{id}/reception` ; `POST /api/v1/approvisionnement/commandes/{id}/reception` ; `POST /api/v1/approvisionnement/commandes/{id}/reception/attestation` ; `GET /api/v1/approvisionnement/commandes/{id}/reception/lieux` ; `PUT /api/v1/approvisionnement/commandes/{id}/reception/lignes/{denreeId}` ; `POST /api/v1/approvisionnement/commandes/{id}/reception/lignes/{denreeId}/photos` ; `GET /api/v1/approvisionnement/commandes/{id}/reception/photos/{photoId}/contenu` ; `POST /api/v1/approvisionnement/commandes/{id}/reception/reliquat/solde` ; `GET /api/v1/approvisionnement/commandes/{id}/reception/substituts` ; `GET /api/v1/approvisionnement/receptions` ; `GET /api/v1/approvisionnement/receptions/references`

### `approvisionnement.retour`

- Créée par le changeset `vinafood:approvisionnement:003-receptions` — ADR 0130, EF-39, EF-42, VF-10
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `demande_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `denree_nom` | VARCHAR(150) | oui |  |
| `motif_retour_id` | UUID | oui |  |
| `quantite` | NUMERIC(8, 3) | oui |  |
| `prix` | NUMERIC(14, 4) | oui |  |
| `montant` | NUMERIC(14, 2) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `retour_pk` | clé primaire | `PRIMARY KEY (locataire_id, demande_id, denree_id)` |
| `retour_demande_fk` | clé étrangère | `FOREIGN KEY (locataire_id, demande_id) REFERENCES approvisionnement.demande_remboursement (locataire_id, id)` |
| `retour_quantites_ck` | vérification | `CHECK (quantite > 0 AND prix > 0 AND montant >= 0)` |

Opérations d'API qui la nomment : `POST /api/v1/approvisionnement/commandes/{id}/retour`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/approvisionnement/commandes` | `listerCommandes` |
| POST | `/api/v1/approvisionnement/commandes` | `preparerCommande` |
| GET | `/api/v1/approvisionnement/commandes/{id}` | `lireCommande` |
| POST | `/api/v1/approvisionnement/commandes/{id}/annulation` | `annulerCommande` |
| POST | `/api/v1/approvisionnement/commandes/{id}/avenants` | `etablirAvenant` |
| GET | `/api/v1/approvisionnement/commandes/{id}/bon` | `telechargerBonCommande` |
| POST | `/api/v1/approvisionnement/commandes/{id}/confirmation` | `confirmerCommande` |
| PUT | `/api/v1/approvisionnement/commandes/{id}/lignes/{denreeId}` | `modifierQuantiteCommandee` |
| GET | `/api/v1/approvisionnement/commandes/{id}/reception` | `lireReception` |
| POST | `/api/v1/approvisionnement/commandes/{id}/reception` | `commencerReception` |
| POST | `/api/v1/approvisionnement/commandes/{id}/reception/attestation` | `attesterReception` |
| GET | `/api/v1/approvisionnement/commandes/{id}/reception/lieux` | `lieuxReception` |
| PUT | `/api/v1/approvisionnement/commandes/{id}/reception/lignes/{denreeId}` | `constaterArticle` |
| POST | `/api/v1/approvisionnement/commandes/{id}/reception/lignes/{denreeId}/photos` | `joindrePhotoConstat` |
| GET | `/api/v1/approvisionnement/commandes/{id}/reception/photos/{photoId}/contenu` | `lireContenuPhotoConstat` |
| POST | `/api/v1/approvisionnement/commandes/{id}/reception/reliquat/solde` | `solderReliquat` |
| GET | `/api/v1/approvisionnement/commandes/{id}/reception/substituts` | `substitutsReception` |
| POST | `/api/v1/approvisionnement/commandes/{id}/renvoi` | `renvoyerBon` |
| POST | `/api/v1/approvisionnement/commandes/{id}/retour` | `retournerCommande` |
| POST | `/api/v1/approvisionnement/commandes/{id}/soumission` | `soumettreCommande` |
| POST | `/api/v1/approvisionnement/commandes/{id}/validation` | `validerCommande` |
| GET | `/api/v1/approvisionnement/fournisseurs/{fournisseurId}/canal` | `lireCanalFournisseur` |
| PUT | `/api/v1/approvisionnement/fournisseurs/{fournisseurId}/canal` | `reglerCanalFournisseur` |
| GET | `/api/v1/approvisionnement/receptions` | `listerReceptions` |
| GET | `/api/v1/approvisionnement/receptions/references` | `referencesReception` |
| GET | `/api/v1/approvisionnement/sites/{siteId}/besoins` | `calculerBesoins` |
| GET | `/api/v1/approvisionnement/sites/{siteId}/fournisseurs` | `listerFournisseursDuSite` |
