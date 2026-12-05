--liquibase formatted sql

--changeset vinafood:cout:001-bornes-intervalle
-- VF-06 (EF-12, ADR 0116) : bornes du coût par portion de chaque type de plat borné du tenant (référence logique vers la valeur du
-- catalogue désigné recette.types-plat). Le coût de revient n'est jamais enregistré : il est calculé à la lecture. Les bornes
-- s'écrivent par insertion puis par mise à jour conditionnelle sur la version lue (ADR 0040) ; elles ne se suppriment pas.
CREATE SCHEMA IF NOT EXISTS cout;
CREATE TABLE cout.bornes_intervalle (
    locataire_id UUID          NOT NULL,
    type_plat_id UUID          NOT NULL,
    borne_basse  NUMERIC(7, 2) NOT NULL,
    borne_haute  NUMERIC(7, 2) NOT NULL,
    version      BIGINT        NOT NULL,
    modifie_par  VARCHAR(255)  NOT NULL,
    modifie_le   TIMESTAMPTZ   NOT NULL,
    CONSTRAINT bornes_intervalle_pk PRIMARY KEY (locataire_id, type_plat_id),
    CONSTRAINT bornes_intervalle_ordre_ck CHECK (borne_basse > 0 AND borne_basse < borne_haute AND borne_haute <= 10000),
    CONSTRAINT bornes_intervalle_version_ck CHECK (version >= 1)
);
ALTER TABLE cout.bornes_intervalle ENABLE ROW LEVEL SECURITY;
ALTER TABLE cout.bornes_intervalle FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON cout.bornes_intervalle
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA cout TO ${role_application};
GRANT SELECT, INSERT ON cout.bornes_intervalle TO ${role_application};
GRANT UPDATE (borne_basse, borne_haute, version, modifie_par, modifie_le) ON cout.bornes_intervalle TO ${role_application};
--rollback DROP SCHEMA cout CASCADE;
