--liquibase formatted sql

--changeset vinafood:integration:vf47-profil-odata
-- VF-47 (ADR 0175) : profil OData du connecteur comptable du tenant — noms distants des collections et des champs logiques, champ du
-- filtre incrémental, envoi du secret au point de jeton. Sans ligne, le profil par défaut (hypothèses H1 à H6 de VF-27) s'applique.
-- Les noms sont des identifiants OData simples, contrôlés aussi en base.
CREATE TABLE integration.profil_odata (
    locataire_id       UUID         NOT NULL,
    collections        TEXT         NOT NULL,
    champs             TEXT         NOT NULL,
    filtre_incremental VARCHAR(128) NOT NULL,
    envoi_secret       VARCHAR(5)   NOT NULL,
    version            BIGINT       NOT NULL,
    modifie_par        VARCHAR(255) NOT NULL,
    modifie_le         TIMESTAMPTZ  NOT NULL,
    CONSTRAINT profil_odata_pk PRIMARY KEY (locataire_id),
    CONSTRAINT profil_odata_noms_ck CHECK (collections ~ '^[A-Z_]+=[A-Za-z_][A-Za-z0-9_]{0,127}(,[A-Z_]+=[A-Za-z_][A-Za-z0-9_]{0,127})*$'
        AND champs ~ '^[A-Z_]+=[A-Za-z_][A-Za-z0-9_]{0,127}(,[A-Z_]+=[A-Za-z_][A-Za-z0-9_]{0,127})*$'),
    CONSTRAINT profil_odata_filtre_ck CHECK (filtre_incremental ~ '^[A-Za-z_][A-Za-z0-9_]{0,127}$'),
    CONSTRAINT profil_odata_envoi_ck CHECK (envoi_secret IN ('BASIC', 'CORPS')),
    CONSTRAINT profil_odata_version_ck CHECK (version > 0)
);
ALTER TABLE integration.profil_odata ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.profil_odata FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.profil_odata
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON integration.profil_odata TO ${role_application};
GRANT UPDATE (collections, champs, filtre_incremental, envoi_secret, version, modifie_par, modifie_le)
    ON integration.profil_odata TO ${role_application};
--rollback DROP TABLE integration.profil_odata;
