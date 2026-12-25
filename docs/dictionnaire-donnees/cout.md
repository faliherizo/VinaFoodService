# Module `cout`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

1 table(s), 6 opération(s) d'API.

## Exigences servies

- EF-02 — VF-88, VF-89
- EF-05 — VF-88
- EF-08 — VF-06, VF-88
- EF-10 — VF-06
- EF-11 — VF-08, VF-89
- EF-12 — VF-06
- EF-13 — VF-24, VF-80, VF-81
- EF-14 — VF-24, VF-80, VF-81
- EF-15 — VF-24, VF-80, VF-81
- EF-16 — VF-24, VF-80, VF-81
- EF-18 — VF-08
- EF-20 — VF-08
- EF-21 — VF-08
- EF-22 — VF-08
- EF-27 — VF-08, VF-89
- EF-28 — VF-20
- EF-47 — VF-80
- EF-55 — VF-81
- EF-60 — VF-81

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [06 — Bottin de recettes, fiche recette, recette en cuisine](../maquettes/ecrans/06-recettes.md) | `/planification/recettes`, `/planification/recettes/:id`, `/planification/recettes/:id/cuisine` | oui |
| [09 — Cycle de menus et règles de composition](../maquettes/ecrans/09-cycles-et-menus.md) | `/planification/cycles`, `/planification/cycles/:id`, `/planification/regles` | oui |
| [10 — Recommandations de menus et simulation](../maquettes/ecrans/10-recommandations-simulation.md) | `/planification/recommandations` | oui |
| [20 — Espace résident (menu du jour, traiteur) et examen des demandes](../maquettes/ecrans/20-espace-resident-traiteur.md) | `/resident/menu-du-jour`, `/resident/traiteur`, `/resident/traiteur/nouvelle`, `/site/traiteur` | oui |

## Tables

### `cout.bornes_intervalle`

- Créée par le changeset `vinafood:cout:001-bornes-intervalle` — ADR 0040, ADR 0116, EF-12, VF-06
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE (borne_basse, borne_haute, version, modifie_par, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `type_plat_id` | UUID | oui |  |
| `borne_basse` | NUMERIC(7, 2) | oui |  |
| `borne_haute` | NUMERIC(7, 2) | oui |  |
| `version` | BIGINT | oui |  |
| `modifie_par` | VARCHAR(255) | oui |  |
| `modifie_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `bornes_intervalle_pk` | clé primaire | `PRIMARY KEY (locataire_id, type_plat_id)` |
| `bornes_intervalle_ordre_ck` | vérification | `CHECK (borne_basse > 0 AND borne_basse < borne_haute AND borne_haute <= 10000)` |
| `bornes_intervalle_version_ck` | vérification | `CHECK (version >= 1)` |

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/couts/intervalles` | `listerBornesIntervalles` |
| PUT | `/api/v1/couts/intervalles/{typePlatId}` | `remplacerBornesIntervalle` |
| GET | `/api/v1/couts/recettes` | `listerCoutsRecettes` |
| GET | `/api/v1/couts/recettes/selection` | `listerCoutsSelection` |
| GET | `/api/v1/couts/recettes/{recetteId}/versions/{numero}` | `lireCoutVersion` |
| GET | `/api/v1/couts/sites/{siteId}/fournisseurs` | `listerFournisseursSite` |
