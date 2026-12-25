# Module `integration`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

16 table(s), 38 opération(s) d'API.

## Exigences servies

- EF-09 — VF-03, VF-28, VF-61
- EF-31 — VF-64
- EF-33 — VF-64
- EF-34 — VF-64
- EF-36 — VF-92
- EF-37 — VF-28, VF-61, VF-92
- EF-39 — VF-53
- EF-41 — VF-28, VF-53, VF-61
- EF-43 — VF-03, VF-41
- EF-47 — VF-41
- EF-51 — VF-41
- EF-56 — VF-27, VF-41, VF-47
- EF-59 — VF-29, VF-64

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [05 — Prix fournisseurs et contrats d'approvisionnement](../maquettes/ecrans/05-prix-et-contrats.md) | `/approvisionnement/prix` | oui |
| [18 — Budgets et information financière](../maquettes/ecrans/18-budgets-finances.md) | `/finances/budgets` | oui |
| [22 — Espace fournisseur](../maquettes/ecrans/22-espace-fournisseur.md) | `/fournisseur/commandes`, `/fournisseur/articles`, `/fournisseur/prix`, `/fournisseur/credits` | oui |
| [23 — Administration : référentiels, paramètres, rôles, connecteurs et reprise](../maquettes/ecrans/23-administration.md) | `/administration/catalogues`, `/administration/parametres`, `/administration/acces`, `/administration/connecteurs` | oui |

## Tables

### `integration.avis_livraison`

- Créée par le changeset `vinafood:integration:002-echanges-fournisseurs` — ADR 0157, EF-09, EF-37, EF-41, VF-28
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `numero` | VARCHAR(40) | oui |  |
| `commande_id` | UUID | oui |  |
| `numero_commande` | VARCHAR(20) | oui |  |
| `site_id` | UUID | oui |  |
| `livraison_prevue` | DATE | non |  |
| `nombre_lignes` | INTEGER | oui |  |
| `lignes` | TEXT | oui |  |
| `recu_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `avis_livraison_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `avis_livraison_numero_uk` | unicité | `UNIQUE (locataire_id, fournisseur_id, numero)` |
| `avis_livraison_lignes_ck` | vérification | `CHECK (nombre_lignes BETWEEN 1 AND 500 AND octet_length(lignes) <= 262144)` |

Index : `avis_livraison_recents_ix` (locataire_id, recu_le DESC, id) ; `avis_livraison_commande_ix` (locataire_id, numero_commande) ; `avis_livraison_par_commande_ix` (locataire_id, commande_id, recu_le DESC, id DESC)

Opérations d'API qui la nomment : `GET /api/v1/integration/avis-livraison` ; `POST /api/v1/integration/avis-livraison` ; `GET /api/v1/integration/avis-livraison/{id}`

### `integration.chargement_comptable`

- Créée par le changeset `vinafood:integration:003-connecteur-financier` — ADR 0161, ADR 0169, EF-56, ENF-04, VF-27, VF-41
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `type` | VARCHAR(10) | oui |  |
| `declenchement` | VARCHAR(10) | oui |  |
| `debut` | TIMESTAMPTZ | oui |  |
| `fin` | TIMESTAMPTZ | oui |  |
| `echec` | VARCHAR(80) | non |  |
| `lues` | INTEGER | oui |  |
| `importees` | INTEGER | oui |  |
| `deja_presentes` | INTEGER | oui |  |
| `rejetees` | INTEGER | oui |  |
| `complet` | BOOLEAN | oui | false |

| Contrainte | Nature | Définition |
|---|---|---|
| `chargement_comptable_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `chargement_comptable_type_ck` | vérification | `CHECK (type IN ('BUDGETS', 'FACTURES', 'PAIEMENTS'))` |
| `chargement_comptable_declenchement_ck` | vérification | `CHECK (declenchement IN ('PLANIFIE', 'MANUEL'))` |
| `chargement_comptable_bilan_ck` | vérification | `CHECK (fin >= debut AND importees >= 0 AND deja_presentes >= 0 AND rejetees >= 0 AND lues = importees + deja_presentes + rejetees AND (echec IS NULL OR lues = 0))` |

Index : `chargement_comptable_recents_ix` (locataire_id, fin DESC, id) ; `chargement_comptable_succes_ix` (locataire_id, type, debut DESC) WHERE echec IS NULL

### `integration.connecteur_comptable`

- Créée par le changeset `vinafood:integration:003-connecteur-financier` — ADR 0161, EF-56, ENF-04, VF-27
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (protocole, adresse, jeton, secret_reference, capacites, frequence_budgets_heures, frequence_factures_heures, actif, version, modifie_par, modifie_le, dernier_succes, dernier_echec, dernier_code, echecs_consecutifs, ouvert_jusqua, prochain_budgets, prochain_factures, prochain_paiements)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `protocole` | VARCHAR(30) | oui |  |
| `adresse` | VARCHAR(255) | non |  |
| `jeton` | VARCHAR(255) | non |  |
| `secret_reference` | VARCHAR(63) | non |  |
| `capacites` | VARCHAR(60) | oui |  |
| `frequence_budgets_heures` | INTEGER | oui |  |
| `frequence_factures_heures` | INTEGER | oui |  |
| `actif` | BOOLEAN | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |
| `dernier_succes` | TIMESTAMPTZ | non |  |
| `dernier_echec` | TIMESTAMPTZ | non |  |
| `dernier_code` | VARCHAR(80) | non |  |
| `echecs_consecutifs` | INTEGER | oui | 0 |
| `ouvert_jusqua` | TIMESTAMPTZ | non |  |
| `prochain_budgets` | TIMESTAMPTZ | non |  |
| `prochain_factures` | TIMESTAMPTZ | non |  |
| `prochain_paiements` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `connecteur_comptable_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `connecteur_comptable_protocole_ck` | vérification | `CHECK (protocole ~ '^[a-z][a-z0-9-]{1,29}$')` |
| `connecteur_comptable_adresses_ck` | vérification | `CHECK ((adresse IS NULL OR adresse LIKE 'https://%') AND (jeton IS NULL OR jeton LIKE 'https://%'))` |
| `connecteur_comptable_secret_ck` | vérification | `CHECK (secret_reference IS NULL OR secret_reference ~ '^[a-z0-9][a-z0-9._-]{0,62}$')` |
| `connecteur_comptable_capacites_ck` | vérification | `CHECK (capacites ~ '^(BUDGETS\|FACTURES\|PAIEMENTS\|ENGAGEMENTS\|DEMANDES)(,(BUDGETS\|FACTURES\|PAIEMENTS\|ENGAGEMENTS\|DEMANDES)){0,4}$')` |
| `connecteur_comptable_frequences_ck` | vérification | `CHECK (frequence_budgets_heures BETWEEN 0 AND 168 AND frequence_factures_heures BETWEEN 0 AND 168)` |
| `connecteur_comptable_version_ck` | vérification | `CHECK (version >= 1)` |
| `connecteur_comptable_echec_ck` | vérification | `CHECK ((dernier_echec IS NULL) = (dernier_code IS NULL) AND echecs_consecutifs >= 0)` |

### `integration.connecteur_fournisseur`

- Créée par le changeset `vinafood:integration:002-echanges-fournisseurs` — ADR 0157, EF-09, EF-37, EF-41, VF-28
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (protocole, adresse, secret_reference, capacites, frequence_heures, actif, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `protocole` | VARCHAR(30) | oui |  |
| `adresse` | VARCHAR(255) | non |  |
| `secret_reference` | VARCHAR(63) | non |  |
| `capacites` | VARCHAR(20) | oui |  |
| `frequence_heures` | INTEGER | oui |  |
| `actif` | BOOLEAN | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `connecteur_fournisseur_pk` | clé primaire | `PRIMARY KEY (locataire_id, fournisseur_id)` |
| `connecteur_fournisseur_protocole_ck` | vérification | `CHECK (protocole ~ '^[a-z][a-z0-9-]{1,29}$')` |
| `connecteur_fournisseur_adresse_ck` | vérification | `CHECK (adresse IS NULL OR adresse LIKE 'https://%')` |
| `connecteur_fournisseur_secret_ck` | vérification | `CHECK (secret_reference IS NULL OR secret_reference ~ '^[a-z0-9][a-z0-9._-]{0,62}$')` |
| `connecteur_fournisseur_capacites_ck` | vérification | `CHECK (capacites ~ '^(AVIS\|BONS\|PRIX)(,(AVIS\|BONS\|PRIX)){0,2}$')` |
| `connecteur_fournisseur_frequence_ck` | vérification | `CHECK (frequence_heures BETWEEN 0 AND 168)` |
| `connecteur_fournisseur_version_ck` | vérification | `CHECK (version >= 1)` |

Index : `connecteur_fournisseur_recents_ix` (locataire_id, modifie_le DESC, fournisseur_id)

### `integration.correspondance_comptable`

- Créée par le changeset `vinafood:integration:003-connecteur-financier` — ADR 0161, EF-56, ENF-04, VF-27
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE (interne_id)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `type` | VARCHAR(15) | oui |  |
| `code` | VARCHAR(40) | oui |  |
| `interne_id` | UUID | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `correspondance_comptable_pk` | clé primaire | `PRIMARY KEY (locataire_id, type, code)` |
| `correspondance_comptable_interne_uk` | unicité | `UNIQUE (locataire_id, type, interne_id)` |
| `correspondance_comptable_type_ck` | vérification | `CHECK (type IN ('CENTRE_COUTS', 'FOURNISSEUR', 'ARTICLE'))` |
| `correspondance_comptable_code_ck` | vérification | `CHECK (code ~ '^[A-Za-z0-9][A-Za-z0-9._/-]{0,39}$')` |

### `integration.echange`

- Créée par le changeset `vinafood:integration:002-echanges-fournisseurs` — ADR 0157, EF-09, EF-37, EF-41, VF-28
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui | gen_random_uuid() |
| `fournisseur_id` | UUID | oui |  |
| `type` | VARCHAR(10) | oui |  |
| `resultat` | VARCHAR(10) | oui |  |
| `le` | TIMESTAMPTZ | oui |  |
| `duree_ms` | BIGINT | oui |  |
| `volume` | INTEGER | oui |  |
| `quarantaine` | INTEGER | oui |  |
| `code` | VARCHAR(80) | non |  |
| `reference` | VARCHAR(40) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `echange_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `echange_type_ck` | vérification | `CHECK (type IN ('PRIX', 'BON', 'AVIS', 'TEST'))` |
| `echange_resultat_ck` | vérification | `CHECK (resultat IN ('SUCCES', 'ECHEC', 'REFUSE'))` |
| `echange_bornes_ck` | vérification | `CHECK (duree_ms >= 0 AND volume >= 0 AND quarantaine >= 0)` |

Index : `echange_recents_ix` (locataire_id, le DESC, id) ; `echange_fournisseur_ix` (locataire_id, fournisseur_id, type, le DESC)

Opérations d'API qui la nomment : `GET /api/v1/integration/echanges`

### `integration.envoi_bon`

- Créée par le changeset `vinafood:integration:002-echanges-fournisseurs` — ADR 0157, ADR 0206, EF-09, EF-37, EF-41, VF-28, VF-92
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (etat, essais, prochain_essai, dernier_code, envoye_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `commande_id` | UUID | oui |  |
| `numero_commande` | VARCHAR(20) | oui |  |
| `contenu` | TEXT | oui |  |
| `etat` | VARCHAR(15) | oui |  |
| `essais` | INTEGER | oui |  |
| `prochain_essai` | TIMESTAMPTZ | non |  |
| `dernier_code` | VARCHAR(80) | non |  |
| `programme_le` | TIMESTAMPTZ | oui |  |
| `envoye_le` | TIMESTAMPTZ | non |  |
| `avenant` | SMALLINT | oui | 0 |

| Contrainte | Nature | Définition |
|---|---|---|
| `envoi_bon_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `envoi_bon_contenu_ck` | vérification | `CHECK (octet_length(contenu) BETWEEN 2 AND 1048576)` |
| `envoi_bon_avenant_ck` | vérification | `CHECK (avenant BETWEEN 0 AND 99)` |
| `envoi_bon_commande_uk` | unicité | `UNIQUE (locataire_id, commande_id, avenant)` |
| `envoi_bon_etat_ck` | vérification | `CHECK (etat IN ('EN_ATTENTE', 'ENVOYE', 'ABANDONNE', 'RETIRE') AND essais >= 0 AND (etat = 'EN_ATTENTE') = (prochain_essai IS NOT NULL) AND (etat = 'ENVOYE') = (envoye_le IS NOT NULL))` |

Index : `envoi_bon_dus_ix` (locataire_id, etat, prochain_essai) ; `envoi_bon_recents_ix` (locataire_id, programme_le DESC, id)

Opérations d'API qui la nomment : `GET /api/v1/integration/envois-bons` ; `POST /api/v1/integration/envois-bons/{id}/relance`

### `integration.envoi_comptable`

- Créée par le changeset `vinafood:integration:003-connecteur-financier` — ADR 0161, EF-56, ENF-04, VF-27
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (etat, essais, prochain_essai, dernier_code, envoye_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `type` | VARCHAR(15) | oui |  |
| `fait_id` | UUID | oui |  |
| `reference` | VARCHAR(40) | oui |  |
| `site_id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `date_effet` | DATE | oui |  |
| `montant` | NUMERIC(14,2) | oui |  |
| `devise` | CHAR(3) | oui |  |
| `etat` | VARCHAR(15) | oui |  |
| `essais` | INTEGER | oui |  |
| `prochain_essai` | TIMESTAMPTZ | non |  |
| `dernier_code` | VARCHAR(80) | non |  |
| `programme_le` | TIMESTAMPTZ | oui |  |
| `envoye_le` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `envoi_comptable_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `envoi_comptable_fait_uk` | unicité | `UNIQUE (locataire_id, type, fait_id)` |
| `envoi_comptable_type_ck` | vérification | `CHECK (type IN ('ENGAGEMENT', 'DEMANDE_CREDIT', 'DEMANDE_CHARGE'))` |
| `envoi_comptable_montant_ck` | vérification | `CHECK (montant > 0 AND devise ~ '^[A-Z]{3}$')` |
| `envoi_comptable_etat_ck` | vérification | `CHECK (etat IN ('EN_ATTENTE', 'ENVOYE', 'ABANDONNE') AND essais >= 0 AND (etat = 'EN_ATTENTE') = (prochain_essai IS NOT NULL) AND (etat = 'ENVOYE') = (envoye_le IS NOT NULL))` |

Index : `envoi_comptable_dus_ix` (locataire_id, etat, prochain_essai) ; `envoi_comptable_recents_ix` (locataire_id, programme_le DESC, id)

### `integration.erreur_ligne_lot`

- Créée par le changeset `vinafood:integration:001-lots-de-reprise` — ADR 0136, EF-59, VF-29
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `lot_id` | UUID | oui |  |
| `numero` | INTEGER | oui |  |
| `rang` | INTEGER | oui |  |
| `colonne` | VARCHAR(40) | non |  |
| `code` | VARCHAR(80) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `erreur_ligne_lot_pk` | clé primaire | `PRIMARY KEY (locataire_id, lot_id, numero, rang)` |
| `erreur_ligne_lot_ligne_fk` | clé étrangère | `FOREIGN KEY (locataire_id, lot_id, numero) REFERENCES integration.ligne_lot (locataire_id, lot_id, numero)` |

### `integration.fichier_lot`

Le fichier à part : la liste des lots ne lit jamais les octets déposés.

- Créée par le changeset `vinafood:integration:001-lots-de-reprise` — ADR 0136, EF-59, VF-29
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `lot_id` | UUID | oui |  |
| `contenu` | BYTEA | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `fichier_lot_pk` | clé primaire | `PRIMARY KEY (locataire_id, lot_id)` |
| `fichier_lot_lot_fk` | clé étrangère | `FOREIGN KEY (locataire_id, lot_id) REFERENCES integration.lot_reprise (locataire_id, id)` |
| `fichier_lot_taille_ck` | vérification | `CHECK (octet_length(contenu) BETWEEN 1 AND 1048576)` |

### `integration.hotes_autorises`

- Créée par le changeset `vinafood:integration:002-echanges-fournisseurs` — ADR 0157, EF-09, EF-37, EF-41, VF-28
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (hotes, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `hotes` | VARCHAR(5300) | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `hotes_autorises_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `hotes_autorises_version_ck` | vérification | `CHECK (version >= 1)` |

Opérations d'API qui la nomment : `GET /api/v1/integration/hotes-autorises` ; `PUT /api/v1/integration/hotes-autorises`

### `integration.ligne_lot`

- Créée par le changeset `vinafood:integration:001-lots-de-reprise` — ADR 0136, EF-59, VF-29
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (statut, cle)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `lot_id` | UUID | oui |  |
| `numero` | INTEGER | oui |  |
| `statut` | VARCHAR(15) | oui |  |
| `cle` | VARCHAR(80) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ligne_lot_pk` | clé primaire | `PRIMARY KEY (locataire_id, lot_id, numero)` |
| `ligne_lot_lot_fk` | clé étrangère | `FOREIGN KEY (locataire_id, lot_id) REFERENCES integration.lot_reprise (locataire_id, id)` |
| `ligne_lot_numero_ck` | vérification | `CHECK (numero >= 2)` |
| `ligne_lot_statut_ck` | vérification | `CHECK (statut IN ('A_APPLIQUER', 'INCHANGEE', 'APPLIQUEE', 'REJETEE'))` |

Index : `ligne_lot_statut_ix` (locataire_id, lot_id, statut, numero)

### `integration.ligne_rejetee_comptable`

- Créée par le changeset `vinafood:integration:003-connecteur-financier` — ADR 0161, EF-56, ENF-04, VF-27
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `chargement_id` | UUID | oui |  |
| `rang` | INTEGER | oui |  |
| `reference` | VARCHAR(40) | non |  |
| `motif` | VARCHAR(80) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ligne_rejetee_comptable_pk` | clé primaire | `PRIMARY KEY (locataire_id, chargement_id, rang)` |
| `ligne_rejetee_comptable_chargement_fk` | clé étrangère | `FOREIGN KEY (locataire_id, chargement_id) REFERENCES integration.chargement_comptable (locataire_id, id)` |
| `ligne_rejetee_comptable_rang_ck` | vérification | `CHECK (rang BETWEEN 1 AND 5000)` |

### `integration.lot_reprise`

- Créée par le changeset `vinafood:integration:001-lots-de-reprise` — ADR 0136, EF-59, VF-29, VF-64
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (etat, a_appliquer, inchangees, appliquees, rejetees, applique_par, applique_le, applications, version)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `numero` | INTEGER | oui |  |
| `type` | VARCHAR(30) | oui |  |
| `activer` | BOOLEAN | oui |  |
| `etat` | VARCHAR(20) | oui |  |
| `lignes` | INTEGER | oui |  |
| `a_appliquer` | INTEGER | oui |  |
| `inchangees` | INTEGER | oui |  |
| `appliquees` | INTEGER | oui |  |
| `rejetees` | INTEGER | oui |  |
| `depose_par` | VARCHAR(255) | oui |  |
| `depose_le` | TIMESTAMPTZ | oui |  |
| `applique_par` | VARCHAR(255) | non |  |
| `applique_le` | TIMESTAMPTZ | non |  |
| `applications` | INTEGER | oui |  |
| `version` | BIGINT | oui |  |
| `date_ouverture` | DATE | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `lot_reprise_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `lot_reprise_numero_uk` | unicité | `UNIQUE (locataire_id, numero)` |
| `lot_reprise_numero_ck` | vérification | `CHECK (numero >= 1)` |
| `lot_reprise_type_ck` | vérification | `CHECK (type ~ '^[a-z][a-z-]{1,29}$')` |
| `lot_reprise_etat_ck` | vérification | `CHECK (etat IN ('VALIDE', 'VALIDE_AVEC_ERREURS', 'REJETE', 'APPLIQUE'))` |
| `lot_reprise_compteurs_ck` | vérification | `CHECK (lignes BETWEEN 1 AND 5000 AND a_appliquer + inchangees + appliquees + rejetees = lignes AND least(a_appliquer, inchangees, appliquees, rejetees) >= 0)` |
| `lot_reprise_application_ck` | vérification | `CHECK ((applications = 0) = (applique_le IS NULL) AND (applique_le IS NULL) = (applique_par IS NULL))` |
| `lot_reprise_version_ck` | vérification | `CHECK (version >= 0 AND applications >= 0)` |

Index : `lot_reprise_recents_ix` (locataire_id, numero DESC)

### `integration.profil_odata`

- Créée par le changeset `vinafood:integration:vf47-profil-odata` — ADR 0175, VF-27, VF-47
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (collections, champs, filtre_incremental, envoi_secret, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `collections` | TEXT | oui |  |
| `champs` | TEXT | oui |  |
| `filtre_incremental` | VARCHAR(128) | oui |  |
| `envoi_secret` | VARCHAR(5) | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `profil_odata_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `profil_odata_noms_ck` | vérification | `CHECK (collections ~ '^[A-Z_]+=[A-Za-z_][A-Za-z0-9_]{0,127}(,[A-Z_]+=[A-Za-z_][A-Za-z0-9_]{0,127})*$' AND champs ~ '^[A-Z_]+=[A-Za-z_][A-Za-z0-9_]{0,127}(,[A-Z_]+=[A-Za-z_][A-Za-z0-9_]{0,127})*$')` |
| `profil_odata_filtre_ck` | vérification | `CHECK (filtre_incremental ~ '^[A-Za-z_][A-Za-z0-9_]{0,127}$')` |
| `profil_odata_envoi_ck` | vérification | `CHECK (envoi_secret IN ('BASIC', 'CORPS'))` |
| `profil_odata_version_ck` | vérification | `CHECK (version > 0)` |

### `integration.sante_connecteur`

La santé à part : tenue par les échanges, hors de la version du réglage.

- Créée par le changeset `vinafood:integration:002-echanges-fournisseurs` — ADR 0157, EF-09, EF-37, EF-41, VF-28
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (dernier_succes, dernier_echec, dernier_code, echecs_consecutifs, ouvert_jusqua, prochain_tirage)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `dernier_succes` | TIMESTAMPTZ | non |  |
| `dernier_echec` | TIMESTAMPTZ | non |  |
| `dernier_code` | VARCHAR(80) | non |  |
| `echecs_consecutifs` | INTEGER | oui |  |
| `ouvert_jusqua` | TIMESTAMPTZ | non |  |
| `prochain_tirage` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `sante_connecteur_pk` | clé primaire | `PRIMARY KEY (locataire_id, fournisseur_id)` |
| `sante_connecteur_connecteur_fk` | clé étrangère | `FOREIGN KEY (locataire_id, fournisseur_id) REFERENCES integration.connecteur_fournisseur (locataire_id, fournisseur_id)` |
| `sante_connecteur_echec_ck` | vérification | `CHECK ((dernier_echec IS NULL) = (dernier_code IS NULL) AND echecs_consecutifs >= 0)` |

Index : `sante_connecteur_tirage_ix` (locataire_id, prochain_tirage)

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/integration/avis-livraison` | `listerAvisLivraison` |
| POST | `/api/v1/integration/avis-livraison` | `recevoirAvisLivraison` |
| GET | `/api/v1/integration/avis-livraison/{id}` | `lireAvisLivraison` |
| GET | `/api/v1/integration/connecteurs` | `listerConnecteursFournisseurs` |
| GET | `/api/v1/integration/echanges` | `listerEchangesFournisseurs` |
| GET | `/api/v1/integration/envois-bons` | `listerEnvoisBons` |
| POST | `/api/v1/integration/envois-bons/{id}/relance` | `relancerEnvoiBon` |
| GET | `/api/v1/integration/financier/chargements` | `listerChargementsComptables` |
| POST | `/api/v1/integration/financier/chargements` | `chargerDonneesComptables` |
| GET | `/api/v1/integration/financier/chargements/{id}/rejets` | `listerRejetsChargementComptable` |
| GET | `/api/v1/integration/financier/connecteur` | `lireConnecteurFinancier` |
| PUT | `/api/v1/integration/financier/connecteur` | `reglerConnecteurFinancier` |
| GET | `/api/v1/integration/financier/connecteur/profil` | `lireProfilOData` |
| PUT | `/api/v1/integration/financier/connecteur/profil` | `remplacerProfilOData` |
| POST | `/api/v1/integration/financier/connecteur/test` | `testerConnecteurFinancier` |
| DELETE | `/api/v1/integration/financier/correspondances` | `retirerCorrespondanceComptable` |
| GET | `/api/v1/integration/financier/correspondances` | `listerCorrespondancesComptables` |
| PUT | `/api/v1/integration/financier/correspondances` | `definirCorrespondanceComptable` |
| GET | `/api/v1/integration/financier/envois` | `listerEnvoisComptables` |
| POST | `/api/v1/integration/financier/envois/{id}/relance` | `relancerEnvoiComptable` |
| GET | `/api/v1/integration/financier/objets-internes` | `listerObjetsInternesComptables` |
| GET | `/api/v1/integration/financier/protocoles` | `listerProtocolesComptables` |
| GET | `/api/v1/integration/fournisseurs-connectables` | `listerFournisseursConnectables` |
| GET | `/api/v1/integration/fournisseurs/{fournisseurId}/connecteur` | `lireConnecteurFournisseur` |
| PUT | `/api/v1/integration/fournisseurs/{fournisseurId}/connecteur` | `reglerConnecteurFournisseur` |
| POST | `/api/v1/integration/fournisseurs/{fournisseurId}/connecteur/test` | `testerConnecteurFournisseur` |
| POST | `/api/v1/integration/fournisseurs/{fournisseurId}/connecteur/tirage` | `tirerListePrixFournisseur` |
| GET | `/api/v1/integration/hotes-autorises` | `lireHotesAutorises` |
| PUT | `/api/v1/integration/hotes-autorises` | `definirHotesAutorises` |
| GET | `/api/v1/integration/protocoles` | `listerProtocolesEchanges` |
| GET | `/api/v1/integration/reprises/lots` | `listerLotsReprise` |
| POST | `/api/v1/integration/reprises/lots` | `validerLotReprise` |
| GET | `/api/v1/integration/reprises/lots/{id}` | `lireLotReprise` |
| POST | `/api/v1/integration/reprises/lots/{id}/application` | `appliquerLotReprise` |
| GET | `/api/v1/integration/reprises/lots/{id}/lignes` | `listerLignesLotReprise` |
| GET | `/api/v1/integration/reprises/lots/{id}/rapport.csv` | `telechargerRapportLotReprise` |
| GET | `/api/v1/integration/reprises/types` | `listerTypesReprise` |
| GET | `/api/v1/integration/reprises/types/{type}/gabarit` | `telechargerGabaritReprise` |
