--liquibase formatted sql

--changeset vinafood:portabilite:001-registre-des-exports
-- MT-09 a : demandes d'export complet consignées avant la divulgation (acteur, motif, moment), en ajout seul (ADR 0016).
CREATE SCHEMA IF NOT EXISTS portabilite;
CREATE TABLE portabilite.export (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    acteur       VARCHAR(255) NOT NULL,
    motif        VARCHAR(500) NOT NULL,
    demandee_le  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT export_pk PRIMARY KEY (locataire_id, id)
);
CREATE INDEX export_recents_ix ON portabilite.export (locataire_id, demandee_le DESC);
ALTER TABLE portabilite.export ENABLE ROW LEVEL SECURITY;
ALTER TABLE portabilite.export FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON portabilite.export
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA portabilite TO ${role_application};
GRANT SELECT, INSERT ON portabilite.export TO ${role_application};
--rollback DROP TABLE portabilite.export;
--rollback DROP SCHEMA portabilite;
