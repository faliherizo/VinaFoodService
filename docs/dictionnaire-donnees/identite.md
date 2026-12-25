# Module `identite`

> Généré par `scripts/generer_dictionnaire_donnees.py` — ne pas modifier à la main.

25 table(s), 67 opération(s) d'API.

## Exigences servies

- EF-09 — VF-03b
- EF-18 — VF-90
- EF-20 — VF-90
- EF-21 — VF-90
- EF-22 — VF-90
- EF-27 — VF-90
- EF-43 — VF-84
- EF-47 — VF-50, VF-59, VF-84
- EF-51 — VF-52, VF-75
- EF-52 — VF-01c, VF-03b, VF-52, VF-75, VF-85
- EF-53 — VF-52, VF-75
- EF-60 — VF-52

## Écrans

| Fiche | Routes | Contrôlé en e2e |
|---|---|---|
| [03 — Structure : sites, lieux de stockage, organisations partenaires](../maquettes/ecrans/03-structure.md) | `/administration/installations`, `/administration/partenaires` | oui |
| [23 — Administration : référentiels, paramètres, rôles, connecteurs et reprise](../maquettes/ecrans/23-administration.md) | `/administration/catalogues`, `/administration/parametres`, `/administration/acces`, `/administration/connecteurs` | oui |

## Tables

### `identite.appartenance_organisation`

- Créée par le changeset `vinafood:identite:vf01c-appartenance-organisation` — VF-01c
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE (fin, donneur_ordre), UPDATE (partenaire_id, modifie_le)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `utilisateur_id` | UUID | oui |  |
| `partenaire_id` | UUID | non |  |
| `modifie_le` | TIMESTAMPTZ | oui | now() |
| `id` | UUID | oui | gen_random_uuid() |
| `donneur_ordre` | BOOLEAN | oui | false |
| `debut` | DATE | oui | (now() AT TIME ZONE '${fuseau_plateforme}')::date |
| `fin` | DATE | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `appartenance_organisation_utilisateur_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.utilisateur (locataire_id, id)` |
| `appartenance_organisation_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `appartenance_organisation_cible_ck` | vérification | `CHECK ((donneur_ordre AND partenaire_id IS NULL) OR (NOT donneur_ordre AND partenaire_id IS NOT NULL))` |
| `appartenance_organisation_periode_ck` | vérification | `CHECK (fin IS NULL OR fin > debut)` |

Index : `appartenance_organisation_en_cours_uk` unique (locataire_id, utilisateur_id) WHERE fin IS NULL ; `appartenance_organisation_utilisateur_ix` (locataire_id, utilisateur_id, debut DESC)

### `identite.attribution`

- Créée par le changeset `vinafood:identite:001-acces` — ADR 0007, ADR 0009, ADR 0045, EF-30, EF-31, EF-33
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `utilisateur_id` | UUID | oui |  |
| `role_id` | UUID | oui |  |
| `installation_id` | UUID | non |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |
| `source` | VARCHAR(20) | oui | 'manuelle' |

| Contrainte | Nature | Définition |
|---|---|---|
| `attribution_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `attribution_utilisateur_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.utilisateur (locataire_id, id)` |
| `attribution_role_fk` | clé étrangère | `FOREIGN KEY (locataire_id, role_id) REFERENCES identite.role (locataire_id, id)` |
| `attribution_source_ck` | vérification | `CHECK (source IN ('manuelle', 'annuaire', 'federation'))` |

Index : `attribution_unique_uk` unique (locataire_id, utilisateur_id, role_id, COALESCE(installation_id, '00000000-0000-0000-0000-000000000000'::uuid)) ; `attribution_utilisateur_ix` (locataire_id, utilisateur_id)

Opérations d'API qui la nomment : `GET /api/v1/acces/utilisateurs/{id}/attributions` ; `POST /api/v1/acces/utilisateurs/{id}/attributions` ; `POST /api/v1/acces/utilisateurs/{id}/attributions/{attributionId}/retrait`

### `identite.code_secours`

- Créée par le changeset `vinafood:identite:007-annuaire-second-facteur` — ADR 0045, EF-30, EF-31, EF-33
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `empreinte` | CHAR(64) | oui |  |
| `utilisateur_id` | UUID | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `code_secours_pk` | clé primaire | `PRIMARY KEY (locataire_id, empreinte)` |
| `code_secours_facteur_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.second_facteur (locataire_id, utilisateur_id) ON DELETE CASCADE` |

Index : `code_secours_utilisateur_ix` (locataire_id, utilisateur_id)

### `identite.compte_annuaire`

- Créée par le changeset `vinafood:identite:007-annuaire-second-facteur` — ADR 0045, EF-30, EF-31, EF-33
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `utilisateur_id` | UUID | oui |  |
| `generation` | INTEGER | oui | 0 |
| `echecs_consecutifs` | INTEGER | oui | 0 |
| `essai_permis_le` | TIMESTAMPTZ | non |  |
| `derniere_connexion_le` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `compte_annuaire_pk` | clé primaire | `PRIMARY KEY (locataire_id, utilisateur_id)` |
| `compte_annuaire_utilisateur_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.utilisateur (locataire_id, id)` |
| `compte_annuaire_compteurs_ck` | vérification | `CHECK (generation >= 0 AND echecs_consecutifs >= 0)` |

### `identite.compte_local`

- Créée par le changeset `vinafood:identite:005-connexion-locale` — ADR 0039, EF-30, EF-32
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `utilisateur_id` | UUID | oui |  |
| `courriel` | VARCHAR(254) | oui |  |
| `empreinte_mot_de_passe` | VARCHAR(200) | non |  |
| `generation` | INTEGER | oui | 0 |
| `echecs_consecutifs` | INTEGER | oui | 0 |
| `essai_permis_le` | TIMESTAMPTZ | non |  |
| `modifie_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `compte_local_pk` | clé primaire | `PRIMARY KEY (locataire_id, utilisateur_id)` |
| `compte_local_utilisateur_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.utilisateur (locataire_id, id)` |
| `compte_local_compteurs_ck` | vérification | `CHECK (generation >= 0 AND echecs_consecutifs >= 0)` |

Opérations d'API qui la nomment : `POST /api/v1/acces/utilisateurs/{id}/compte-local`

### `identite.compte_provisionne`

Compte provisionné : l'utilisateur créé par SCIM, son nom d'utilisateur (peut changer) et son identifiant externe.

- Créée par le changeset `vinafood:identite:vf26-provisionnement-scim`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE (nom_utilisateur)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `utilisateur_id` | UUID | oui |  |
| `nom_utilisateur` | VARCHAR(200) | oui |  |
| `identifiant_externe` | VARCHAR(200) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `compte_provisionne_pk` | clé primaire | `PRIMARY KEY (locataire_id, utilisateur_id)` |
| `compte_provisionne_utilisateur_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.utilisateur (locataire_id, id)` |
| `compte_provisionne_externe_uk` | unicité | `UNIQUE (locataire_id, identifiant_externe)` |

Index : `compte_provisionne_nom_uk` unique (locataire_id, lower(nom_utilisateur))

### `identite.correspondance_groupe`

- Créée par le changeset `vinafood:identite:007-annuaire-second-facteur` — ADR 0045, EF-30, EF-31, EF-33
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `groupe` | VARCHAR(500) | oui |  |
| `role_id` | UUID | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `correspondance_groupe_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `correspondance_groupe_uk` | unicité | `UNIQUE (locataire_id, groupe, role_id)` |
| `correspondance_groupe_role_fk` | clé étrangère | `FOREIGN KEY (locataire_id, role_id) REFERENCES identite.role (locataire_id, id)` |

### `identite.defi_second_facteur`

- Créée par le changeset `vinafood:identite:007-annuaire-second-facteur` — ADR 0045, EF-30, EF-31, EF-33
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `empreinte` | CHAR(64) | oui |  |
| `utilisateur_id` | UUID | oui |  |
| `methode` | VARCHAR(20) | oui |  |
| `generation` | INTEGER | oui |  |
| `expire_le` | TIMESTAMPTZ | oui |  |
| `essais` | INTEGER | oui | 0 |

| Contrainte | Nature | Définition |
|---|---|---|
| `defi_second_facteur_pk` | clé primaire | `PRIMARY KEY (locataire_id, empreinte)` |
| `defi_second_facteur_utilisateur_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.utilisateur (locataire_id, id)` |
| `defi_second_facteur_methode_ck` | vérification | `CHECK (methode IN ('locale', 'annuaire'))` |
| `defi_second_facteur_essais_ck` | vérification | `CHECK (essais BETWEEN 0 AND 5)` |

Index : `defi_second_facteur_expire_ix` (locataire_id, expire_le)

### `identite.groupe_provisionne`

- Créée par le changeset `vinafood:identite:vf26-provisionnement-scim`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE (nom, identifiant_externe)

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `nom` | VARCHAR(256) | oui |  |
| `identifiant_externe` | VARCHAR(200) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `groupe_provisionne_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |

Index : `groupe_provisionne_nom_uk` unique (locataire_id, lower(nom)) ; `groupe_provisionne_externe_ix` (locataire_id, identifiant_externe)

Opérations d'API qui la nomment : `GET /api/v1/acces/groupes-provisionnes` ; `PUT /api/v1/acces/groupes-provisionnes/{id}/roles`

### `identite.identite_externe`

- Créée par le changeset `vinafood:identite:003-identite-externe` — ADR 0036
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `utilisateur_id` | UUID | oui |  |
| `emetteur` | VARCHAR(500) | oui |  |
| `sujet_externe` | VARCHAR(200) | oui |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `identite_externe_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `identite_externe_uk` | unicité | `UNIQUE (locataire_id, emetteur, sujet_externe)` |
| `identite_externe_utilisateur_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.utilisateur (locataire_id, id)` |

Index : `identite_externe_utilisateur_ix` (locataire_id, utilisateur_id)

### `identite.invitation`

- Créée par le changeset `vinafood:identite:003-identite-externe` — ADR 0036
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `empreinte` | CHAR(64) | oui |  |
| `utilisateur_id` | UUID | oui |  |
| `expire_le` | TIMESTAMPTZ | oui |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `invitation_pk` | clé primaire | `PRIMARY KEY (locataire_id, empreinte)` |
| `invitation_utilisateur_uk` | unicité | `UNIQUE (locataire_id, utilisateur_id)` |
| `invitation_utilisateur_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.utilisateur (locataire_id, id)` |

Opérations d'API qui la nomment : `POST /api/v1/acces/utilisateurs/{id}/invitation` ; `POST /api/v1/connexion/invitation`

### `identite.jeton_scim`

- Créée par le changeset `vinafood:identite:vf26-provisionnement-scim`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `empreinte` | CHAR(64) | oui |  |
| `emis_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `jeton_scim_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `jeton_scim_empreinte_ck` | vérification | `CHECK (empreinte ~ '^[0-9a-f]{64}$')` |

### `identite.journal_acces`

- Créée par le changeset `vinafood:identite:007-annuaire-second-facteur` — ADR 0045, EF-30, EF-31, EF-33
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `horodatage` | TIMESTAMPTZ | oui |  |
| `nature` | VARCHAR(40) | oui |  |
| `sujet` | VARCHAR(200) | non |  |
| `methode` | VARCHAR(20) | non |  |
| `origine` | VARCHAR(45) | non |  |
| `detail` | VARCHAR(500) | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `journal_acces_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |

Index : `journal_acces_horodatage_ix` (locataire_id, horodatage DESC) ; `journal_acces_sujet_ix` (locataire_id, sujet, horodatage DESC) WHERE sujet IS NOT NULL

Opérations d'API qui la nomment : `GET /api/v1/acces/journal-acces`

### `identite.lien_reinitialisation`

- Créée par le changeset `vinafood:identite:005-connexion-locale` — ADR 0039, EF-30, EF-32
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `empreinte` | CHAR(64) | oui |  |
| `utilisateur_id` | UUID | oui |  |
| `emis_le` | TIMESTAMPTZ | oui |  |
| `expire_le` | TIMESTAMPTZ | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `lien_reinitialisation_pk` | clé primaire | `PRIMARY KEY (locataire_id, empreinte)` |
| `lien_reinitialisation_utilisateur_uk` | unicité | `UNIQUE (locataire_id, utilisateur_id)` |
| `lien_reinitialisation_compte_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.compte_local (locataire_id, utilisateur_id)` |

### `identite.membre_groupe_provisionne`

- Créée par le changeset `vinafood:identite:vf26-provisionnement-scim`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `groupe_id` | UUID | oui |  |
| `utilisateur_id` | UUID | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `membre_groupe_provisionne_pk` | clé primaire | `PRIMARY KEY (locataire_id, groupe_id, utilisateur_id)` |
| `membre_groupe_provisionne_groupe_fk` | clé étrangère | `FOREIGN KEY (locataire_id, groupe_id) REFERENCES identite.groupe_provisionne (locataire_id, id) ON DELETE CASCADE` |
| `membre_groupe_provisionne_compte_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.compte_provisionne (locataire_id, utilisateur_id)` |

Index : `membre_groupe_provisionne_utilisateur_ix` (locataire_id, utilisateur_id)

### `identite.parametres_annuaire`

- Créée par le changeset `vinafood:identite:007-annuaire-second-facteur` — ADR 0045, EF-30, EF-31, EF-33
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `est_actif` | BOOLEAN | oui | false |
| `url` | VARCHAR(300) | non |  |
| `base_recherche` | VARCHAR(500) | non |  |
| `attribut_identifiant` | VARCHAR(64) | non |  |
| `base_groupes` | VARCHAR(500) | non |  |
| `compte_service` | VARCHAR(500) | non |  |
| `certificat_autorite` | TEXT | non |  |
| `version` | INTEGER | oui | 0 |
| `modifie_par` | VARCHAR(255) | non |  |
| `modifie_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_annuaire_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_annuaire_ldaps_ck` | vérification | `CHECK (url IS NULL OR url LIKE 'ldaps://%')` |
| `parametres_annuaire_certificat_ck` | vérification | `CHECK (certificat_autorite IS NULL OR length(certificat_autorite) <= 65536)` |
| `parametres_annuaire_complet_ck` | vérification | `CHECK (NOT est_actif OR (url IS NOT NULL AND base_recherche IS NOT NULL AND attribut_identifiant IS NOT NULL AND base_groupes IS NOT NULL AND compte_service IS NOT NULL AND certificat_autorite IS NOT NULL))` |
| `parametres_annuaire_version_ck` | vérification | `CHECK (version >= 0)` |

### `identite.parametres_connexion_locale`

- Créée par le changeset `vinafood:identite:005-connexion-locale` — ADR 0039, EF-30, EF-32
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `est_active` | BOOLEAN | oui |  |
| `essais_maximum` | INTEGER | oui |  |
| `verrouillage_minutes` | INTEGER | oui |  |
| `validite_lien_minutes` | INTEGER | oui |  |
| `longueur_minimale` | INTEGER | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_connexion_locale_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_connexion_locale_essais_ck` | vérification | `CHECK (essais_maximum BETWEEN 3 AND 10)` |
| `parametres_connexion_locale_verrouillage_ck` | vérification | `CHECK (verrouillage_minutes BETWEEN 1 AND 1440)` |
| `parametres_connexion_locale_lien_ck` | vérification | `CHECK (validite_lien_minutes BETWEEN 5 AND 60)` |
| `parametres_connexion_locale_longueur_ck` | vérification | `CHECK (longueur_minimale BETWEEN 8 AND 64)` |

### `identite.parametres_session`

- Créée par le changeset `vinafood:identite:004-parametres-session`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `inactivite_minutes` | INTEGER | oui |  |
| `duree_absolue_minutes` | INTEGER | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `parametres_session_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `parametres_session_inactivite_ck` | vérification | `CHECK (inactivite_minutes BETWEEN 5 AND 480)` |
| `parametres_session_duree_absolue_ck` | vérification | `CHECK (duree_absolue_minutes IS NULL OR duree_absolue_minutes BETWEEN 60 AND 1440)` |

### `identite.permission_role`

- Créée par le changeset `vinafood:identite:001-acces` — ADR 0007, ADR 0009
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `role_id` | UUID | oui |  |
| `permission` | VARCHAR(80) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `permission_role_pk` | clé primaire | `PRIMARY KEY (locataire_id, role_id, permission)` |
| `permission_role_role_fk` | clé étrangère | `FOREIGN KEY (locataire_id, role_id) REFERENCES identite.role (locataire_id, id)` |
| `permission_role_hors_plateforme_ck` | vérification | `CHECK (permission NOT LIKE 'plateforme.%')` |

### `identite.plage_reseau_interne`

- Créée par le changeset `vinafood:identite:007-annuaire-second-facteur` — ADR 0045, EF-30, EF-31, EF-33
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `plage` | VARCHAR(50) | oui |  |
| `libelle` | VARCHAR(100) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `plage_reseau_interne_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `plage_reseau_interne_uk` | unicité | `UNIQUE (locataire_id, plage)` |

### `identite.protection_administration`

Protection de l'administration : second facteur exigé pour les permissions « administrer », preuve attendue du fournisseur.

- Créée par le changeset `vinafood:identite:vf26-provisionnement-scim`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `second_facteur_exige` | BOOLEAN | oui |  |
| `preuve` | VARCHAR(64) | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `protection_administration_pk` | clé primaire | `PRIMARY KEY (locataire_id)` |
| `protection_administration_preuve_ck` | vérification | `CHECK (preuve ~ '^[A-Za-z0-9._:-]{1,64}$')` |

Opérations d'API qui la nomment : `GET /api/v1/acces/protection-administration` ; `PUT /api/v1/acces/protection-administration`

### `identite.role`

- Créée par le changeset `vinafood:identite:001-acces` — ADR 0007, ADR 0009
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `code` | VARCHAR(40) | oui |  |
| `nom` | VARCHAR(100) | oui |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `role_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `role_code_uk` | unicité | `UNIQUE (locataire_id, code)` |

Opérations d'API qui la nomment : `PUT /api/v1/acces/groupes-provisionnes/{id}/roles` ; `GET /api/v1/acces/roles` ; `POST /api/v1/acces/roles`

### `identite.role_groupe_provisionne`

- Créée par le changeset `vinafood:identite:vf26-provisionnement-scim`
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `groupe_id` | UUID | oui |  |
| `role_id` | UUID | oui |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `role_groupe_provisionne_pk` | clé primaire | `PRIMARY KEY (locataire_id, groupe_id, role_id)` |
| `role_groupe_provisionne_groupe_fk` | clé étrangère | `FOREIGN KEY (locataire_id, groupe_id) REFERENCES identite.groupe_provisionne (locataire_id, id) ON DELETE CASCADE` |
| `role_groupe_provisionne_role_fk` | clé étrangère | `FOREIGN KEY (locataire_id, role_id) REFERENCES identite.role (locataire_id, id)` |

### `identite.second_facteur`

- Créée par le changeset `vinafood:identite:007-annuaire-second-facteur` — ADR 0045, EF-30, EF-31, EF-33
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : DELETE, INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `utilisateur_id` | UUID | oui |  |
| `secret_chiffre` | TEXT | oui |  |
| `est_actif` | BOOLEAN | oui | false |
| `dernier_pas` | BIGINT | oui | 0 |
| `echecs_consecutifs` | INTEGER | oui | 0 |
| `essai_permis_le` | TIMESTAMPTZ | non |  |
| `active_le` | TIMESTAMPTZ | non |  |

| Contrainte | Nature | Définition |
|---|---|---|
| `second_facteur_pk` | clé primaire | `PRIMARY KEY (locataire_id, utilisateur_id)` |
| `second_facteur_utilisateur_fk` | clé étrangère | `FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.utilisateur (locataire_id, id)` |
| `second_facteur_compteurs_ck` | vérification | `CHECK (dernier_pas >= 0 AND echecs_consecutifs >= 0)` |

Opérations d'API qui la nomment : `DELETE /api/v1/acces/utilisateurs/{id}/second-facteur` ; `GET /api/v1/connexion/second-facteur` ; `POST /api/v1/connexion/second-facteur` ; `POST /api/v1/connexion/second-facteur/enrolement` ; `POST /api/v1/connexion/second-facteur/enrolement/confirmation`

### `identite.utilisateur`

- Créée par le changeset `vinafood:identite:001-acces` — ADR 0007, ADR 0009
- Sécurité au niveau des lignes : activée et **forcée**
  - politique `isolation_locataire` : lecture `(locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)`, écriture sous la même condition
- Droits du rôle applicatif : INSERT, SELECT, UPDATE

| Colonne | Type | Obligatoire | Défaut |
|---|---|---|---|
| `locataire_id` | UUID | oui |  |
| `id` | UUID | oui |  |
| `sujet` | VARCHAR(200) | oui |  |
| `nom_affiche` | VARCHAR(150) | oui |  |
| `est_actif` | BOOLEAN | oui |  |
| `cree_le` | TIMESTAMPTZ | oui | now() |

| Contrainte | Nature | Définition |
|---|---|---|
| `utilisateur_pk` | clé primaire | `PRIMARY KEY (locataire_id, id)` |
| `utilisateur_sujet_uk` | unicité | `UNIQUE (locataire_id, sujet)` |

Opérations d'API qui la nomment : `GET /api/v1/acces/utilisateurs` ; `POST /api/v1/acces/utilisateurs` ; `GET /api/v1/acces/utilisateurs/{id}/attributions` ; `POST /api/v1/acces/utilisateurs/{id}/attributions` ; `POST /api/v1/acces/utilisateurs/{id}/attributions/{attributionId}/retrait` ; `POST /api/v1/acces/utilisateurs/{id}/compte-local` ; `POST /api/v1/acces/utilisateurs/{id}/desactivation` ; `GET /api/v1/acces/utilisateurs/{id}/identites` ; `POST /api/v1/acces/utilisateurs/{id}/identites` ; `POST /api/v1/acces/utilisateurs/{id}/identites/{identiteId}/retrait` ; `POST /api/v1/acces/utilisateurs/{id}/invitation` ; `DELETE /api/v1/acces/utilisateurs/{id}/organisation` ; `GET /api/v1/acces/utilisateurs/{id}/organisation` ; `PUT /api/v1/acces/utilisateurs/{id}/organisation` ; `POST /api/v1/acces/utilisateurs/{id}/reactivation` ; `DELETE /api/v1/acces/utilisateurs/{id}/second-facteur`

## Opérations d'API du module

| Méthode | Chemin | Opération |
|---|---|---|
| GET | `/api/v1/acces/annuaire` | `lireParametresAnnuaire` |
| PUT | `/api/v1/acces/annuaire` | `configurerAnnuaire` |
| GET | `/api/v1/acces/annuaire/groupes` | `lister_21` |
| POST | `/api/v1/acces/annuaire/groupes` | `ajouter_1` |
| DELETE | `/api/v1/acces/annuaire/groupes/{id}` | `retirer_6` |
| GET | `/api/v1/acces/connexion-locale` | `lire_11` |
| POST | `/api/v1/acces/connexion-locale` | `definir_10` |
| GET | `/api/v1/acces/groupes-provisionnes` | `lister_33` |
| PUT | `/api/v1/acces/groupes-provisionnes/{id}/roles` | `lierRoles` |
| GET | `/api/v1/acces/journal-acces` | `lister_32` |
| GET | `/api/v1/acces/permissions` | `permissions` |
| GET | `/api/v1/acces/protection-administration` | `lire` |
| PUT | `/api/v1/acces/protection-administration` | `definir` |
| GET | `/api/v1/acces/reseaux-internes` | `lister_20` |
| POST | `/api/v1/acces/reseaux-internes` | `ajouter` |
| DELETE | `/api/v1/acces/reseaux-internes/{id}` | `retirer_5` |
| GET | `/api/v1/acces/roles` | `roles` |
| POST | `/api/v1/acces/roles` | `creer_13` |
| GET | `/api/v1/acces/scim` | `lire_19` |
| DELETE | `/api/v1/acces/scim/jeton` | `revoquer` |
| POST | `/api/v1/acces/scim/jeton` | `emettre` |
| GET | `/api/v1/acces/session` | `lire_10` |
| POST | `/api/v1/acces/session` | `definir_9` |
| GET | `/api/v1/acces/utilisateurs` | `lister_17` |
| POST | `/api/v1/acces/utilisateurs` | `inscrire_1` |
| GET | `/api/v1/acces/utilisateurs/{id}/attributions` | `lister_19` |
| POST | `/api/v1/acces/utilisateurs/{id}/attributions` | `attribuer_1` |
| POST | `/api/v1/acces/utilisateurs/{id}/attributions/{attributionId}/retrait` | `retirer_2` |
| POST | `/api/v1/acces/utilisateurs/{id}/compte-local` | `ouvrirCompte` |
| POST | `/api/v1/acces/utilisateurs/{id}/desactivation` | `desactiver_1` |
| GET | `/api/v1/acces/utilisateurs/{id}/identites` | `lister_18` |
| POST | `/api/v1/acces/utilisateurs/{id}/identites` | `rattacher` |
| POST | `/api/v1/acces/utilisateurs/{id}/identites/{identiteId}/retrait` | `detacher` |
| POST | `/api/v1/acces/utilisateurs/{id}/invitation` | `inviter` |
| DELETE | `/api/v1/acces/utilisateurs/{id}/organisation` | `retirerOrganisation` |
| GET | `/api/v1/acces/utilisateurs/{id}/organisation` | `lireOrganisation` |
| PUT | `/api/v1/acces/utilisateurs/{id}/organisation` | `definirOrganisation` |
| POST | `/api/v1/acces/utilisateurs/{id}/reactivation` | `reactiver_1` |
| DELETE | `/api/v1/acces/utilisateurs/{id}/second-facteur` | `reinitialiser` |
| POST | `/api/v1/connexion/annuaire/sessions` | `ouvrir_2` |
| GET | `/api/v1/connexion/compte` | `compte` |
| POST | `/api/v1/connexion/invitation` | `accepter` |
| POST | `/api/v1/connexion/locale/deconnexion` | `deconnecter` |
| POST | `/api/v1/connexion/locale/mot-de-passe` | `definir_6` |
| GET | `/api/v1/connexion/locale/politique` | `politique` |
| POST | `/api/v1/connexion/locale/reinitialisations` | `demander_2` |
| POST | `/api/v1/connexion/locale/renouvellement` | `renouveler` |
| POST | `/api/v1/connexion/locale/sessions` | `ouvrir_1` |
| GET | `/api/v1/connexion/modes` | `modes` |
| GET | `/api/v1/connexion/second-facteur` | `etat` |
| POST | `/api/v1/connexion/second-facteur` | `verifier` |
| POST | `/api/v1/connexion/second-facteur/enrolement` | `demarrer` |
| POST | `/api/v1/connexion/second-facteur/enrolement/confirmation` | `confirmer` |
| GET | `/api/v1/connexion/session` | `lire_16` |
| GET | `/api/v1/developpement/profils` | `profils` |
| POST | `/api/v1/developpement/sessions` | `ouvrir` |
| GET | `/scim/v2/Groups` | `lister_1` |
| POST | `/scim/v2/Groups` | `creer_1` |
| DELETE | `/scim/v2/Groups/{id}` | `retirer_4` |
| GET | `/scim/v2/Groups/{id}` | `lire_13` |
| PATCH | `/scim/v2/Groups/{id}` | `modifier_4` |
| GET | `/scim/v2/ServiceProviderConfig` | `capacites` |
| GET | `/scim/v2/Users` | `lister` |
| POST | `/scim/v2/Users` | `creer` |
| DELETE | `/scim/v2/Users/{id}` | `retirer_3` |
| GET | `/scim/v2/Users/{id}` | `lire_12` |
| PATCH | `/scim/v2/Users/{id}` | `modifier_3` |
