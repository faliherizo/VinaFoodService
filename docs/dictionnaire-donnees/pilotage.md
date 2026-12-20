# Module `pilotage`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

7 table(s), 15 opération(s) d'API.

## Exigences servies

- EF-13 — VF-24
- EF-14 — VF-24
- EF-15 — VF-24
- EF-16 — VF-24
- EF-43 — VF-41
- EF-47 — VF-14, VF-41
- EF-51 — VF-41
- EF-56 — VF-41
- EF-60 — VF-25
- EF-62 — VF-31, VF-39
- EF-63 — VF-31, VF-39

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [01 — Tableau de bord et alertes](../maquettes/ecrans/01-tableau-de-bord.md) | `/`, `/alertes` | oui |
| [02 — Ma journée (chef cuisinier, tablette)](../maquettes/ecrans/02-journee-du-site.md) | `/site/journee` | oui |
| [14 — Inventaire et prises d'inventaire](../maquettes/ecrans/14-inventaire.md) | `/site/inventaire`, `/site/prises-inventaire`, `/site/prises-inventaire/:priseId` | oui |
| [23 — Administration : référentiels, paramètres, rôles, connecteurs et reprise](../maquettes/ecrans/23-administration.md) | `/administration/catalogues`, `/administration/parametres`, `/administration/acces`, `/administration/connecteurs` | oui |

## Tables

### `pilotage.accuse_alerte`

- Créée par le changeset `vinafood:pilotage:001-alertes` — ADR 0040, ADR 0149, ADR 0150, EF-47, VF-14
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `cle` | VARCHAR(300) | oui |  |
| `site_id` | UUID | oui |  |
| `etat` | VARCHAR(20) | oui |  |
| `motif` | VARCHAR(500) | non |  |
| `accuse_par` | VARCHAR(255) | oui |  |
| `accuse_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `accuse_alerte_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `accuse_alerte_etat_ck` | vérification | `CHECK (etat IN ('VUE', 'TRAITEE'))` |
| `accuse_alerte_motif_ck` | vérification | `CHECK (etat <> 'TRAITEE' OR motif IS NOT NULL)` |

Index : `accuse_alerte_cle_ix` (locataire_id, cle, accuse_le DESC, id)

### `pilotage.niveau_critique`

- Créée par le changeset `vinafood:pilotage:001-alertes` — ADR 0040, ADR 0149, ADR 0150, EF-47, VF-14
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `denree_id` | UUID | oui |  |
| `site_id` | UUID | non |  |
| `quantite` | NUMERIC(14, 3) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `niveau_critique_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `niveau_critique_parametres_fk` | clé étrangère | `FOREIGN KEY (locataire_id) REFERENCES pilotage.parametres_alertes (locataire_id)` |
| `niveau_critique_quantite_ck` | vérification | `CHECK (quantite BETWEEN 0 AND 1000000)` |

Index : `niveau_critique_denree_site_uk` unique (locataire_id, denree_id, COALESCE(site_id, '00000000-0000-0000-0000-000000000000'::uuid))

### `pilotage.parametres_alertes`

- Créée par le changeset `vinafood:pilotage:001-alertes` — ADR 0040, ADR 0149, ADR 0150, EF-47, VF-14
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_alertes_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_alertes_version_ck` | vérification | `CHECK (version >= 1)` |

### `pilotage.parametres_anomalies`

- Créée par le changeset `vinafood:pilotage:002-anomalies` — ADR 0040, ADR 0155, EF-63, VF-31
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_anomalies_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_anomalies_version_ck` | vérification | `CHECK (version >= 1)` |

### `pilotage.reglage_alerte`

- Créée par le changeset `vinafood:pilotage:001-alertes` — ADR 0040, ADR 0149, ADR 0150, EF-47, VF-14
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `type` | VARCHAR(30) | oui |  |
| `actif` | BOOLEAN | oui |  |
| `seuil` | INTEGER | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `reglage_alerte_pk` | clé primaire | `PRIMARY KEY (locataire_id, type)` |
| `reglage_alerte_parametres_fk` | clé étrangère | `FOREIGN KEY (locataire_id) REFERENCES pilotage.parametres_alertes (locataire_id)` |
| `reglage_alerte_seuil_ck` | vérification | `CHECK (seuil BETWEEN 0 AND 10000)` |

### `pilotage.reglage_anomalie`

- Créée par le changeset `vinafood:pilotage:002-anomalies` — ADR 0040, ADR 0155, EF-63, VF-31
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `type` | VARCHAR(30) | oui |  |
| `actif` | BOOLEAN | oui |  |
| `seuil` | INTEGER | oui |  |
| `fenetre` | INTEGER | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `reglage_anomalie_pk` | clé primaire | `PRIMARY KEY (locataire_id, type)` |
| `reglage_anomalie_parametres_fk` | clé étrangère | `FOREIGN KEY (locataire_id) REFERENCES pilotage.parametres_anomalies (locataire_id)` |
| `reglage_anomalie_bornes_ck` | vérification | `CHECK (seuil BETWEEN 0 AND 1000 AND fenetre BETWEEN 0 AND 1000)` |

### `pilotage.traitement_anomalie`

- Créée par le changeset `vinafood:pilotage:002-anomalies` — ADR 0040, ADR 0155, EF-63, VF-31
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `cle` | VARCHAR(300) | oui |  |
| `site_id` | UUID | oui |  |
| `decision` | VARCHAR(20) | oui |  |
| `motif` | VARCHAR(500) | non |  |
| `traite_par` | VARCHAR(255) | oui |  |
| `traite_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `traitement_anomalie_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `traitement_anomalie_decision_ck` | vérification | `CHECK (decision IN ('PRISE_EN_CHARGE', 'JUSTIFIEE', 'EXCLUE'))` |
| `traitement_anomalie_motif_ck` | vérification | `CHECK (decision = 'PRISE_EN_CHARGE' OR motif IS NOT NULL)` |

Index : `traitement_anomalie_cle_ix` (locataire_id, cle, traite_le DESC, id) ; `traitement_anomalie_site_ix` (locataire_id, site_id, cle, traite_le DESC, id DESC)

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/pilotage/alertes` | `listerAlertesPilotage` |
| POST | `/api/v1/pilotage/alertes/accuses` | `accuserAlertePilotage` |
| GET | `/api/v1/pilotage/alertes/denrees` | `rechercherDenreesAlertes` |
| GET | `/api/v1/pilotage/alertes/parametres` | `lireParametresAlertes` |
| PUT | `/api/v1/pilotage/alertes/parametres` | `remplacerParametresAlertes` |
| GET | `/api/v1/pilotage/anomalies` | `listerAnomaliesPilotage` |
| GET | `/api/v1/pilotage/anomalies/parametres` | `lireParametresAnomalies` |
| PUT | `/api/v1/pilotage/anomalies/parametres` | `remplacerParametresAnomalies` |
| POST | `/api/v1/pilotage/anomalies/traitements` | `traiterAnomaliePilotage` |
| GET | `/api/v1/pilotage/rapports/couts` | `produireRapportCouts` |
| GET | `/api/v1/pilotage/rapports/couts/evolution` | `lireEvolutionCouts` |
| GET | `/api/v1/pilotage/rapports/couts/export.csv` | `exporterRapportCoutsCsv` |
| GET | `/api/v1/pilotage/rapports/couts/export.pdf` | `exporterRapportCoutsPdf` |
| GET | `/api/v1/pilotage/references` | `lireReferencesPilotage` |
| GET | `/api/v1/pilotage/tableau-de-bord` | `lireTableauDeBordPilotage` |
