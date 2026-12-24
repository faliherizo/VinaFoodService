# Module `traiteur`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

7 table(s), 17 opération(s) d'API.

## Exigences servies

- EF-03 — VF-42
- EF-23 — VF-42
- EF-25 — VF-42
- EF-28 — VF-42
- EF-51 — VF-48
- EF-52 — VF-85
- EF-53 — VF-48
- EF-54 — VF-48
- EF-57 — VF-30, VF-43, VF-48
- EF-58 — VF-42
- EF-64 — VF-42

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [20 — Espace résident (menu du jour, traiteur) et examen des demandes](../maquettes/ecrans/20-espace-resident-traiteur.md) | `/resident/menu-du-jour`, `/resident/traiteur`, `/resident/traiteur/nouvelle`, `/site/traiteur` | oui |

## Tables

### `traiteur.article_propose`

- Créée par le changeset `vinafood:traiteur:001-demandes-etapes-proposition` — ADR 0040, ADR 0145, EF-57, VF-30
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `demande_id` | UUID | oui |  |
| `rang` | INTEGER | oui |  |
| `nature` | VARCHAR(10) | oui |  |
| `objet_id` | UUID | oui |  |
| `nom` | VARCHAR(200) | oui |  |
| `quantite` | NUMERIC(9, 3) | oui |  |
| `unite_id` | UUID | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `article_propose_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `article_propose_rang_uk` | unicité | `UNIQUE (locataire_id, demande_id, rang)` |
| `article_propose_demande_fk` | clé étrangère | `FOREIGN KEY (locataire_id, demande_id) REFERENCES traiteur.demande (locataire_id, id)` |
| `article_propose_nature_ck` | vérification | `CHECK (nature IN ('METS', 'DENREE'))` |
| `article_propose_unite_ck` | vérification | `CHECK ((nature = 'DENREE') = (unite_id IS NOT NULL))` |
| `article_propose_quantite_ck` | vérification | `CHECK (quantite > 0 AND quantite <= 100000)` |
| `article_propose_rang_ck` | vérification | `CHECK (rang BETWEEN 0 AND 29)` |

### `traiteur.cout_service`

- Créée par le changeset `vinafood:traiteur:vf48-imputation-services-servis` — ADR 0176, EF-51, EF-57, VF-48
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `valeur_sorties` | NUMERIC(14, 2) | oui |  |
| `forfait_par_personne` | NUMERIC(6, 2) | oui |  |
| `personnes` | INTEGER | oui |  |
| `montant` | NUMERIC(14, 2) | oui |  |
| `categorie` | VARCHAR(12) | oui |  |
| `reference` | VARCHAR(17) | oui |  |
| `etabli_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `cout_service_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `cout_service_demande_fk` | clé étrangère | `FOREIGN KEY (locataire_id, id) REFERENCES traiteur.demande (locataire_id, id)` |
| `cout_service_categorie_ck` | vérification | `CHECK (categorie IN ('CONSOMMATION', 'ENGAGEMENT', 'AUCUNE'))` |
| `cout_service_montants_ck` | vérification | `CHECK (valeur_sorties >= 0 AND forfait_par_personne BETWEEN 0 AND 1000 AND montant = valeur_sorties + forfait_par_personne * personnes)` |
| `cout_service_personnes_ck` | vérification | `CHECK (personnes BETWEEN 1 AND 500)` |

### `traiteur.demande`

- Créée par le changeset `vinafood:traiteur:001-demandes-etapes-proposition` — ADR 0040, ADR 0145, ADR 0171, EF-57, VF-30, VF-43
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `demandeur` | VARCHAR(200) | oui |  |
| `type_traiteur_id` | UUID | oui |  |
| `jour` | DATE | oui |  |
| `heure` | TIME | oui |  |
| `personnes` | INTEGER | oui |  |
| `lieu` | VARCHAR(120) | oui |  |
| `restrictions` | VARCHAR(300) | non |  |
| `remarques` | VARCHAR(500) | non |  |
| `etat` | VARCHAR(20) | oui |  |
| `message` | VARCHAR(500) | non |  |
| `cout_estime` | NUMERIC(12, 2) | non |  |
| `cout_partiel` | BOOLEAN | non |  |
| `version` | BIGINT | oui |  |
| `demandee_le` | TIMESTAMPTZ | oui |  |
| `courriel_avis` | VARCHAR(254) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `demande_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `demande_personnes_ck` | vérification | `CHECK (personnes BETWEEN 1 AND 500)` |
| `demande_etat_ck` | vérification | `CHECK (etat IN ('SOUMISE', 'PRECISION_DEMANDEE', 'ACCEPTEE', 'REFUSEE', 'SERVIE', 'ANNULEE'))` |
| `demande_cout_ck` | vérification | `CHECK ((cout_estime IS NULL) = (cout_partiel IS NULL) AND (cout_estime IS NULL OR cout_estime >= 0))` |
| `demande_version_ck` | vérification | `CHECK (version >= 0)` |
| `demande_avis_final_ck` | vérification | `CHECK (courriel_avis IS NULL OR etat NOT IN ('REFUSEE', 'SERVIE', 'ANNULEE'))` |

Index : `demande_site_ix` (locataire_id, site_id, jour, heure) ; `demande_demandeur_ix` (locataire_id, demandeur, demandee_le)

Opérations d'API qui la nomment : `GET /api/v1/traiteur/demandes` ; `POST /api/v1/traiteur/demandes` ; `GET /api/v1/traiteur/demandes/{id}` ; `PUT /api/v1/traiteur/demandes/{id}` ; `POST /api/v1/traiteur/demandes/{id}/annulation` ; `DELETE /api/v1/traiteur/demandes/{id}/avis-courriel` ; `POST /api/v1/traiteur/demandes/{id}/decisions` ; `POST /api/v1/traiteur/demandes/{id}/service`

### `traiteur.etape`

- Créée par le changeset `vinafood:traiteur:001-demandes-etapes-proposition` — ADR 0040, ADR 0145, EF-57, VF-30
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `demande_id` | UUID | oui |  |
| `rang` | INTEGER | oui |  |
| `etat` | VARCHAR(20) | oui |  |
| `par` | VARCHAR(200) | oui |  |
| `le` | TIMESTAMPTZ | oui |  |
| `message` | VARCHAR(500) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `etape_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `etape_rang_uk` | unicité | `UNIQUE (locataire_id, demande_id, rang)` |
| `etape_demande_fk` | clé étrangère | `FOREIGN KEY (locataire_id, demande_id) REFERENCES traiteur.demande (locataire_id, id)` |
| `etape_rang_ck` | vérification | `CHECK (rang BETWEEN 0 AND 49)` |

### `traiteur.forfait_type`

- Créée par le changeset `vinafood:traiteur:vf48-imputation-services-servis` — ADR 0176, EF-51, EF-57, VF-48
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `type_traiteur_id` | UUID | oui |  |
| `montant_par_personne` | NUMERIC(6, 2) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `forfait_type_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `forfait_type_type_uk` | unicité | `UNIQUE (locataire_id, type_traiteur_id)` |
| `forfait_type_parametres_fk` | clé étrangère | `FOREIGN KEY (locataire_id) REFERENCES traiteur.parametres_imputation (locataire_id)` |
| `forfait_type_montant_ck` | vérification | `CHECK (montant_par_personne BETWEEN 0 AND 1000)` |

### `traiteur.parametres`

- Créée par le changeset `vinafood:traiteur:001-demandes-etapes-proposition` — ADR 0040, ADR 0145, ADR 0171, EF-57, VF-30, VF-43
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `delai_minimal_heures` | INTEGER | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(200) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |
| `avis_courriel_resident` | BOOLEAN | oui | false |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_delai_ck` | vérification | `CHECK (delai_minimal_heures BETWEEN 0 AND 720)` |
| `parametres_version_ck` | vérification | `CHECK (version >= 1)` |

Opérations d'API qui la nomment : `GET /api/v1/traiteur/parametres` ; `PUT /api/v1/traiteur/parametres` ; `GET /api/v1/traiteur/parametres/imputation` ; `PUT /api/v1/traiteur/parametres/imputation`

### `traiteur.parametres_imputation`

- Créée par le changeset `vinafood:traiteur:vf48-imputation-services-servis` — ADR 0176, EF-51, EF-57, VF-48
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `categorie` | VARCHAR(12) | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(200) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_imputation_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_imputation_categorie_ck` | vérification | `CHECK (categorie IN ('CONSOMMATION', 'ENGAGEMENT', 'AUCUNE'))` |
| `parametres_imputation_version_ck` | vérification | `CHECK (version >= 1)` |

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/traiteur/demandes` | `listerDemandesTraiteurSite` |
| POST | `/api/v1/traiteur/demandes` | `deposerDemandeTraiteur` |
| GET | `/api/v1/traiteur/demandes/{id}` | `lireDemandeTraiteur` |
| PUT | `/api/v1/traiteur/demandes/{id}` | `modifierDemandeTraiteur` |
| POST | `/api/v1/traiteur/demandes/{id}/annulation` | `annulerDemandeTraiteur` |
| DELETE | `/api/v1/traiteur/demandes/{id}/avis-courriel` | `retirerAvisCourrielTraiteur` |
| POST | `/api/v1/traiteur/demandes/{id}/decisions` | `deciderDemandeTraiteur` |
| POST | `/api/v1/traiteur/demandes/{id}/service` | `servirDemandeTraiteur` |
| GET | `/api/v1/traiteur/denrees` | `rechercherDenreesTraiteur` |
| POST | `/api/v1/traiteur/estimations` | `estimerCoutTraiteur` |
| GET | `/api/v1/traiteur/mes-demandes` | `listerMesDemandesTraiteur` |
| GET | `/api/v1/traiteur/mets` | `listerMetsTraiteur` |
| GET | `/api/v1/traiteur/parametres` | `lireParametresTraiteur` |
| PUT | `/api/v1/traiteur/parametres` | `remplacerParametresTraiteur` |
| GET | `/api/v1/traiteur/parametres/imputation` | `lireImputationTraiteur` |
| PUT | `/api/v1/traiteur/parametres/imputation` | `remplacerImputationTraiteur` |
| GET | `/api/v1/traiteur/references` | `lireReferencesTraiteur` |
