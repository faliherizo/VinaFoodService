# Module `notification`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

2 table(s), 3 opération(s) d'API.

## Exigences servies

- EF-33 — VF-10
- EF-36 — VF-09, VF-92
- EF-37 — VF-09, VF-92
- EF-39 — VF-10
- EF-40 — VF-10
- EF-41 — VF-10
- EF-42 — VF-10
- EF-43 — VF-46
- EF-47 — VF-14, VF-59
- EF-57 — VF-43

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [01 — Tableau de bord et alertes](../maquettes/ecrans/01-tableau-de-bord.md) | `/`, `/alertes` | oui |
| [02 — Ma journée (chef cuisinier, tablette)](../maquettes/ecrans/02-journee-du-site.md) | `/site/journee` | oui |
| [12 — Commandes](../maquettes/ecrans/12-commandes.md) | `/approvisionnement/commandes`, `/approvisionnement/commandes/:id` | oui |
| [13 — Réception, retours et attestation (tablette)](../maquettes/ecrans/13-receptions.md) | `/approvisionnement/receptions`, `/approvisionnement/receptions/:commande` | oui |
| [14 — Inventaire et prises d'inventaire](../maquettes/ecrans/14-inventaire.md) | `/site/inventaire`, `/site/prises-inventaire`, `/site/prises-inventaire/:priseId` | oui |
| [22 — Espace fournisseur](../maquettes/ecrans/22-espace-fournisseur.md) | `/fournisseur/commandes`, `/fournisseur/articles`, `/fournisseur/prix`, `/fournisseur/credits` | oui |
| [23 — Administration : référentiels, paramètres, rôles, connecteurs et reprise](../maquettes/ecrans/23-administration.md) | `/administration/catalogues`, `/administration/parametres`, `/administration/acces`, `/administration/connecteurs` | oui |

## Tables

### `notification.destinataires`

- Créée par le changeset `vinafood:notification:001-destinataires-et-boite-envoi`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `par_type` | JSONB | oui | '{}'::jsonb |

| Contrainte | Nature | Définition |
|---|---|---|
| `destinataires_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |

Opérations d'API qui la nomment : `GET /api/v1/notifications/destinataires` ; `POST /api/v1/notifications/destinataires`

### `notification.notification`

- Créée par le changeset `vinafood:notification:001-destinataires-et-boite-envoi` — ADR 0186, ADR 0206, EF-37, VF-59, VF-92
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `type` | VARCHAR(40) | oui |  |
| `destinataire` | VARCHAR(254) | oui |  |
| `statut` | VARCHAR(20) | oui |  |
| `tentatives` | INTEGER | oui |  |
| `motif` | VARCHAR(40) | non |  |
| `preparee` | TIMESTAMPTZ | oui |  |
| `traitee` | TIMESTAMPTZ | non |  |
| `langue` | VARCHAR(5) | non |  |
| `reference_id` | UUID | non |  |
| `reference_rang` | SMALLINT | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `notification_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `notification_tentatives_ck` | vérification | `CHECK (tentatives BETWEEN 0 AND 3)` |
| `notification_langue_ck` | vérification | `CHECK (langue IS NULL OR langue IN ('fr-CA', 'en-CA'))` |
| `notification_reference_ck` | vérification | `CHECK ((reference_id IS NULL) = (reference_rang IS NULL) AND (reference_rang IS NULL OR reference_rang BETWEEN 0 AND 99))` |

Index : `notification_attente_ix` (locataire_id, preparee) WHERE statut = 'EN_ATTENTE' ; `notification_recentes_ix` (locataire_id, preparee DESC)

Opérations d'API qui la nomment : `GET /api/v1/notifications` ; `GET /api/v1/notifications/destinataires` ; `POST /api/v1/notifications/destinataires`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/notifications` | `lister_27` |
| GET | `/api/v1/notifications/destinataires` | `lire_6` |
| POST | `/api/v1/notifications/destinataires` | `definir_5` |
