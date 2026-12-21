# Module `synchronisation`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

2 table(s), 5 opération(s) d'API.

## Exigences servies

- EF-34 — VF-55
- EF-38 — VF-15, VF-40, VF-55
- EF-39 — VF-55
- EF-41 — VF-55
- EF-58 — VF-15, VF-40

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [02 — Ma journée (chef cuisinier, tablette)](../maquettes/ecrans/02-journee-du-site.md) | `/site/journee` | oui |
| [12 — Commandes](../maquettes/ecrans/12-commandes.md) | `/approvisionnement/commandes`, `/approvisionnement/commandes/:id` | oui |
| [13 — Réception, retours et attestation (tablette)](../maquettes/ecrans/13-receptions.md) | `/approvisionnement/receptions`, `/approvisionnement/receptions/:commande` | oui |
| [14 — Inventaire et prises d'inventaire](../maquettes/ecrans/14-inventaire.md) | `/site/inventaire`, `/site/prises-inventaire`, `/site/prises-inventaire/:priseId` | oui |
| [15 — Registres : congélation, surplus, pertes (tablette)](../maquettes/ecrans/15-registres.md) | `/site/registres` | oui |
| [23 — Administration : référentiels, paramètres, rôles, connecteurs et reprise](../maquettes/ecrans/23-administration.md) | `/administration/catalogues`, `/administration/parametres`, `/administration/acces`, `/administration/connecteurs` | oui |

## Tables

### `synchronisation.operation`

- Créée par le changeset `vinafood:synchronisation:001-journal-et-parametres` — ADR 0040, ADR 0102, ADR 0168, EF-38, EF-58, ENF-15, VF-15, VF-40
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `type` | VARCHAR(30) | oui |  |
| `auteur` | VARCHAR(255) | oui |  |
| `saisie_le` | TIMESTAMPTZ | oui |  |
| `recue_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `operation_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `operation_type_ck` | vérification | `CHECK (type IN ('CONSTAT_RECEPTION', 'COMPTE_INVENTAIRE', 'PRODUCTION_REPAS', 'SURPLUS_REPAS', 'CONGELATION_SURPLUS', 'SORTIE_CONGELATION', 'INSCRIPTION_LOT'))` |

Index : `operation_recue_ix` (locataire_id, recue_le)

### `synchronisation.parametres`

- Créée par le changeset `vinafood:synchronisation:001-journal-et-parametres` — ADR 0040, ADR 0102, ADR 0168, EF-38, EF-58, ENF-15, VF-15, VF-40
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `duree_hors_ligne_heures` | INTEGER | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | non |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_duree_ck` | vérification | `CHECK (duree_hors_ligne_heures BETWEEN 1 AND 720)` |
| `parametres_version_ck` | vérification | `CHECK (version >= 1)` |

Opérations d'API qui la nomment : `GET /api/v1/synchronisation/parametres` ; `PUT /api/v1/synchronisation/parametres`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| POST | `/api/v1/synchronisation/lots` | `synchroniserLot` |
| GET | `/api/v1/synchronisation/parametres` | `lireParametresSynchronisation` |
| PUT | `/api/v1/synchronisation/parametres` | `remplacerParametresSynchronisation` |
| GET | `/api/v1/synchronisation/sites` | `listerSitesSynchronisation` |
| GET | `/api/v1/synchronisation/sites/{siteId}/paquet` | `telechargerPaquetSite` |
