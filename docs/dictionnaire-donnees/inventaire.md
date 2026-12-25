# Module `inventaire`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

8 table(s), 21 opération(s) d'API.

## Exigences servies

- EF-08 — VF-87
- EF-10 — VF-87
- EF-13 — VF-51, VF-87
- EF-14 — VF-51
- EF-15 — VF-51
- EF-16 — VF-51, VF-87
- EF-31 — VF-11, VF-64, VF-72
- EF-32 — VF-11, VF-87
- EF-33 — VF-10, VF-11, VF-49, VF-64, VF-87
- EF-34 — VF-12, VF-49, VF-55, VF-58, VF-64
- EF-35 — VF-11, VF-72
- EF-38 — VF-40, VF-55
- EF-39 — VF-10, VF-55, VF-58, VF-91
- EF-40 — VF-10
- EF-41 — VF-10, VF-55, VF-91
- EF-42 — VF-10
- EF-44 — VF-12, VF-72
- EF-51 — VF-48
- EF-52 — VF-87
- EF-53 — VF-48
- EF-54 — VF-23, VF-48, VF-58
- EF-57 — VF-48
- EF-58 — VF-40
- EF-59 — VF-49, VF-64
- EF-62 — VF-39
- EF-63 — VF-39

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [13 — Réception, retours et attestation (tablette)](../maquettes/ecrans/13-receptions.md) | `/approvisionnement/receptions`, `/approvisionnement/receptions/:commande` | oui |
| [14 — Inventaire et prises d'inventaire](../maquettes/ecrans/14-inventaire.md) | `/site/inventaire`, `/site/prises-inventaire`, `/site/prises-inventaire/:priseId` | oui |
| [15 — Registres : congélation, surplus, pertes (tablette)](../maquettes/ecrans/15-registres.md) | `/site/registres` | oui |

## Tables

### `inventaire.congelation`

- Créée par le changeset `vinafood:inventaire:002-lots-congelation` — ADR 0132, ADR 0133, EF-34, EF-44, VF-12
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `type_produit` | VARCHAR(10) | oui |  |
| `nom_produit` | VARCHAR(255) | oui |  |
| `denree_id` | UUID | non |  |
| `lot_id` | UUID | non |  |
| `surplus_id` | UUID | non |  |
| `quantite` | NUMERIC(14, 3) | oui |  |
| `unite_id` | UUID | non |  |
| `congele_le` | DATE | oui |  |
| `duree_id` | UUID | oui |  |
| `duree_code` | VARCHAR(20) | oui |  |
| `lieu_id` | UUID | oui |  |
| `nom_lieu` | VARCHAR(255) | oui |  |
| `precision_emplacement` | VARCHAR(60) | non |  |
| `utiliser_au_plus_tard` | DATE | oui |  |
| `auteur` | VARCHAR(255) | oui |  |
| `enregistre_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `congelation_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `congelation_lot_fk` | clé étrangère | `FOREIGN KEY (locataire_id, lot_id) REFERENCES inventaire.lot (locataire_id, id)` |
| `congelation_type_ck` | vérification | `CHECK ((type_produit = 'DENREE' AND denree_id IS NOT NULL AND lot_id IS NOT NULL AND unite_id IS NOT NULL AND surplus_id IS NULL) OR (type_produit = 'SURPLUS' AND surplus_id IS NOT NULL AND denree_id IS NULL AND lot_id IS NULL AND unite_id IS NULL))` |
| `congelation_quantite_ck` | vérification | `CHECK (quantite > 0)` |
| `congelation_limite_ck` | vérification | `CHECK (utiliser_au_plus_tard > congele_le)` |

Index : `congelation_site_ix` (locataire_id, site_id, utiliser_au_plus_tard) ; `congelation_surplus_ix` (locataire_id, surplus_id) WHERE surplus_id IS NOT NULL

Opérations d'API qui la nomment : `POST /api/v1/inventaire/congelations/{congelationId}/retraits` ; `GET /api/v1/inventaire/sites/{siteId}/congelations` ; `POST /api/v1/inventaire/sites/{siteId}/congelations`

### `inventaire.imputation_lot`

- Créée par le changeset `vinafood:inventaire:002-lots-congelation` — ADR 0132, ADR 0133, EF-34, EF-44, VF-12
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui | gen_random_uuid() |
| `lot_id` | UUID | oui |  |
| `quantite` | NUMERIC(14, 3) | oui |  |
| `raison` | VARCHAR(12) | oui |  |
| `mouvement_id` | UUID | non |  |
| `auteur` | VARCHAR(255) | oui |  |
| `survenu_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `imputation_lot_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `imputation_lot_lot_fk` | clé étrangère | `FOREIGN KEY (locataire_id, lot_id) REFERENCES inventaire.lot (locataire_id, id)` |
| `imputation_lot_quantite_ck` | vérification | `CHECK (quantite <> 0)` |
| `imputation_lot_raison_ck` | vérification | `CHECK (raison IN ('CREATION', 'MOUVEMENT', 'CONGELATION'))` |
| `imputation_lot_mouvement_ck` | vérification | `CHECK (raison <> 'MOUVEMENT' OR mouvement_id IS NOT NULL)` |

Index : `imputation_lot_lot_ix` (locataire_id, lot_id)

### `inventaire.ligne_comptage`

- Créée par le changeset `vinafood:inventaire:001-journal-prises-parametres` — ADR 0123, ADR 0124, EF-31, EF-32, EF-33, EF-35, VF-11
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (quantite, est_confirmee, comptee_par, comptee_le, theorique, ecart)
- Déclencheur `ligne_comptage_terminee_immuable` before update or delete

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `prise_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `quantite` | NUMERIC(14, 3) | non |  |
| `est_confirmee` | BOOLEAN | oui | false |
| `comptee_par` | VARCHAR(255) | non |  |
| `comptee_le` | TIMESTAMPTZ | non |  |
| `theorique` | NUMERIC(14, 3) | non |  |
| `ecart` | NUMERIC(14, 3) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `ligne_comptage_pk` | clé primaire | `PRIMARY KEY (locataire_id, prise_id, denree_id)` |
| `ligne_comptage_prise_fk` | clé étrangère | `FOREIGN KEY (locataire_id, prise_id) REFERENCES inventaire.prise (locataire_id, id)` |
| `ligne_comptage_quantite_ck` | vérification | `CHECK (quantite IS NULL OR quantite >= 0)` |
| `ligne_comptage_compte_ck` | vérification | `CHECK ((quantite IS NULL) = (comptee_le IS NULL) AND (quantite IS NULL) = (comptee_par IS NULL))` |

### `inventaire.lot`

- Créée par le changeset `vinafood:inventaire:002-lots-congelation` — ADR 0132, ADR 0133, EF-34, EF-44, VF-12
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `unite_id` | UUID | oui |  |
| `numero` | VARCHAR(40) | non |  |
| `peremption` | DATE | non |  |
| `lieu_id` | UUID | non |  |
| `congele_le` | DATE | non |  |
| `parent_id` | UUID | non |  |
| `cree_par` | VARCHAR(255) | oui |  |
| `cree_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `lot_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `lot_identifiable_ck` | vérification | `CHECK (peremption IS NOT NULL OR numero IS NOT NULL)` |
| `lot_congele_ck` | vérification | `CHECK (congele_le IS NULL OR peremption IS NOT NULL)` |
| `lot_parent_fk` | clé étrangère | `FOREIGN KEY (locataire_id, parent_id) REFERENCES inventaire.lot (locataire_id, id)` |

Index : `lot_denree_ix` (locataire_id, site_id, denree_id) ; `lot_peremption_ix` (locataire_id, site_id, peremption)

Opérations d'API qui la nomment : `GET /api/v1/inventaire/sites/{siteId}/lots` ; `POST /api/v1/inventaire/sites/{siteId}/lots`

### `inventaire.mouvement`

- Créée par le changeset `vinafood:inventaire:001-journal-prises-parametres` — ADR 0123, ADR 0124, EF-31, EF-32, EF-33, EF-35, VF-11
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `nature` | VARCHAR(20) | oui |  |
| `quantite` | NUMERIC(14, 3) | oui |  |
| `unite_id` | UUID | oui |  |
| `cout_unitaire` | NUMERIC(14, 6) | oui |  |
| `valeur` | NUMERIC(16, 4) | oui |  |
| `motif_id` | UUID | non |  |
| `commentaire` | VARCHAR(500) | non |  |
| `origine_type` | VARCHAR(20) | non |  |
| `origine_id` | UUID | non |  |
| `auteur` | VARCHAR(255) | oui |  |
| `survenu_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `mouvement_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `mouvement_nature_ck` | vérification | `CHECK (nature IN ('ENTREE', 'SORTIE_PRODUCTION', 'SORTIE_TRAITEUR', 'PERTE', 'TRANSFERT', 'AJUSTEMENT'))` |
| `mouvement_sens_ck` | vérification | `CHECK ((nature = 'ENTREE' AND quantite > 0) OR (nature IN ('SORTIE_PRODUCTION', 'SORTIE_TRAITEUR', 'PERTE') AND quantite < 0) OR (nature IN ('TRANSFERT', 'AJUSTEMENT') AND quantite <> 0))` |
| `mouvement_cout_ck` | vérification | `CHECK (cout_unitaire >= 0)` |
| `mouvement_origine_ck` | vérification | `CHECK ((origine_type IS NULL) = (origine_id IS NULL))` |
| `mouvement_justification_ck` | vérification | `CHECK (nature <> 'AJUSTEMENT' OR motif_id IS NOT NULL OR origine_id IS NOT NULL)` |
| `mouvement_origine_uk` | unicité | `UNIQUE (locataire_id, site_id, origine_type, origine_id, denree_id)` |

Index : `mouvement_position_ix` (locataire_id, site_id, denree_id) ; `mouvement_chronologie_ix` (locataire_id, site_id, survenu_le DESC, id)

Opérations d'API qui la nomment : `GET /api/v1/inventaire/sites/{siteId}/mouvements`

### `inventaire.parametres`

- Créée par le changeset `vinafood:inventaire:001-journal-prises-parametres` — ADR 0123, ADR 0124, ADR 0132, ADR 0133, EF-31, EF-32, EF-33, EF-34, EF-35, EF-44, VF-11, VF-12
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (delai_echeance), UPDATE (seuil_ecart, comptage_aveugle, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `seuil_ecart` | INTEGER | oui |  |
| `comptage_aveugle` | BOOLEAN | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |
| `delai_echeance` | INTEGER | oui | 3 |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_seuil_ck` | vérification | `CHECK (seuil_ecart BETWEEN 1 AND 100)` |
| `parametres_version_ck` | vérification | `CHECK (version >= 1)` |
| `parametres_delai_ck` | vérification | `CHECK (delai_echeance BETWEEN 1 AND 90)` |

Opérations d'API qui la nomment : `GET /api/v1/inventaire/parametres` ; `PUT /api/v1/inventaire/parametres`

### `inventaire.prise`

- Créée par le changeset `vinafood:inventaire:001-journal-prises-parametres` — ADR 0123, ADR 0124, EF-31, EF-32, EF-33, EF-35, VF-11
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (etat, terminee_le)
- Déclencheur `prise_terminee_immuable` before update or delete

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `periodicite_id` | UUID | oui |  |
| `etat` | VARCHAR(10) | oui |  |
| `commencee_par` | VARCHAR(255) | oui |  |
| `commencee_le` | TIMESTAMPTZ | oui |  |
| `terminee_le` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `prise_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `prise_etat_ck` | vérification | `CHECK ((etat = 'EN_COURS' AND terminee_le IS NULL) OR (etat = 'TERMINEE' AND terminee_le IS NOT NULL))` |

Index : `prise_en_cours_uk` unique (locataire_id, site_id) WHERE etat = 'EN_COURS' ; `prise_site_ix` (locataire_id, site_id, commencee_le DESC)

Opérations d'API qui la nomment : `GET /api/v1/inventaire/prises/{priseId}` ; `GET /api/v1/inventaire/prises/{priseId}/lignes` ; `PUT /api/v1/inventaire/prises/{priseId}/lignes/{denreeId}` ; `POST /api/v1/inventaire/prises/{priseId}/terminer` ; `GET /api/v1/inventaire/sites/{siteId}/prises` ; `POST /api/v1/inventaire/sites/{siteId}/prises`

### `inventaire.retrait_congelation`

- Créée par le changeset `vinafood:inventaire:002-lots-congelation` — ADR 0132, ADR 0133, EF-34, EF-44, VF-12
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `congelation_id` | UUID | oui |  |
| `quantite` | NUMERIC(14, 3) | oui |  |
| `auteur` | VARCHAR(255) | oui |  |
| `retire_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `retrait_congelation_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `retrait_congelation_fk` | clé étrangère | `FOREIGN KEY (locataire_id, congelation_id) REFERENCES inventaire.congelation (locataire_id, id)` |
| `retrait_congelation_quantite_ck` | vérification | `CHECK (quantite > 0)` |

Index : `retrait_congelation_ix` (locataire_id, congelation_id)

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| POST | `/api/v1/inventaire/congelations/{congelationId}/retraits` | `retirerCongelation` |
| GET | `/api/v1/inventaire/parametres` | `lireParametresInventaire` |
| PUT | `/api/v1/inventaire/parametres` | `remplacerParametresInventaire` |
| GET | `/api/v1/inventaire/prises/{priseId}` | `lirePriseInventaire` |
| GET | `/api/v1/inventaire/prises/{priseId}/lignes` | `listerLignesPrise` |
| PUT | `/api/v1/inventaire/prises/{priseId}/lignes/{denreeId}` | `compterDenree` |
| POST | `/api/v1/inventaire/prises/{priseId}/terminer` | `terminerPriseInventaire` |
| GET | `/api/v1/inventaire/references` | `lireReferencesInventaire` |
| GET | `/api/v1/inventaire/sites/{siteId}` | `lireSyntheseInventaire` |
| POST | `/api/v1/inventaire/sites/{siteId}/ajustements` | `ajusterInventaire` |
| GET | `/api/v1/inventaire/sites/{siteId}/bilan` | `lireBilanInventaire` |
| GET | `/api/v1/inventaire/sites/{siteId}/congelations` | `listerCongelations` |
| POST | `/api/v1/inventaire/sites/{siteId}/congelations` | `congeler` |
| GET | `/api/v1/inventaire/sites/{siteId}/denrees` | `listerPositionsInventaire` |
| GET | `/api/v1/inventaire/sites/{siteId}/lots` | `listerLotsInventaire` |
| POST | `/api/v1/inventaire/sites/{siteId}/lots` | `inscrireLotInventaire` |
| GET | `/api/v1/inventaire/sites/{siteId}/mouvements` | `listerMouvementsInventaire` |
| GET | `/api/v1/inventaire/sites/{siteId}/prises` | `listerPrisesInventaire` |
| POST | `/api/v1/inventaire/sites/{siteId}/prises` | `commencerPriseInventaire` |
| GET | `/api/v1/inventaire/sites/{siteId}/references-congelation` | `lireReferencesCongelation` |
| GET | `/api/v1/inventaire/valeurs` | `listerValeursInventaire` |
