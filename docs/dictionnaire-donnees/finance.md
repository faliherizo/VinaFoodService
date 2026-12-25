# Module `finance`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

22 table(s), 46 opération(s) d'API.

## Exigences servies

- EF-02 — VF-88
- EF-05 — VF-88
- EF-08 — VF-88
- EF-34 — VF-58
- EF-36 — VF-92
- EF-37 — VF-92
- EF-39 — VF-58, VF-91
- EF-41 — VF-91
- EF-43 — VF-21, VF-41, VF-44, VF-46, VF-60, VF-84
- EF-47 — VF-41, VF-84
- EF-51 — VF-22, VF-41, VF-44, VF-45, VF-48, VF-52, VF-75
- EF-52 — VF-22, VF-44, VF-45, VF-52, VF-75
- EF-53 — VF-22, VF-45, VF-48, VF-52, VF-75
- EF-54 — VF-23, VF-48, VF-58
- EF-56 — VF-27, VF-41
- EF-57 — VF-48
- EF-60 — VF-52
- EF-63 — VF-60

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [18 — Budgets et information financière](../maquettes/ecrans/18-budgets-finances.md) | `/finances/budgets` | oui |
| [22 — Espace fournisseur](../maquettes/ecrans/22-espace-fournisseur.md) | `/fournisseur/commandes`, `/fournisseur/articles`, `/fournisseur/prix`, `/fournisseur/credits` | oui |
| [23 — Administration : référentiels, paramètres, rôles, connecteurs et reprise](../maquettes/ecrans/23-administration.md) | `/administration/catalogues`, `/administration/parametres`, `/administration/acces`, `/administration/connecteurs` | oui |

## Tables

### `finance.budget`

- Créée par le changeset `vinafood:finance:003-budgets-journal` — ADR 0159, ADR 0160, ADR 0173, EF-51, EF-53, VF-22, VF-45
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (revision_courante, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `prestataire_id` | UUID | oui |  |
| `prestataire_nom` | VARCHAR(200) | oui |  |
| `exercice` | SMALLINT | oui |  |
| `devise` | CHAR(3) | oui |  |
| `revision_courante` | INTEGER | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |
| `periode_du` | DATE | oui |  |
| `periode_au` | DATE | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `budget_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `budget_exercice_ck` | vérification | `CHECK (exercice BETWEEN 2000 AND 2100)` |
| `budget_devise_ck` | vérification | `CHECK (devise ~ '^[A-Z]{3}$')` |
| `budget_revision_ck` | vérification | `CHECK (revision_courante >= 1)` |
| `budget_version_ck` | vérification | `CHECK (version >= 0)` |
| `budget_periode_ck` | vérification | `CHECK (periode_du <= periode_au AND EXTRACT(YEAR FROM periode_du) = exercice AND EXTRACT(YEAR FROM periode_au) = exercice)` |
| `budget_site_exercice_prestataire_uk` | unicité | `UNIQUE (locataire_id, site_id, exercice, prestataire_id)` |

Index : `budget_exercice_ix` (locataire_id, exercice, site_id)

Opérations d'API qui la nomment : `GET /api/v1/finance/budgets` ; `POST /api/v1/finance/budgets` ; `GET /api/v1/finance/budgets/comptes-a-payer` ; `POST /api/v1/finance/budgets/comptes-a-payer/{factureId}/debours` ; `GET /api/v1/finance/budgets/consommation` ; `GET /api/v1/finance/budgets/ecritures` ; `GET /api/v1/finance/budgets/imputations` ; `POST /api/v1/finance/budgets/imputations/{id}/relance` ; `PUT /api/v1/finance/budgets/parametres` ; `GET /api/v1/finance/budgets/previsionnel` ; `PUT /api/v1/finance/budgets/previsionnel/{siteId}/{semaine}` ; `GET /api/v1/finance/budgets/references` ; `GET /api/v1/finance/budgets/{id}` ; `PUT /api/v1/finance/budgets/{id}` ; `POST /api/v1/finance/budgets/{id}/approbation`

### `finance.charge_interne`

- Créée par le changeset `vinafood:finance:001-transferts-charges-internes` — ADR 0134, ADR 0135, EF-54, VF-23
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `transfert_id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `site_origine_id` | UUID | oui |  |
| `type_charge_id` | UUID | oui |  |
| `montant` | NUMERIC(14, 2) | oui |  |
| `inscrite_par` | VARCHAR(255) | oui |  |
| `inscrite_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `charge_interne_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `charge_interne_transfert_fk` | clé étrangère | `FOREIGN KEY (locataire_id, transfert_id) REFERENCES finance.transfert (locataire_id, id)` |
| `charge_interne_transfert_uk` | unicité | `UNIQUE (locataire_id, transfert_id)` |
| `charge_interne_montant_ck` | vérification | `CHECK (montant >= 0)` |

Index : `charge_interne_site_ix` (locataire_id, site_id, inscrite_le DESC)

### `finance.compteur_demande`

- Créée par le changeset `vinafood:finance:002-controle-prix-factures` — ADR 0147, ADR 0148, EF-43, VF-21
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `nature` | VARCHAR(10) | oui |  |
| `annee` | INTEGER | oui |  |
| `dernier` | INTEGER | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `compteur_demande_pk` | clé primaire | `PRIMARY KEY (locataire_id, nature, annee)` |
| `compteur_demande_ck` | vérification | `CHECK (dernier BETWEEN 1 AND 9999)` |

### `finance.compteur_transfert`

- Créée par le changeset `vinafood:finance:001-transferts-charges-internes` — ADR 0134, ADR 0135, EF-54, VF-23
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `annee` | INTEGER | oui |  |
| `dernier` | INTEGER | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `compteur_transfert_pk` | clé primaire | `PRIMARY KEY (locataire_id, annee)` |
| `compteur_transfert_ck` | vérification | `CHECK (dernier BETWEEN 1 AND 9999)` |

### `finance.demande_ajustement`

- Créée par le changeset `vinafood:finance:002-controle-prix-factures` — ADR 0147, ADR 0148, ADR 0174, ADR 0209, EF-40, EF-43, EF-51, VF-21, VF-46, VF-97
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (etat, version, modifie_par, modifie_le, emise_par, emise_le, reponse_par, reponse_le, motif_refus, reglee_par, reglee_le), UPDATE (reponse_canal), UPDATE (reponse_montant_accepte)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `numero` | VARCHAR(20) | oui |  |
| `nature` | VARCHAR(10) | oui |  |
| `facture_id` | UUID | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `devise` | CHAR(3) | oui |  |
| `montant` | NUMERIC(14, 2) | oui |  |
| `motif` | VARCHAR(500) | oui |  |
| `etat` | VARCHAR(10) | oui |  |
| `version` | BIGINT | oui |  |
| `preparee_par` | VARCHAR(255) | oui |  |
| `preparee_le` | TIMESTAMPTZ | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |
| `emise_par` | VARCHAR(255) | non |  |
| `emise_le` | TIMESTAMPTZ | non |  |
| `reponse_par` | VARCHAR(255) | non |  |
| `reponse_le` | TIMESTAMPTZ | non |  |
| `motif_refus` | VARCHAR(500) | non |  |
| `reglee_par` | VARCHAR(255) | non |  |
| `reglee_le` | TIMESTAMPTZ | non |  |
| `reponse_canal` | VARCHAR(20) | non |  |
| `reponse_montant_accepte` | NUMERIC(14, 2) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `demande_ajustement_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `demande_ajustement_numero_uk` | unicité | `UNIQUE (locataire_id, numero)` |
| `demande_ajustement_facture_fk` | clé étrangère | `FOREIGN KEY (locataire_id, facture_id) REFERENCES finance.facture (locataire_id, id)` |
| `demande_ajustement_nature_ck` | vérification | `CHECK (nature IN ('CREDIT', 'CHARGE'))` |
| `demande_ajustement_etat_ck` | vérification | `CHECK (etat IN ('BROUILLON', 'EMISE', 'ACCEPTEE', 'REFUSEE', 'REGLEE'))` |
| `demande_ajustement_montant_ck` | vérification | `CHECK (montant > 0)` |
| `demande_ajustement_version_ck` | vérification | `CHECK (version >= 0)` |
| `demande_ajustement_emission_ck` | vérification | `CHECK ((etat <> 'BROUILLON') = (emise_le IS NOT NULL AND emise_par IS NOT NULL))` |
| `demande_ajustement_reponse_ck` | vérification | `CHECK ((etat IN ('ACCEPTEE', 'REFUSEE', 'REGLEE')) = (reponse_le IS NOT NULL AND reponse_par IS NOT NULL))` |
| `demande_ajustement_refus_ck` | vérification | `CHECK ((etat = 'REFUSEE') = (motif_refus IS NOT NULL))` |
| `demande_ajustement_reglement_ck` | vérification | `CHECK ((etat = 'REGLEE') = (reglee_le IS NOT NULL AND reglee_par IS NOT NULL))` |
| `demande_ajustement_canal_ck` | vérification | `CHECK (reponse_canal IN ('CONSIGNEE', 'PORTAIL_FOURNISSEUR') AND reponse_le IS NOT NULL OR reponse_canal IS NULL AND reponse_le IS NULL)` |
| `demande_ajustement_montant_accepte_ck` | vérification | `CHECK (reponse_montant_accepte IS NULL OR reponse_montant_accepte > 0 AND reponse_montant_accepte < montant AND etat IN ('ACCEPTEE', 'REGLEE'))` |

Index : `demande_ajustement_recentes_ix` (locataire_id, preparee_le DESC, numero) ; `demande_ajustement_facture_ix` (locataire_id, facture_id)

### `finance.ecriture`

- Créée par le changeset `vinafood:finance:003-budgets-journal` — ADR 0159, ADR 0160, ADR 0169, ADR 0176, ADR 0209, EF-40, EF-43, EF-51, EF-53, EF-57, VF-22, VF-48, VF-97
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `date_effet` | DATE | oui |  |
| `nature` | VARCHAR(16) | oui |  |
| `montant` | NUMERIC(14, 2) | oui |  |
| `devise` | CHAR(3) | oui |  |
| `source` | VARCHAR(10) | oui |  |
| `fait_id` | UUID | oui |  |
| `reference` | VARCHAR(40) | oui |  |
| `commande_id` | UUID | non |  |
| `facture_id` | UUID | non |  |
| `inscrite_par` | VARCHAR(255) | oui |  |
| `inscrite_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ecriture_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `ecriture_fait_uk` | unicité | `UNIQUE (locataire_id, source, fait_id, nature, site_id)` |
| `ecriture_nature_ck` | vérification | `CHECK (nature IN ('ENGAGEMENT', 'COMPTE_A_PAYER', 'DEBOURS', 'CHARGE_INTERNE', 'AJUSTEMENT'))` |
| `ecriture_montant_ck` | vérification | `CHECK (montant <> 0 AND (nature <> 'DEBOURS' OR montant > 0))` |
| `ecriture_devise_ck` | vérification | `CHECK (devise ~ '^[A-Z]{3}$')` |
| `ecriture_source_ck` | vérification | `CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE', 'TRAITEUR', 'REPONSE'))` |

Index : `ecriture_date_ix` (locataire_id, date_effet, site_id) ; `ecriture_commande_ix` (locataire_id, commande_id) WHERE commande_id IS NOT NULL ; `ecriture_facture_ix` (locataire_id, facture_id) WHERE facture_id IS NOT NULL

Opérations d'API qui la nomment : `GET /api/v1/finance/budgets/ecritures`

### `finance.facture`

- Créée par le changeset `vinafood:finance:002-controle-prix-factures` — ADR 0147, ADR 0148, ADR 0172, EF-43, EF-51, EF-52, VF-21, VF-44
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `numero` | VARCHAR(40) | oui |  |
| `date_facture` | DATE | oui |  |
| `fournisseur_id` | UUID | oui |  |
| `fournisseur_nom` | VARCHAR(200) | oui |  |
| `site_id` | UUID | oui |  |
| `commande_id` | UUID | oui |  |
| `commande_numero` | VARCHAR(20) | oui |  |
| `devise` | CHAR(3) | oui |  |
| `saisie_par` | VARCHAR(255) | oui |  |
| `saisie_le` | TIMESTAMPTZ | oui |  |
| `devise_tenue` | CHAR(3) | oui |  |
| `taux` | NUMERIC(20, 10) | oui |  |
| `taux_date_effet` | DATE | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `facture_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `facture_numero_uk` | unicité | `UNIQUE (locataire_id, fournisseur_id, numero)` |
| `facture_devise_ck` | vérification | `CHECK (devise ~ '^[A-Z]{3}$')` |
| `facture_taux_ck` | vérification | `CHECK (devise_tenue ~ '^[A-Z]{3}$' AND taux > 0 AND (devise <> devise_tenue OR taux = 1) AND taux_date_effet <= date_facture)` |

Index : `facture_semaine_ix` (locataire_id, date_facture, fournisseur_id, numero) ; `facture_commande_ix` (locataire_id, commande_id) ; `facture_fournisseur_saisie_ix` (locataire_id, fournisseur_id, saisie_le DESC, id) INCLUDE (fournisseur_nom)

Opérations d'API qui la nomment : `POST /api/v1/finance/factures`

### `finance.imputation_en_echec`

- Créée par le changeset `vinafood:finance:004-suites-controle-et-budgets` — ADR 0169, ADR 0176, ADR 0209, EF-40, EF-43, EF-51, EF-57, VF-41, VF-48, VF-97
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (etat, essais, prochain_essai, dernier_code, reprise_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `genre` | VARCHAR(10) | oui |  |
| `source` | VARCHAR(10) | oui |  |
| `fait_id` | UUID | oui |  |
| `commande_id` | UUID | non |  |
| `reference` | VARCHAR(40) | non |  |
| `date_effet` | DATE | non |  |
| `devise` | CHAR(3) | non |  |
| `etat` | VARCHAR(10) | oui |  |
| `essais` | INTEGER | oui |  |
| `prochain_essai` | TIMESTAMPTZ | non |  |
| `dernier_code` | VARCHAR(80) | oui |  |
| `consignee_le` | TIMESTAMPTZ | oui |  |
| `reprise_le` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `imputation_en_echec_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `imputation_en_echec_fait_uk` | unicité | `UNIQUE (locataire_id, source, fait_id)` |
| `imputation_en_echec_genre_ck` | vérification | `CHECK ((genre = 'ACHAT' AND commande_id IS NOT NULL) OR (genre = 'ECRITURES' AND reference IS NOT NULL AND date_effet IS NOT NULL AND devise ~ '^[A-Z]{3}$'))` |
| `imputation_en_echec_etat_ck` | vérification | `CHECK (etat IN ('EN_ATTENTE', 'REPRISE', 'ABANDONNEE') AND essais >= 0 AND (etat = 'EN_ATTENTE') = (prochain_essai IS NOT NULL) AND (etat = 'REPRISE') = (reprise_le IS NOT NULL))` |
| `imputation_en_echec_source_ck` | vérification | `CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE', 'TRAITEUR', 'REPONSE'))` |

Index : `imputation_en_echec_dues_ix` (locataire_id, etat, prochain_essai) ; `imputation_en_echec_recentes_ix` (locataire_id, consignee_le DESC, id)

### `finance.ligne_ajustement`

- Créée par le changeset `vinafood:finance:002-controle-prix-factures` — ADR 0147, ADR 0148, ADR 0169, EF-43, EF-51, VF-21, VF-41
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (en_cours)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `demande_id` | UUID | oui |  |
| `rang` | SMALLINT | oui |  |
| `denree_id` | UUID | oui |  |
| `designation` | VARCHAR(200) | oui |  |
| `ecart` | NUMERIC(14, 2) | oui |  |
| `prix_convenu` | NUMERIC(14, 4) | oui |  |
| `source_prix` | VARCHAR(12) | oui |  |
| `prix_facture` | NUMERIC(14, 4) | oui |  |
| `quantite_facturee` | NUMERIC(8, 3) | oui |  |
| `quantite_recue` | NUMERIC(8, 3) | oui |  |
| `ecart_prix` | NUMERIC(14, 2) | oui |  |
| `ecart_quantite` | NUMERIC(14, 2) | oui |  |
| `facture_id` | UUID | oui |  |
| `en_cours` | BOOLEAN | oui | true |

| Contrainte | Nature | Définition |
|---|---|---|
| `ligne_ajustement_pk` | clé primaire | `PRIMARY KEY (locataire_id, demande_id, rang)` |
| `ligne_ajustement_fk` | clé étrangère | `FOREIGN KEY (locataire_id, demande_id) REFERENCES finance.demande_ajustement (locataire_id, id)` |
| `ligne_ajustement_denree_uk` | unicité | `UNIQUE (locataire_id, demande_id, denree_id)` |
| `ligne_ajustement_rang_ck` | vérification | `CHECK (rang BETWEEN 1 AND 100)` |
| `ligne_ajustement_ecart_ck` | vérification | `CHECK (ecart <> 0)` |
| `ligne_ajustement_source_ck` | vérification | `CHECK (source_prix IN ('CONTRAT', 'LISTE_PRIX'))` |
| `ligne_ajustement_facture_fk` | clé étrangère | `FOREIGN KEY (locataire_id, facture_id) REFERENCES finance.facture (locataire_id, id)` |

Index : `ligne_ajustement_en_cours_uk` unique (locataire_id, facture_id, denree_id) WHERE en_cours

### `finance.ligne_facture`

- Créée par le changeset `vinafood:finance:002-controle-prix-factures` — ADR 0147, ADR 0148, ADR 0172, EF-43, EF-51, EF-52, VF-21, VF-44
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `facture_id` | UUID | oui |  |
| `rang` | SMALLINT | oui |  |
| `denree_id` | UUID | oui |  |
| `designation` | VARCHAR(200) | oui |  |
| `quantite` | NUMERIC(8, 3) | oui |  |
| `prix` | NUMERIC(14, 4) | oui |  |
| `montant_tenue` | NUMERIC(14, 2) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ligne_facture_pk` | clé primaire | `PRIMARY KEY (locataire_id, facture_id, rang)` |
| `ligne_facture_fk` | clé étrangère | `FOREIGN KEY (locataire_id, facture_id) REFERENCES finance.facture (locataire_id, id)` |
| `ligne_facture_denree_uk` | unicité | `UNIQUE (locataire_id, facture_id, denree_id)` |
| `ligne_facture_rang_ck` | vérification | `CHECK (rang BETWEEN 1 AND 100)` |
| `ligne_facture_valeurs_ck` | vérification | `CHECK (quantite > 0 AND quantite <= 99999 AND prix > 0 AND prix <= 1000000)` |

### `finance.ligne_imputation_en_echec`

- Créée par le changeset `vinafood:finance:004-suites-controle-et-budgets` — ADR 0169, EF-43, EF-51, VF-41
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `imputation_id` | UUID | oui |  |
| `rang` | SMALLINT | oui |  |
| `site_id` | UUID | oui |  |
| `nature` | VARCHAR(15) | oui |  |
| `montant` | NUMERIC(14, 2) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ligne_imputation_en_echec_pk` | clé primaire | `PRIMARY KEY (locataire_id, imputation_id, rang)` |
| `ligne_imputation_en_echec_fk` | clé étrangère | `FOREIGN KEY (locataire_id, imputation_id) REFERENCES finance.imputation_en_echec (locataire_id, id)` |
| `ligne_imputation_en_echec_rang_ck` | vérification | `CHECK (rang BETWEEN 1 AND 20)` |

### `finance.ligne_transfert`

- Créée par le changeset `vinafood:finance:001-transferts-charges-internes` — ADR 0134, ADR 0135, EF-54, VF-23
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (cout_unitaire, valeur, quantite_recue)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `transfert_id` | UUID | oui |  |
| `rang` | SMALLINT | oui |  |
| `objet_id` | UUID | oui |  |
| `objet_nom` | VARCHAR(200) | oui |  |
| `unite_id` | UUID | non |  |
| `quantite` | NUMERIC(14, 3) | oui |  |
| `cout_unitaire` | NUMERIC(14, 6) | oui |  |
| `valeur` | NUMERIC(14, 2) | oui |  |
| `quantite_recue` | NUMERIC(14, 3) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ligne_transfert_pk` | clé primaire | `PRIMARY KEY (locataire_id, transfert_id, rang)` |
| `ligne_transfert_fk` | clé étrangère | `FOREIGN KEY (locataire_id, transfert_id) REFERENCES finance.transfert (locataire_id, id)` |
| `ligne_transfert_objet_uk` | unicité | `UNIQUE (locataire_id, transfert_id, objet_id)` |
| `ligne_transfert_rang_ck` | vérification | `CHECK (rang BETWEEN 1 AND 100)` |
| `ligne_transfert_quantite_ck` | vérification | `CHECK (quantite > 0 AND quantite <= 1000000)` |
| `ligne_transfert_recue_ck` | vérification | `CHECK (quantite_recue IS NULL OR quantite_recue BETWEEN 0 AND quantite)` |
| `ligne_transfert_valeur_ck` | vérification | `CHECK (cout_unitaire >= 0 AND valeur >= 0)` |

### `finance.lot_transfert`

- Créée par le changeset `vinafood:finance:vf58-transferts-lots-annulation` — ADR 0185, EF-34, EF-54, VF-58
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `transfert_id` | UUID | oui |  |
| `rang` | INTEGER | oui |  |
| `ordre` | INTEGER | oui |  |
| `lot_id` | UUID | oui |  |
| `numero` | VARCHAR(40) | non |  |
| `peremption` | DATE | non |  |
| `congele_le` | DATE | non |  |
| `quantite` | NUMERIC(14, 3) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `lot_transfert_pk` | clé primaire | `PRIMARY KEY (locataire_id, transfert_id, rang, ordre)` |
| `lot_transfert_ligne_fk` | clé étrangère | `FOREIGN KEY (locataire_id, transfert_id, rang) REFERENCES finance.ligne_transfert (locataire_id, transfert_id, rang)` |
| `lot_transfert_lot_uk` | unicité | `UNIQUE (locataire_id, transfert_id, rang, lot_id)` |
| `lot_transfert_ordre_ck` | vérification | `CHECK (ordre BETWEEN 1 AND 100)` |
| `lot_transfert_quantite_ck` | vérification | `CHECK (quantite > 0 AND quantite <= 1000000)` |

### `finance.montant_budget`

- Créée par le changeset `vinafood:finance:003-budgets-journal` — ADR 0159, ADR 0160, EF-51, EF-53, VF-22
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `budget_id` | UUID | oui |  |
| `revision` | INTEGER | oui |  |
| `mois` | SMALLINT | oui |  |
| `montant` | NUMERIC(12, 2) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `montant_budget_pk` | clé primaire | `PRIMARY KEY (locataire_id, budget_id, revision, mois)` |
| `montant_budget_fk` | clé étrangère | `FOREIGN KEY (locataire_id, budget_id, revision) REFERENCES finance.revision_budget (locataire_id, budget_id, numero)` |
| `montant_budget_mois_ck` | vérification | `CHECK (mois BETWEEN 1 AND 12)` |
| `montant_budget_montant_ck` | vérification | `CHECK (montant BETWEEN 0 AND 100000000)` |

### `finance.parametres`

- Créée par le changeset `vinafood:finance:001-transferts-charges-internes` — ADR 0134, ADR 0135, ADR 0172, EF-43, EF-51, EF-52, EF-54, VF-23, VF-44
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `seuil_approbation` | NUMERIC(14, 2) | non |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |
| `devise_tenue` | CHAR(3) | oui | 'CAD' |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_seuil_ck` | vérification | `CHECK (seuil_approbation IS NULL OR seuil_approbation BETWEEN 0 AND 10000000)` |
| `parametres_version_ck` | vérification | `CHECK (version >= 1)` |
| `parametres_devise_tenue_ck` | vérification | `CHECK (devise_tenue ~ '^[A-Z]{3}$')` |

Opérations d'API qui la nomment : `PUT /api/v1/finance/budgets/parametres` ; `GET /api/v1/finance/controle-prix/parametres` ; `PUT /api/v1/finance/controle-prix/parametres` ; `GET /api/v1/finance/parametres` ; `PUT /api/v1/finance/parametres`

### `finance.parametres_budget`

- Créée par le changeset `vinafood:finance:003-budgets-journal` — ADR 0159, ADR 0160, EF-51, EF-53, VF-22
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `seuil_avertissement` | NUMERIC(5, 2) | oui |  |
| `seuil_critique` | NUMERIC(5, 2) | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_budget_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_budget_seuils_ck` | vérification | `CHECK (seuil_avertissement BETWEEN 0 AND 100 AND seuil_critique BETWEEN 0 AND 100 AND seuil_critique >= seuil_avertissement)` |
| `parametres_budget_version_ck` | vérification | `CHECK (version >= 1)` |

### `finance.parametres_controle`

- Créée par le changeset `vinafood:finance:002-controle-prix-factures` — ADR 0147, ADR 0148, ADR 0174, EF-43, VF-21, VF-46
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `tolerance_pourcentage` | NUMERIC(5, 2) | oui |  |
| `tolerance_montant` | NUMERIC(9, 2) | oui |  |
| `seuil_double_controle` | NUMERIC(14, 2) | non |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |
| `reponse_demandes` | VARCHAR(12) | oui | 'LES_DEUX' |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_controle_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_controle_tolerance_ck` | vérification | `CHECK (tolerance_pourcentage BETWEEN 0 AND 100 AND tolerance_montant BETWEEN 0 AND 100000)` |
| `parametres_controle_seuil_ck` | vérification | `CHECK (seuil_double_controle IS NULL OR seuil_double_controle BETWEEN 0 AND 10000000)` |
| `parametres_controle_version_ck` | vérification | `CHECK (version >= 1)` |
| `parametres_controle_reponse_ck` | vérification | `CHECK (reponse_demandes IN ('ACHETEUR', 'FOURNISSEUR', 'LES_DEUX'))` |

### `finance.piece_jointe_demande`

- Créée par le changeset `vinafood:finance:004-suites-controle-et-budgets` — ADR 0169, EF-43, EF-51, VF-41
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `demande_id` | UUID | oui |  |
| `nom` | VARCHAR(120) | oui |  |
| `type_media` | VARCHAR(40) | oui |  |
| `taille` | INTEGER | oui |  |
| `empreinte` | CHAR(64) | oui |  |
| `deposee_par` | VARCHAR(255) | oui |  |
| `deposee_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `piece_jointe_demande_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `piece_jointe_demande_fk` | clé étrangère | `FOREIGN KEY (locataire_id, demande_id) REFERENCES finance.demande_ajustement (locataire_id, id)` |
| `piece_jointe_demande_type_ck` | vérification | `CHECK (type_media IN ('application/pdf', 'image/jpeg', 'image/png'))` |
| `piece_jointe_demande_taille_ck` | vérification | `CHECK (taille BETWEEN 1 AND 5242880)` |
| `piece_jointe_demande_empreinte_ck` | vérification | `CHECK (empreinte ~ '^[0-9a-f]{64}$')` |

Index : `piece_jointe_demande_ix` (locataire_id, demande_id, deposee_le)

### `finance.previsionnel_saisi`

- Créée par le changeset `vinafood:finance:003-budgets-journal` — ADR 0159, ADR 0160, ADR 0195, EF-51, EF-52, EF-53, ENF-24, VF-22, VF-75
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `lundi` | DATE | oui |  |
| `semaine` | CHAR(8) | oui |  |
| `montant` | NUMERIC(12, 2) | oui |  |
| `saisi_par` | VARCHAR(255) | oui |  |
| `saisi_le` | TIMESTAMPTZ | oui |  |
| `prestataire_id` | UUID | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `previsionnel_saisi_pk` | clé primaire | `PRIMARY KEY (locataire_id, site_id, lundi, saisi_le)` |
| `previsionnel_saisi_lundi_ck` | vérification | `CHECK (EXTRACT(ISODOW FROM lundi) = 1)` |
| `previsionnel_saisi_montant_ck` | vérification | `CHECK (montant BETWEEN 0 AND 10000000)` |

### `finance.revision_budget`

- Créée par le changeset `vinafood:finance:003-budgets-journal` — ADR 0159, ADR 0160, EF-51, EF-53, VF-22
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (approuvee_par, approuvee_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `budget_id` | UUID | oui |  |
| `numero` | INTEGER | oui |  |
| `montant_annuel` | NUMERIC(14, 2) | oui |  |
| `saisie_par` | VARCHAR(255) | oui |  |
| `saisie_le` | TIMESTAMPTZ | oui |  |
| `approuvee_par` | VARCHAR(255) | non |  |
| `approuvee_le` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `revision_budget_pk` | clé primaire | `PRIMARY KEY (locataire_id, budget_id, numero)` |
| `revision_budget_fk` | clé étrangère | `FOREIGN KEY (locataire_id, budget_id) REFERENCES finance.budget (locataire_id, id)` |
| `revision_budget_numero_ck` | vérification | `CHECK (numero >= 1)` |
| `revision_budget_montant_ck` | vérification | `CHECK (montant_annuel BETWEEN 0 AND 1200000000)` |
| `revision_budget_approbation_ck` | vérification | `CHECK ((approuvee_par IS NULL) = (approuvee_le IS NULL))` |
| `revision_budget_auteur_ck` | vérification | `CHECK (approuvee_par IS NULL OR approuvee_par <> saisie_par)` |

### `finance.taux_change`

- Créée par le changeset `vinafood:finance:006-devise-de-tenue` — ADR 0172, EF-43, EF-51, EF-52, VF-44
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `devise` | CHAR(3) | oui |  |
| `date_effet` | DATE | oui |  |
| `taux` | NUMERIC(20, 10) | oui |  |
| `source` | VARCHAR(10) | oui |  |
| `saisi_par` | VARCHAR(255) | oui |  |
| `saisi_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `taux_change_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `taux_change_devise_ck` | vérification | `CHECK (devise ~ '^[A-Z]{3}$')` |
| `taux_change_taux_ck` | vérification | `CHECK (taux > 0 AND taux <= 1000000)` |
| `taux_change_source_ck` | vérification | `CHECK (source IN ('SAISIE', 'COMPTABLE'))` |

Index : `taux_change_vigueur_ix` (locataire_id, devise, date_effet DESC, saisi_le DESC)

Opérations d'API qui la nomment : `GET /api/v1/finance/taux-change` ; `POST /api/v1/finance/taux-change`

### `finance.transfert`

- Créée par le changeset `vinafood:finance:001-transferts-charges-internes` — ADR 0134, ADR 0135, ADR 0185, EF-34, EF-54, VF-23, VF-58
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `numero` | VARCHAR(20) | oui |  |
| `nature` | VARCHAR(30) | oui |  |
| `site_emetteur_id` | UUID | oui |  |
| `site_beneficiaire_id` | UUID | oui |  |
| `type_charge_id` | UUID | oui |  |
| `etat` | VARCHAR(20) | oui |  |
| `version` | BIGINT | oui |  |
| `envoye_par` | VARCHAR(255) | oui |  |
| `envoye_le` | TIMESTAMPTZ | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |
| `decide_par` | VARCHAR(255) | non |  |
| `decide_le` | TIMESTAMPTZ | non |  |
| `motif_refus` | VARCHAR(500) | non |  |
| `expedie_le` | TIMESTAMPTZ | non |  |
| `recu_par` | VARCHAR(255) | non |  |
| `recu_le` | TIMESTAMPTZ | non |  |
| `motif_ecart` | VARCHAR(500) | non |  |
| `annule_par` | VARCHAR(255) | non |  |
| `annule_le` | TIMESTAMPTZ | non |  |
| `motif_annulation` | VARCHAR(500) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `transfert_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `transfert_numero_uk` | unicité | `UNIQUE (locataire_id, numero)` |
| `transfert_nature_ck` | vérification | `CHECK (nature IN ('DENREES', 'PRODUCTION_CENTRALISEE'))` |
| `transfert_sites_ck` | vérification | `CHECK (site_emetteur_id <> site_beneficiaire_id)` |
| `transfert_version_ck` | vérification | `CHECK (version >= 0)` |
| `transfert_refus_ck` | vérification | `CHECK ((etat = 'REFUSE') = (motif_refus IS NOT NULL))` |
| `transfert_reception_ck` | vérification | `CHECK ((etat = 'RECU') = (recu_le IS NOT NULL) AND (recu_le IS NULL) = (recu_par IS NULL))` |
| `transfert_decision_ck` | vérification | `CHECK ((decide_le IS NULL) = (decide_par IS NULL))` |
| `transfert_etat_ck` | vérification | `CHECK (etat IN ('A_APPROUVER', 'EN_TRANSIT', 'RECU', 'REFUSE', 'ANNULE'))` |
| `transfert_expedition_ck` | vérification | `CHECK ((etat IN ('EN_TRANSIT', 'RECU', 'ANNULE')) = (expedie_le IS NOT NULL))` |
| `transfert_annulation_ck` | vérification | `CHECK ((etat = 'ANNULE') = (annule_le IS NOT NULL) AND (annule_le IS NULL) = (annule_par IS NULL) AND (annule_le IS NULL) = (motif_annulation IS NULL))` |

Index : `transfert_emetteur_ix` (locataire_id, site_emetteur_id, envoye_le DESC, id) ; `transfert_beneficiaire_ix` (locataire_id, site_beneficiaire_id, envoye_le DESC, id)

Opérations d'API qui la nomment : `GET /api/v1/finance/transferts` ; `POST /api/v1/finance/transferts` ; `GET /api/v1/finance/transferts/{id}` ; `POST /api/v1/finance/transferts/{id}/annulation` ; `POST /api/v1/finance/transferts/{id}/approbation` ; `POST /api/v1/finance/transferts/{id}/reception` ; `POST /api/v1/finance/transferts/{id}/refus`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/finance/budgets` | `listerBudgets` |
| POST | `/api/v1/finance/budgets` | `saisirBudget` |
| GET | `/api/v1/finance/budgets/comptes-a-payer` | `listerComptesAPayer` |
| POST | `/api/v1/finance/budgets/comptes-a-payer/{factureId}/debours` | `saisirDebours` |
| GET | `/api/v1/finance/budgets/consommation` | `consulterConsommationBudgets` |
| GET | `/api/v1/finance/budgets/ecritures` | `listerEcrituresBudget` |
| GET | `/api/v1/finance/budgets/imputations` | `listerImputationsEnReprise` |
| POST | `/api/v1/finance/budgets/imputations/{id}/relance` | `relancerImputation` |
| PUT | `/api/v1/finance/budgets/parametres` | `remplacerParametresBudget` |
| GET | `/api/v1/finance/budgets/previsionnel` | `lirePrevisionnelHebdomadaire` |
| PUT | `/api/v1/finance/budgets/previsionnel/{siteId}/{semaine}` | `saisirPrevisionnelHebdomadaire` |
| GET | `/api/v1/finance/budgets/references` | `lireReferencesBudgets` |
| GET | `/api/v1/finance/budgets/{id}` | `lireBudget` |
| PUT | `/api/v1/finance/budgets/{id}` | `reviserBudget` |
| POST | `/api/v1/finance/budgets/{id}/approbation` | `approuverBudget` |
| GET | `/api/v1/finance/controle-prix` | `controlerPrixSemaine` |
| GET | `/api/v1/finance/controle-prix/commandes/{numero}` | `lireCommandeAFacturer` |
| GET | `/api/v1/finance/controle-prix/export.csv` | `exporterControlePrixCsv` |
| GET | `/api/v1/finance/controle-prix/parametres` | `lireParametresControlePrix` |
| PUT | `/api/v1/finance/controle-prix/parametres` | `remplacerParametresControlePrix` |
| GET | `/api/v1/finance/controle-prix/references` | `referencesControlePrix` |
| GET | `/api/v1/finance/demandes` | `listerDemandesAjustement` |
| POST | `/api/v1/finance/demandes` | `preparerDemandeAjustement` |
| GET | `/api/v1/finance/demandes/{id}` | `lireDemandeAjustement` |
| POST | `/api/v1/finance/demandes/{id}/emission` | `emettreDemandeAjustement` |
| GET | `/api/v1/finance/demandes/{id}/pieces-jointes` | `listerPiecesJointesDemande` |
| POST | `/api/v1/finance/demandes/{id}/pieces-jointes` | `joindrePieceDemande` |
| GET | `/api/v1/finance/demandes/{id}/pieces-jointes/{pieceId}` | `telechargerPieceJointeDemande` |
| POST | `/api/v1/finance/demandes/{id}/reglement` | `reglerDemandeAjustement` |
| POST | `/api/v1/finance/demandes/{id}/reponse` | `consignerReponseDemandeAjustement` |
| GET | `/api/v1/finance/denrees` | `rechercherDenreesFinance` |
| POST | `/api/v1/finance/factures` | `saisirFactureFournisseur` |
| GET | `/api/v1/finance/lots-transferables` | `listerLotsTransferables` |
| GET | `/api/v1/finance/mets` | `listerMetsFinance` |
| GET | `/api/v1/finance/parametres` | `lireParametresFinance` |
| PUT | `/api/v1/finance/parametres` | `remplacerParametresFinance` |
| GET | `/api/v1/finance/references` | `lireReferencesFinance` |
| GET | `/api/v1/finance/taux-change` | `listerTauxChange` |
| POST | `/api/v1/finance/taux-change` | `ajouterTauxChange` |
| GET | `/api/v1/finance/transferts` | `listerTransferts` |
| POST | `/api/v1/finance/transferts` | `envoyerTransfert` |
| GET | `/api/v1/finance/transferts/{id}` | `lireTransfert` |
| POST | `/api/v1/finance/transferts/{id}/annulation` | `annulerTransfert` |
| POST | `/api/v1/finance/transferts/{id}/approbation` | `approuverTransfert` |
| POST | `/api/v1/finance/transferts/{id}/reception` | `recevoirTransfert` |
| POST | `/api/v1/finance/transferts/{id}/refus` | `refuserTransfert` |
