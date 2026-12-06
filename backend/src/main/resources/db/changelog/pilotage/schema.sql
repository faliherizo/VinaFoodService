--liquibase formatted sql

--changeset vinafood:pilotage:001-alertes
-- VF-14 (EF-47 ; ADR 0149, ADR 0150) : alertes métier calculées à la lecture. Le module pilotage ne garde que la configuration du
-- tenant et les accusés : les paramètres des alertes (versionnés, ADR 0040 : une ligne par tenant, ses réglages par type et ses
-- niveaux critiques par denrée, pour un site ou pour tous) et les accusés (vue, traitée avec un motif), en AJOUT SEUL (SELECT,
-- INSERT). Denrées et sites : références logiques vers catalogue et organisation, sans clé étrangère entre modules.
CREATE SCHEMA IF NOT EXISTS pilotage;
CREATE TABLE pilotage.parametres_alertes (
    locataire_id UUID         NOT NULL,
    version      BIGINT       NOT NULL,
    modifie_par  VARCHAR(255) NOT NULL,
    modifie_le   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_alertes_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_alertes_version_ck CHECK (version >= 1)
);
CREATE TABLE pilotage.reglage_alerte (
    locataire_id UUID        NOT NULL,
    type         VARCHAR(30) NOT NULL,
    actif        BOOLEAN     NOT NULL,
    seuil        INTEGER     NOT NULL,
    CONSTRAINT reglage_alerte_pk PRIMARY KEY (locataire_id, type),
    CONSTRAINT reglage_alerte_parametres_fk FOREIGN KEY (locataire_id) REFERENCES pilotage.parametres_alertes (locataire_id),
    CONSTRAINT reglage_alerte_seuil_ck CHECK (seuil BETWEEN 0 AND 10000)
);
CREATE TABLE pilotage.niveau_critique (
    locataire_id UUID           NOT NULL,
    id           UUID           NOT NULL,
    denree_id    UUID           NOT NULL,
    site_id      UUID,
    quantite     NUMERIC(14, 3) NOT NULL,
    CONSTRAINT niveau_critique_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT niveau_critique_parametres_fk FOREIGN KEY (locataire_id) REFERENCES pilotage.parametres_alertes (locataire_id),
    CONSTRAINT niveau_critique_quantite_ck CHECK (quantite BETWEEN 0 AND 1000000)
);
-- Un seul niveau par denrée et par site ; celui de tous les sites (site absent) est unique lui aussi.
CREATE UNIQUE INDEX niveau_critique_denree_site_uk ON pilotage.niveau_critique
    (locataire_id, denree_id, COALESCE(site_id, '00000000-0000-0000-0000-000000000000'::uuid));
CREATE TABLE pilotage.accuse_alerte (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    cle          VARCHAR(300) NOT NULL,
    site_id      UUID         NOT NULL,
    etat         VARCHAR(20)  NOT NULL,
    motif        VARCHAR(500),
    accuse_par   VARCHAR(255) NOT NULL,
    accuse_le    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT accuse_alerte_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT accuse_alerte_etat_ck CHECK (etat IN ('VUE', 'TRAITEE')),
    CONSTRAINT accuse_alerte_motif_ck CHECK (etat <> 'TRAITEE' OR motif IS NOT NULL)
);
CREATE INDEX accuse_alerte_cle_ix ON pilotage.accuse_alerte (locataire_id, cle, accuse_le DESC, id);
ALTER TABLE pilotage.parametres_alertes ENABLE ROW LEVEL SECURITY;
ALTER TABLE pilotage.parametres_alertes FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pilotage.parametres_alertes
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE pilotage.reglage_alerte ENABLE ROW LEVEL SECURITY;
ALTER TABLE pilotage.reglage_alerte FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pilotage.reglage_alerte
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE pilotage.niveau_critique ENABLE ROW LEVEL SECURITY;
ALTER TABLE pilotage.niveau_critique FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pilotage.niveau_critique
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE pilotage.accuse_alerte ENABLE ROW LEVEL SECURITY;
ALTER TABLE pilotage.accuse_alerte FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pilotage.accuse_alerte
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA pilotage TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON pilotage.parametres_alertes TO ${role_application};
GRANT SELECT, INSERT, DELETE ON pilotage.reglage_alerte, pilotage.niveau_critique TO ${role_application};
GRANT SELECT, INSERT ON pilotage.accuse_alerte TO ${role_application};
--rollback DROP TABLE pilotage.accuse_alerte, pilotage.niveau_critique, pilotage.reglage_alerte, pilotage.parametres_alertes; DROP SCHEMA IF EXISTS pilotage;
