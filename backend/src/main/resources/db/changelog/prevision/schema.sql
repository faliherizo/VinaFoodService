--liquibase formatted sql

--changeset vinafood:prevision:001-contingents-cedules
-- VF-07a (EF-17) : contingents de travailleurs du tenant et leurs cédules par site (jours présents, jours absents, première
-- arrivée). Une cédule ne se modifie pas : une cédule postérieure la remplace (aucun UPDATE ni DELETE accordé). Le site est une
-- référence logique vers organisation, sans clé étrangère entre modules.
CREATE SCHEMA IF NOT EXISTS prevision;
CREATE TABLE prevision.contingent (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    nom          VARCHAR(150) NOT NULL,
    effectif     INTEGER      NOT NULL,
    cree_le      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT contingent_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT contingent_nom_uk UNIQUE (locataire_id, nom),
    CONSTRAINT contingent_effectif_ck CHECK (effectif BETWEEN 1 AND 100000)
);
CREATE TABLE prevision.cedule (
    locataire_id     UUID        NOT NULL,
    id               UUID        NOT NULL,
    contingent_id    UUID        NOT NULL,
    site_id          UUID        NOT NULL,
    jours_presents   INTEGER     NOT NULL,
    jours_absents    INTEGER     NOT NULL,
    premiere_arrivee DATE        NOT NULL,
    cree_le          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT cedule_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT cedule_arrivee_uk UNIQUE (locataire_id, contingent_id, site_id, premiere_arrivee),
    CONSTRAINT cedule_contingent_fk FOREIGN KEY (locataire_id, contingent_id) REFERENCES prevision.contingent (locataire_id, id),
    CONSTRAINT cedule_presents_ck CHECK (jours_presents BETWEEN 1 AND 60),
    CONSTRAINT cedule_absents_ck CHECK (jours_absents BETWEEN 0 AND 60)
);
CREATE INDEX cedule_site_ix ON prevision.cedule (locataire_id, site_id, premiere_arrivee);
ALTER TABLE prevision.contingent ENABLE ROW LEVEL SECURITY;
ALTER TABLE prevision.contingent FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON prevision.contingent
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE prevision.cedule ENABLE ROW LEVEL SECURITY;
ALTER TABLE prevision.cedule FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON prevision.cedule
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA prevision TO ${role_application};
GRANT SELECT, INSERT ON prevision.contingent, prevision.cedule TO ${role_application};
--rollback DROP SCHEMA prevision CASCADE;
