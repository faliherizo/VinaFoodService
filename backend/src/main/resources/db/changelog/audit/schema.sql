--liquibase formatted sql

--changeset vinafood:audit:001-consultation-sensible
-- Journal de consultation (preuve, Contrat 10.15.04) : ajout seul. Ne contient jamais la valeur consultée.
CREATE SCHEMA IF NOT EXISTS audit;
CREATE TABLE audit.consultation_sensible (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    acteur       VARCHAR(255) NOT NULL,
    nature       VARCHAR(40)  NOT NULL,
    patient_id   UUID         NOT NULL,
    element_id   UUID         NOT NULL,
    motif        VARCHAR(500),
    horodatage   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT consultation_sensible_pk PRIMARY KEY (locataire_id, id)
);
-- Consultations d'un patient et d'un acteur, par ordre chronologique (vérification, enquête d'incident).
CREATE INDEX consultation_sensible_patient_idx ON audit.consultation_sensible (locataire_id, patient_id, horodatage);
CREATE INDEX consultation_sensible_acteur_idx ON audit.consultation_sensible (locataire_id, acteur, horodatage);
--rollback DROP TABLE audit.consultation_sensible;
--rollback DROP SCHEMA audit;

--changeset vinafood:audit:002-isolation-locataire
ALTER TABLE audit.consultation_sensible ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit.consultation_sensible FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON audit.consultation_sensible
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
--rollback DROP POLICY isolation_locataire ON audit.consultation_sensible;

--changeset vinafood:audit:003-droits-application
-- Ajout seul : ni UPDATE ni DELETE pour le rôle applicatif (inaltérabilité de la preuve).
GRANT USAGE ON SCHEMA audit TO ${role_application};
GRANT SELECT, INSERT ON audit.consultation_sensible TO ${role_application};
--rollback REVOKE ALL ON audit.consultation_sensible FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA audit FROM ${role_application};

--changeset vinafood:audit:004-journal-configuration
-- MT-05 : journal de configuration en ajout seul, chaîné par empreinte SHA-256 par tenant (ADR 0013). La tête de chaîne est
-- verrouillée le temps d'écrire une entrée (rangs sans trou) ; seule la chaîne fait foi.
CREATE TABLE audit.tete_journal_configuration (
    locataire_id UUID        NOT NULL,
    rang         BIGINT      NOT NULL,
    empreinte    VARCHAR(64) NOT NULL,
    CONSTRAINT tete_journal_configuration_pk PRIMARY KEY (locataire_id)
);
CREATE TABLE audit.entree_journal_configuration (
    locataire_id         UUID         NOT NULL,
    rang                 BIGINT       NOT NULL,
    horodatage           TIMESTAMPTZ  NOT NULL,
    acteur               VARCHAR(255) NOT NULL,
    domaine              VARCHAR(120) NOT NULL,
    famille              VARCHAR(120) NOT NULL,
    objet                VARCHAR(100) NOT NULL,
    version              INTEGER      NOT NULL,
    contenu              JSONB        NOT NULL,
    empreinte_precedente VARCHAR(64)  NOT NULL,
    empreinte            VARCHAR(64)  NOT NULL,
    CONSTRAINT entree_journal_configuration_pk PRIMARY KEY (locataire_id, rang),
    CONSTRAINT entree_journal_configuration_version_uk UNIQUE (locataire_id, famille, objet, version)
);
CREATE INDEX entree_journal_configuration_horodatage_ix ON audit.entree_journal_configuration (locataire_id, horodatage);
CREATE INDEX entree_journal_configuration_acteur_ix ON audit.entree_journal_configuration (locataire_id, acteur, horodatage);
ALTER TABLE audit.tete_journal_configuration ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit.tete_journal_configuration FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON audit.tete_journal_configuration
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE audit.entree_journal_configuration ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit.entree_journal_configuration FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON audit.entree_journal_configuration
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON audit.tete_journal_configuration TO ${role_application};
GRANT SELECT, INSERT ON audit.entree_journal_configuration TO ${role_application};
--rollback DROP TABLE audit.entree_journal_configuration;
--rollback DROP TABLE audit.tete_journal_configuration;
