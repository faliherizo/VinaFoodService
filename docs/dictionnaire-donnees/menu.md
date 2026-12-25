# Module `menu`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

11 table(s), 38 opération(s) d'API.

## Exigences servies

- EF-02 — VF-89
- EF-03 — VF-42
- EF-11 — VF-08, VF-89
- EF-17 — VF-07
- EF-18 — VF-08, VF-90
- EF-19 — VF-07
- EF-20 — VF-08, VF-90
- EF-21 — VF-08, VF-90
- EF-22 — VF-08, VF-90
- EF-23 — VF-17, VF-42
- EF-24 — VF-17
- EF-25 — VF-42
- EF-26 — VF-19
- EF-27 — VF-08, VF-89, VF-90
- EF-28 — VF-20, VF-42
- EF-48 — VF-19
- EF-49 — VF-19
- EF-58 — VF-42
- EF-64 — VF-42

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [08 — Contingents, cédules et présences](../maquettes/ecrans/08-contingents-presences.md) | `/planification/contingents` | oui |
| [09 — Cycle de menus et règles de composition](../maquettes/ecrans/09-cycles-et-menus.md) | `/planification/cycles`, `/planification/cycles/:id`, `/planification/regles` | oui |
| [10 — Recommandations de menus et simulation](../maquettes/ecrans/10-recommandations-simulation.md) | `/planification/recommandations` | oui |
| [20 — Espace résident (menu du jour, traiteur) et examen des demandes](../maquettes/ecrans/20-espace-resident-traiteur.md) | `/resident/menu-du-jour`, `/resident/traiteur`, `/resident/traiteur/nouvelle`, `/site/traiteur` | oui |

## Tables

### `menu.classement_mets`

- Créée par le changeset `vinafood:menu:002-menus-regles-validation` — ADR 0040, ADR 0119, ADR 0120, EF-11, EF-18, EF-20, EF-22, EF-27, VF-08
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (familles, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `recette_id` | UUID | oui |  |
| `familles` | UUID[] | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `classement_mets_pk` | clé primaire | `PRIMARY KEY (locataire_id, recette_id)` |
| `classement_mets_familles_ck` | vérification | `CHECK (cardinality(familles) <= 5)` |

### `menu.commentaire_cellule`

- Créée par le changeset `vinafood:menu:006-versions-retours-regles-figees` — ADR 0205, EF-18, EF-20, EF-22, EF-27, VF-90
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `cycle_id` | UUID | oui |  |
| `jour` | INTEGER | oui |  |
| `type_repas_id` | UUID | oui |  |
| `commentaire` | VARCHAR(2000) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `commentaire_cellule_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `commentaire_cellule_uk` | unicité | `UNIQUE (locataire_id, cycle_id, jour, type_repas_id)` |
| `commentaire_cellule_cycle_fk` | clé étrangère | `FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id)` |
| `commentaire_cellule_jour_ck` | vérification | `CHECK (jour BETWEEN 1 AND 120)` |

### `menu.cycle_menus`

- Créée par le changeset `vinafood:menu:001-cycles-journees-exception` — ADR 0040, ADR 0119, ADR 0120, ADR 0205, EF-11, EF-17, EF-18, EF-19, EF-20, EF-22, EF-27, VF-07b, VF-08, VF-90
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (etat), UPDATE (regles_figees_le), UPDATE (version, modifie_par, modifie_le, soumis_par, soumis_le, decide_par, decide_le, commentaire_retour)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `site_id` | UUID | oui |  |
| `nom` | VARCHAR(150) | oui |  |
| `duree_jours` | INTEGER | oui |  |
| `debut` | DATE | oui |  |
| `etat` | VARCHAR(20) | oui |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |
| `version` | BIGINT | oui | 0 |
| `modifie_par` | VARCHAR(255) | non |  |
| `modifie_le` | TIMESTAMPTZ | non |  |
| `soumis_par` | VARCHAR(255) | non |  |
| `soumis_le` | TIMESTAMPTZ | non |  |
| `decide_par` | VARCHAR(255) | non |  |
| `decide_le` | TIMESTAMPTZ | non |  |
| `commentaire_retour` | VARCHAR(2000) | non |  |
| `numero_version` | INTEGER | oui | 1 |
| `precedente_id` | UUID | non |  |
| `version_creee_par` | VARCHAR(255) | non |  |
| `version_creee_le` | TIMESTAMPTZ | non |  |
| `regles_figees_le` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `cycle_menus_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `cycle_menus_duree_ck` | vérification | `CHECK (duree_jours BETWEEN 1 AND 120)` |
| `cycle_menus_etat_ck` | vérification | `CHECK (etat IN ('BROUILLON', 'EN_VALIDATION', 'APPROUVE', 'RETOURNE', 'REMPLACE'))` |
| `cycle_menus_numero_version_ck` | vérification | `CHECK (numero_version >= 1)` |
| `cycle_menus_precedente_ck` | vérification | `CHECK ((precedente_id IS NULL) = (numero_version = 1) AND (precedente_id IS NULL) = (version_creee_par IS NULL) AND (version_creee_par IS NULL) = (version_creee_le IS NULL))` |
| `cycle_menus_precedente_fk` | clé étrangère | `FOREIGN KEY (locataire_id, precedente_id) REFERENCES menu.cycle_menus (locataire_id, id)` |
| `cycle_menus_precedente_uk` | unicité | `UNIQUE (locataire_id, precedente_id)` |

Index : `cycle_menus_site_ix` (locataire_id, site_id, debut DESC) ; `cycle_menus_debut_ix` (locataire_id, debut DESC)

### `menu.decision_recommandation`

- Créée par le changeset `vinafood:menu:003-decisions-recommandation` — ADR 0104, EF-26, EF-48, EF-49, VF-19
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `cycle_id` | UUID | oui |  |
| `cle` | VARCHAR(400) | oui |  |
| `strategie` | VARCHAR(40) | oui |  |
| `decision` | VARCHAR(10) | oui |  |
| `jour` | INTEGER | oui |  |
| `type_repas_id` | UUID | oui |  |
| `date_service` | DATE | oui |  |
| `remplace_id` | UUID | non |  |
| `remplace_nom` | VARCHAR(300) | non |  |
| `propose_id` | UUID | oui |  |
| `propose_nom` | VARCHAR(300) | oui |  |
| `surplus_id` | UUID | non |  |
| `gain` | NUMERIC(14, 4) | oui |  |
| `facteurs_codes` | VARCHAR(40)[] | oui |  |
| `facteurs_valeurs` | VARCHAR(80)[] | oui |  |
| `motif` | VARCHAR(500) | non |  |
| `version_cycle` | BIGINT | oui |  |
| `decide_par` | VARCHAR(255) | oui |  |
| `decide_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `decision_recommandation_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `decision_recommandation_cle_uk` | unicité | `UNIQUE (locataire_id, cycle_id, cle)` |
| `decision_recommandation_cycle_fk` | clé étrangère | `FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id)` |
| `decision_recommandation_decision_ck` | vérification | `CHECK (decision IN ('ACCEPTEE', 'REFUSEE'))` |
| `decision_recommandation_motif_ck` | vérification | `CHECK (decision = 'ACCEPTEE' OR motif IS NOT NULL)` |
| `decision_recommandation_facteurs_ck` | vérification | `CHECK (cardinality(facteurs_codes) = cardinality(facteurs_valeurs))` |

Index : `decision_recommandation_cycle_ix` (locataire_id, cycle_id, decide_le DESC) ; `decision_recommandation_surplus_ix` (locataire_id, surplus_id, decide_le DESC) WHERE surplus_id IS NOT NULL

### `menu.journee_exception`

- Créée par le changeset `vinafood:menu:001-cycles-journees-exception` — EF-17, EF-19, VF-07b
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `cycle_id` | UUID | oui |  |
| `jour` | INTEGER | oui |  |
| `journee_thematique_id` | UUID | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `journee_exception_pk` | clé primaire | `PRIMARY KEY (locataire_id, cycle_id, jour)` |
| `journee_exception_cycle_fk` | clé étrangère | `FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id)` |
| `journee_exception_jour_ck` | vérification | `CHECK (jour BETWEEN 1 AND 120)` |

### `menu.modification_menu`

- Créée par le changeset `vinafood:menu:002-menus-regles-validation` — ADR 0040, ADR 0119, ADR 0120, ADR 0204, ADR 0205, EF-02, EF-11, EF-18, EF-20, EF-22, EF-27, VF-08, VF-89, VF-90
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `cycle_id` | UUID | oui |  |
| `jour` | INTEGER | oui |  |
| `type_repas_id` | UUID | oui |  |
| `avant` | UUID[] | oui |  |
| `apres` | UUID[] | oui |  |
| `motif` | VARCHAR(500) | non |  |
| `auteur` | VARCHAR(255) | oui |  |
| `le` | TIMESTAMPTZ | oui |  |
| `variantes_avant_recettes` | UUID[] | oui | '{}' |
| `variantes_avant_rangs` | INTEGER[] | oui | '{}' |
| `variantes_avant_denrees` | UUID[] | oui | '{}' |
| `variantes_apres_recettes` | UUID[] | oui | '{}' |
| `variantes_apres_rangs` | INTEGER[] | oui | '{}' |
| `variantes_apres_denrees` | UUID[] | oui | '{}' |
| `recommandes_ecartes` | UUID[] | oui | '{}' |

| Contrainte | Nature | Définition |
|---|---|---|
| `modification_menu_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `modification_menu_cycle_fk` | clé étrangère | `FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id)` |
| `modification_menu_variantes_ck` | vérification | `CHECK (cardinality(variantes_avant_recettes) = cardinality(variantes_avant_rangs) AND cardinality(variantes_avant_rangs) = cardinality(variantes_avant_denrees) AND cardinality(variantes_apres_recettes) = cardinality(variantes_apres_rangs) AND cardinality(variantes_apres_rangs) = cardinality(variantes_apres_denrees))` |
| `modification_menu_recommandes_ck` | vérification | `CHECK (cardinality(recommandes_ecartes) <= 8)` |

Index : `modification_menu_cycle_ix` (locataire_id, cycle_id, le DESC)

### `menu.parametres_cout`

- Créée par le changeset `vinafood:menu:005-variantes-servies-parametres-cout` — ADR 0040, ADR 0204, EF-02, EF-11, EF-27, VF-89
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (strategie, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `strategie` | VARCHAR(40) | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_cout_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_cout_version_ck` | vérification | `CHECK (version >= 1)` |

Opérations d'API qui la nomment : `GET /api/v1/menu/parametres-cout` ; `PUT /api/v1/menu/parametres-cout`

### `menu.regle_composition`

- Créée par le changeset `vinafood:menu:002-menus-regles-validation` — ADR 0040, ADR 0119, ADR 0120, ADR 0205, EF-11, EF-18, EF-20, EF-22, EF-27, VF-08, VF-90
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (strategie, familles, accords_premiere, accords_seconde, seuil, types_repas, types_plat, severite, est_active, version, modifie_par, modifie_le), UPDATE (type_site_id)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `strategie` | VARCHAR(40) | oui |  |
| `familles` | UUID[] | oui |  |
| `accords_premiere` | UUID[] | oui |  |
| `accords_seconde` | UUID[] | oui |  |
| `seuil` | INTEGER | non |  |
| `types_repas` | UUID[] | oui |  |
| `types_plat` | UUID[] | oui |  |
| `severite` | VARCHAR(20) | oui |  |
| `est_active` | BOOLEAN | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |
| `type_site_id` | UUID | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `regle_composition_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `regle_composition_severite_ck` | vérification | `CHECK (severite IN ('BLOQUANTE', 'AVERTISSEMENT'))` |
| `regle_composition_accords_ck` | vérification | `CHECK (cardinality(accords_premiere) = cardinality(accords_seconde))` |

### `menu.regle_figee`

- Créée par le changeset `vinafood:menu:006-versions-retours-regles-figees` — ADR 0205, EF-18, EF-20, EF-22, EF-27, VF-90
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `cycle_id` | UUID | oui |  |
| `regle_id` | UUID | oui |  |
| `regle_version` | BIGINT | oui |  |
| `strategie` | VARCHAR(40) | oui |  |
| `familles` | UUID[] | oui |  |
| `accords_premiere` | UUID[] | oui |  |
| `accords_seconde` | UUID[] | oui |  |
| `seuil` | INTEGER | non |  |
| `types_repas` | UUID[] | oui |  |
| `types_plat` | UUID[] | oui |  |
| `severite` | VARCHAR(20) | oui |  |
| `type_site_id` | UUID | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `regle_figee_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `regle_figee_uk` | unicité | `UNIQUE (locataire_id, cycle_id, regle_id)` |
| `regle_figee_cycle_fk` | clé étrangère | `FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id)` |
| `regle_figee_severite_ck` | vérification | `CHECK (severite IN ('BLOQUANTE', 'AVERTISSEMENT'))` |
| `regle_figee_accords_ck` | vérification | `CHECK (cardinality(accords_premiere) = cardinality(accords_seconde))` |
| `regle_figee_version_ck` | vérification | `CHECK (regle_version >= 0)` |

### `menu.repas_cycle`

- Créée par le changeset `vinafood:menu:002-menus-regles-validation` — ADR 0040, ADR 0119, ADR 0120, ADR 0204, ADR 0205, EF-02, EF-11, EF-18, EF-20, EF-22, EF-27, VF-08, VF-89, VF-90
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `cycle_id` | UUID | oui |  |
| `jour` | INTEGER | oui |  |
| `type_repas_id` | UUID | oui |  |
| `choix` | UUID[] | oui |  |
| `variante_recettes` | UUID[] | oui | '{}' |
| `variante_rangs` | INTEGER[] | oui | '{}' |
| `variante_denrees` | UUID[] | oui | '{}' |
| `recommandes` | UUID[] | oui | '{}' |

| Contrainte | Nature | Définition |
|---|---|---|
| `repas_cycle_pk` | clé primaire | `PRIMARY KEY (locataire_id, cycle_id, jour, type_repas_id)` |
| `repas_cycle_cycle_fk` | clé étrangère | `FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id)` |
| `repas_cycle_jour_ck` | vérification | `CHECK (jour BETWEEN 1 AND 120)` |
| `repas_cycle_choix_ck` | vérification | `CHECK (cardinality(choix) BETWEEN 1 AND 8)` |
| `repas_cycle_variantes_ck` | vérification | `CHECK (cardinality(variante_recettes) = cardinality(variante_rangs) AND cardinality(variante_rangs) = cardinality(variante_denrees) AND cardinality(variante_rangs) <= 480)` |
| `repas_cycle_recommandes_ck` | vérification | `CHECK (cardinality(recommandes) <= 8)` |

### `menu.scenario_simulation`

- Créée par le changeset `vinafood:menu:004-scenarios-simulation` — ADR 0151, EF-28, VF-20
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `cycle_id` | UUID | oui |  |
| `nom` | VARCHAR(120) | oui |  |
| `date_debut` | DATE | oui |  |
| `jours` | INTEGER | oui |  |
| `variations` | JSONB | oui |  |
| `cree_par` | VARCHAR(255) | oui |  |
| `cree_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `scenario_simulation_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `scenario_simulation_cycle_fk` | clé étrangère | `FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id)` |
| `scenario_simulation_nom_ck` | vérification | `CHECK (length(btrim(nom)) BETWEEN 1 AND 120)` |
| `scenario_simulation_jours_ck` | vérification | `CHECK (jours BETWEEN 1 AND 28)` |
| `scenario_simulation_variations_ck` | vérification | `CHECK (jsonb_typeof(variations) = 'array' AND jsonb_array_length(variations) <= 10)` |

Index : `scenario_simulation_cycle_ix` (locataire_id, cycle_id, cree_le DESC)

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/menu/calage` | `proposerCalage` |
| GET | `/api/v1/menu/cycles` | `listerCycles` |
| POST | `/api/v1/menu/cycles` | `creerCycle` |
| GET | `/api/v1/menu/cycles/{id}` | `lireCycle` |
| POST | `/api/v1/menu/cycles/{id}/approbation` | `approuverCycle` |
| GET | `/api/v1/menu/cycles/{id}/calendrier` | `calendrierCycle` |
| GET | `/api/v1/menu/cycles/{id}/controles` | `controlerCycle` |
| GET | `/api/v1/menu/cycles/{id}/cout-previsionnel` | `coutPrevisionnelCycle` |
| DELETE | `/api/v1/menu/cycles/{id}/exceptions/{jour}` | `retirerJourneeException` |
| PUT | `/api/v1/menu/cycles/{id}/exceptions/{jour}` | `prevoirJourneeException` |
| GET | `/api/v1/menu/cycles/{id}/modifications` | `listerModificationsMenu` |
| POST | `/api/v1/menu/cycles/{id}/nouvelle-version` | `creerNouvelleVersionCycle` |
| GET | `/api/v1/menu/cycles/{id}/popularites` | `popularitesCycle` |
| GET | `/api/v1/menu/cycles/{id}/recommandations` | `recommandationsCycle` |
| GET | `/api/v1/menu/cycles/{id}/recommandations/decisions` | `decisionsRecommandation` |
| POST | `/api/v1/menu/cycles/{id}/recommandations/decisions` | `deciderRecommandation` |
| PUT | `/api/v1/menu/cycles/{id}/repas` | `composerRepas` |
| POST | `/api/v1/menu/cycles/{id}/retour` | `retournerCycle` |
| GET | `/api/v1/menu/cycles/{id}/simulations` | `scenariosSimulation` |
| POST | `/api/v1/menu/cycles/{id}/simulations` | `enregistrerScenario` |
| POST | `/api/v1/menu/cycles/{id}/simulations/calcul` | `simulerScenario` |
| GET | `/api/v1/menu/cycles/{id}/simulations/comparaison` | `comparerScenarios` |
| GET | `/api/v1/menu/cycles/{id}/simulations/{scenarioId}` | `scenarioSimulation` |
| POST | `/api/v1/menu/cycles/{id}/simulations/{scenarioId}/application` | `appliquerScenario` |
| POST | `/api/v1/menu/cycles/{id}/soumission` | `soumettreCycle` |
| GET | `/api/v1/menu/journees-thematiques` | `listerJourneesThematiques` |
| GET | `/api/v1/menu/menu-du-jour` | `lireMenuDuJour` |
| GET | `/api/v1/menu/mets` | `listerMetsMenu` |
| GET | `/api/v1/menu/mets/variantes` | `variantesMetsMenu` |
| PUT | `/api/v1/menu/mets/{recetteId}/familles` | `classerMets` |
| GET | `/api/v1/menu/parametres-cout` | `lireParametresCout` |
| PUT | `/api/v1/menu/parametres-cout` | `remplacerParametresCout` |
| GET | `/api/v1/menu/reemplois` | `reemploisSurplus` |
| GET | `/api/v1/menu/references` | `lireReferencesMenu` |
| GET | `/api/v1/menu/regles` | `listerReglesComposition` |
| POST | `/api/v1/menu/regles` | `creerRegleComposition` |
| PUT | `/api/v1/menu/regles/{id}` | `modifierRegleComposition` |
| GET | `/api/v1/menu/strategies` | `listerStrategiesComposition` |
