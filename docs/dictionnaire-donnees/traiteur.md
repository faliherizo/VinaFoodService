# Module `traiteur`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

4 table(s), 14 opération(s) d'API.

## Exigences servies

- EF-57 — VF-30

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

### `traiteur.demande`

- Créée par le changeset `vinafood:traiteur:001-demandes-etapes-proposition` — ADR 0040, ADR 0145, EF-57, VF-30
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

| Contrainte | Nature | Définition |
|---|---|---|
| `demande_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `demande_personnes_ck` | vérification | `CHECK (personnes BETWEEN 1 AND 500)` |
| `demande_etat_ck` | vérification | `CHECK (etat IN ('SOUMISE', 'PRECISION_DEMANDEE', 'ACCEPTEE', 'REFUSEE', 'SERVIE', 'ANNULEE'))` |
| `demande_cout_ck` | vérification | `CHECK ((cout_estime IS NULL) = (cout_partiel IS NULL) AND (cout_estime IS NULL OR cout_estime >= 0))` |
| `demande_version_ck` | vérification | `CHECK (version >= 0)` |

Index : `demande_site_ix` (locataire_id, site_id, jour, heure) ; `demande_demandeur_ix` (locataire_id, demandeur, demandee_le)

Opérations d'API qui la nomment : `GET /api/v1/traiteur/demandes` ; `POST /api/v1/traiteur/demandes` ; `GET /api/v1/traiteur/demandes/{id}` ; `PUT /api/v1/traiteur/demandes/{id}` ; `POST /api/v1/traiteur/demandes/{id}/annulation` ; `POST /api/v1/traiteur/demandes/{id}/decisions` ; `POST /api/v1/traiteur/demandes/{id}/service`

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

### `traiteur.parametres`

- Créée par le changeset `vinafood:traiteur:001-demandes-etapes-proposition` — ADR 0040, ADR 0145, EF-57, VF-30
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

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_delai_ck` | vérification | `CHECK (delai_minimal_heures BETWEEN 0 AND 720)` |
| `parametres_version_ck` | vérification | `CHECK (version >= 1)` |

Opérations d'API qui la nomment : `GET /api/v1/traiteur/parametres` ; `PUT /api/v1/traiteur/parametres`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/traiteur/demandes` | `listerDemandesTraiteurSite` |
| POST | `/api/v1/traiteur/demandes` | `deposerDemandeTraiteur` |
| GET | `/api/v1/traiteur/demandes/{id}` | `lireDemandeTraiteur` |
| PUT | `/api/v1/traiteur/demandes/{id}` | `modifierDemandeTraiteur` |
| POST | `/api/v1/traiteur/demandes/{id}/annulation` | `annulerDemandeTraiteur` |
| POST | `/api/v1/traiteur/demandes/{id}/decisions` | `deciderDemandeTraiteur` |
| POST | `/api/v1/traiteur/demandes/{id}/service` | `servirDemandeTraiteur` |
| GET | `/api/v1/traiteur/denrees` | `rechercherDenreesTraiteur` |
| POST | `/api/v1/traiteur/estimations` | `estimerCoutTraiteur` |
| GET | `/api/v1/traiteur/mes-demandes` | `listerMesDemandesTraiteur` |
| GET | `/api/v1/traiteur/mets` | `listerMetsTraiteur` |
| GET | `/api/v1/traiteur/parametres` | `lireParametresTraiteur` |
| PUT | `/api/v1/traiteur/parametres` | `remplacerParametresTraiteur` |
| GET | `/api/v1/traiteur/references` | `lireReferencesTraiteur` |
