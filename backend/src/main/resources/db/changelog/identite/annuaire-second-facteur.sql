--liquibase formatted sql

--changeset vinafood:identite:007-annuaire-second-facteur
-- VM-06 (EF-30, EF-31, EF-33, ADR 0045) : annuaire Active Directory joint en LDAPS (URL ldaps:// seulement ; secret du compte de
-- service au coffre, jamais ici), correspondance groupe → rôle, plages réseau internes, second facteur TOTP (secret chiffré
-- AES-GCM, codes de secours et défis conservés par leur empreinte SHA-256), journal des accès en ajout seul.
CREATE TABLE identite.parametres_annuaire (
    locataire_id         UUID         NOT NULL,
    est_actif            BOOLEAN      NOT NULL DEFAULT false,
    url                  VARCHAR(300),
    base_recherche       VARCHAR(500),
    attribut_identifiant VARCHAR(64),
    base_groupes         VARCHAR(500),
    compte_service       VARCHAR(500),
    certificat_autorite  TEXT,
    version              INTEGER      NOT NULL DEFAULT 0,
    modifie_par          VARCHAR(255),
    modifie_le           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT parametres_annuaire_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_annuaire_ldaps_ck CHECK (url IS NULL OR url LIKE 'ldaps://%'),
    CONSTRAINT parametres_annuaire_certificat_ck CHECK (certificat_autorite IS NULL OR length(certificat_autorite) <= 65536),
    CONSTRAINT parametres_annuaire_complet_ck CHECK (NOT est_actif OR (url IS NOT NULL AND base_recherche IS NOT NULL
        AND attribut_identifiant IS NOT NULL AND base_groupes IS NOT NULL AND compte_service IS NOT NULL
        AND certificat_autorite IS NOT NULL)),
    CONSTRAINT parametres_annuaire_version_ck CHECK (version >= 0)
);
CREATE TABLE identite.correspondance_groupe (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    groupe       VARCHAR(500) NOT NULL,
    role_id      UUID         NOT NULL,
    CONSTRAINT correspondance_groupe_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT correspondance_groupe_uk UNIQUE (locataire_id, groupe, role_id),
    CONSTRAINT correspondance_groupe_role_fk FOREIGN KEY (locataire_id, role_id) REFERENCES identite.role (locataire_id, id)
);
CREATE TABLE identite.plage_reseau_interne (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    plage        VARCHAR(50)  NOT NULL,
    libelle      VARCHAR(100) NOT NULL,
    CONSTRAINT plage_reseau_interne_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT plage_reseau_interne_uk UNIQUE (locataire_id, plage)
);
CREATE TABLE identite.compte_annuaire (
    locataire_id          UUID        NOT NULL,
    utilisateur_id        UUID        NOT NULL,
    generation            INTEGER     NOT NULL DEFAULT 0,
    echecs_consecutifs    INTEGER     NOT NULL DEFAULT 0,
    essai_permis_le       TIMESTAMPTZ,
    derniere_connexion_le TIMESTAMPTZ,
    CONSTRAINT compte_annuaire_pk PRIMARY KEY (locataire_id, utilisateur_id),
    CONSTRAINT compte_annuaire_utilisateur_fk FOREIGN KEY (locataire_id, utilisateur_id)
        REFERENCES identite.utilisateur (locataire_id, id),
    CONSTRAINT compte_annuaire_compteurs_ck CHECK (generation >= 0 AND echecs_consecutifs >= 0)
);
CREATE TABLE identite.second_facteur (
    locataire_id       UUID        NOT NULL,
    utilisateur_id     UUID        NOT NULL,
    secret_chiffre     TEXT        NOT NULL,
    est_actif          BOOLEAN     NOT NULL DEFAULT false,
    dernier_pas        BIGINT      NOT NULL DEFAULT 0,
    echecs_consecutifs INTEGER     NOT NULL DEFAULT 0,
    essai_permis_le    TIMESTAMPTZ,
    active_le          TIMESTAMPTZ,
    CONSTRAINT second_facteur_pk PRIMARY KEY (locataire_id, utilisateur_id),
    CONSTRAINT second_facteur_utilisateur_fk FOREIGN KEY (locataire_id, utilisateur_id)
        REFERENCES identite.utilisateur (locataire_id, id),
    CONSTRAINT second_facteur_compteurs_ck CHECK (dernier_pas >= 0 AND echecs_consecutifs >= 0)
);
CREATE TABLE identite.code_secours (
    locataire_id   UUID     NOT NULL,
    empreinte      CHAR(64) NOT NULL,
    utilisateur_id UUID     NOT NULL,
    CONSTRAINT code_secours_pk PRIMARY KEY (locataire_id, empreinte),
    CONSTRAINT code_secours_facteur_fk FOREIGN KEY (locataire_id, utilisateur_id)
        REFERENCES identite.second_facteur (locataire_id, utilisateur_id) ON DELETE CASCADE
);
CREATE INDEX code_secours_utilisateur_ix ON identite.code_secours (locataire_id, utilisateur_id);
CREATE TABLE identite.defi_second_facteur (
    locataire_id   UUID        NOT NULL,
    empreinte      CHAR(64)    NOT NULL,
    utilisateur_id UUID        NOT NULL,
    methode        VARCHAR(20) NOT NULL,
    generation     INTEGER     NOT NULL,
    expire_le      TIMESTAMPTZ NOT NULL,
    essais         INTEGER     NOT NULL DEFAULT 0,
    CONSTRAINT defi_second_facteur_pk PRIMARY KEY (locataire_id, empreinte),
    CONSTRAINT defi_second_facteur_utilisateur_fk FOREIGN KEY (locataire_id, utilisateur_id)
        REFERENCES identite.utilisateur (locataire_id, id),
    CONSTRAINT defi_second_facteur_methode_ck CHECK (methode IN ('locale', 'annuaire')),
    CONSTRAINT defi_second_facteur_essais_ck CHECK (essais BETWEEN 0 AND 5)
);
CREATE TABLE identite.journal_acces (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    horodatage   TIMESTAMPTZ  NOT NULL,
    nature       VARCHAR(40)  NOT NULL,
    sujet        VARCHAR(200),
    methode      VARCHAR(20),
    origine      VARCHAR(45),
    detail       VARCHAR(500),
    CONSTRAINT journal_acces_pk PRIMARY KEY (locataire_id, id)
);
CREATE INDEX journal_acces_horodatage_ix ON identite.journal_acces (locataire_id, horodatage DESC);
-- Attributions données par l'annuaire (EF-31) : remplacées à chaque connexion ; les attributions manuelles ne sont jamais touchées.
ALTER TABLE identite.attribution ADD COLUMN source VARCHAR(20) NOT NULL DEFAULT 'manuelle';
ALTER TABLE identite.attribution ADD CONSTRAINT attribution_source_ck CHECK (source IN ('manuelle', 'annuaire'));
ALTER TABLE identite.parametres_annuaire ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.parametres_annuaire FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.parametres_annuaire
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.correspondance_groupe ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.correspondance_groupe FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.correspondance_groupe
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.plage_reseau_interne ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.plage_reseau_interne FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.plage_reseau_interne
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.compte_annuaire ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.compte_annuaire FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.compte_annuaire
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.second_facteur ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.second_facteur FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.second_facteur
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.code_secours ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.code_secours FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.code_secours
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.defi_second_facteur ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.defi_second_facteur FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.defi_second_facteur
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.journal_acces ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.journal_acces FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.journal_acces
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON identite.parametres_annuaire, identite.compte_annuaire TO ${role_application};
GRANT SELECT, INSERT, UPDATE, DELETE ON identite.second_facteur, identite.defi_second_facteur TO ${role_application};
GRANT SELECT, INSERT, DELETE ON identite.correspondance_groupe, identite.plage_reseau_interne, identite.code_secours
    TO ${role_application};
-- Journal des accès : ajout seul (aucune modification ni suppression par l'application).
GRANT SELECT, INSERT ON identite.journal_acces TO ${role_application};
--rollback ALTER TABLE identite.attribution DROP COLUMN source;
--rollback DROP TABLE identite.journal_acces;
--rollback DROP TABLE identite.defi_second_facteur;
--rollback DROP TABLE identite.code_secours;
--rollback DROP TABLE identite.second_facteur;
--rollback DROP TABLE identite.compte_annuaire;
--rollback DROP TABLE identite.plage_reseau_interne;
--rollback DROP TABLE identite.correspondance_groupe;
--rollback DROP TABLE identite.parametres_annuaire;

--changeset vinafood:identite:demo-029-annuaire-second-facteur context:demo
-- Démonstration : plages internes de la machine locale et des réseaux privés (conteneurs) pour le tenant FICTIF de démonstration —
-- le second facteur n'y est donc pas exigé —, annuaire de démonstration INACTIF (à activer depuis l'écran d'administration).
-- Contexte demo seulement ; aucune donnée client.
INSERT INTO identite.plage_reseau_interne (locataire_id, id, plage, libelle) VALUES
    ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('demo-plage-127')::uuid, '127.0.0.0/8', 'Machine locale'),
    ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('demo-plage-v6')::uuid, '::1/128', 'Machine locale (IPv6)'),
    ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('demo-plage-10')::uuid, '10.0.0.0/8', 'Réseau privé 10'),
    ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('demo-plage-172')::uuid, '172.16.0.0/12', 'Réseau des conteneurs'),
    ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('demo-plage-192')::uuid, '192.168.0.0/16', 'Réseau privé 192.168');
INSERT INTO identite.parametres_annuaire (locataire_id, est_actif) VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', false);
--rollback DELETE FROM identite.parametres_annuaire WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM identite.plage_reseau_interne WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
