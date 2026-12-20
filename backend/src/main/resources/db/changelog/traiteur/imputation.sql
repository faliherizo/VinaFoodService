--liquibase formatted sql

--changeset vinafood:traiteur:vf48-imputation-services-servis
-- VF-48 (EF-57, EF-51 ; ADR 0176) : coût de revient des services de traiteur servis et paramètres de leur imputation au budget du
-- site. Le coût est consigné une fois par demande (clé = demande, ajout seul) ; les forfaits par personne sont remplacés en bloc
-- avec les paramètres, sur la version lue. RLS forcée sur les trois tables.
CREATE TABLE traiteur.parametres_imputation (
    locataire_id UUID         NOT NULL,
    categorie    VARCHAR(12)  NOT NULL,
    version      BIGINT       NOT NULL,
    modifie_par  VARCHAR(200) NOT NULL,
    modifie_le   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_imputation_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_imputation_categorie_ck CHECK (categorie IN ('CONSOMMATION', 'ENGAGEMENT', 'AUCUNE')),
    CONSTRAINT parametres_imputation_version_ck CHECK (version >= 1)
);
CREATE TABLE traiteur.forfait_type (
    locataire_id         UUID          NOT NULL,
    id                   UUID          NOT NULL,
    type_traiteur_id     UUID          NOT NULL,
    montant_par_personne NUMERIC(6, 2) NOT NULL,
    CONSTRAINT forfait_type_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT forfait_type_type_uk UNIQUE (locataire_id, type_traiteur_id),
    CONSTRAINT forfait_type_parametres_fk FOREIGN KEY (locataire_id) REFERENCES traiteur.parametres_imputation (locataire_id),
    CONSTRAINT forfait_type_montant_ck CHECK (montant_par_personne BETWEEN 0 AND 1000)
);
CREATE TABLE traiteur.cout_service (
    locataire_id         UUID           NOT NULL,
    id                   UUID           NOT NULL,
    site_id              UUID           NOT NULL,
    valeur_sorties       NUMERIC(14, 2) NOT NULL,
    forfait_par_personne NUMERIC(6, 2)  NOT NULL,
    personnes            INTEGER        NOT NULL,
    montant              NUMERIC(14, 2) NOT NULL,
    categorie            VARCHAR(12)    NOT NULL,
    reference            VARCHAR(17)    NOT NULL,
    etabli_le            TIMESTAMPTZ    NOT NULL,
    -- Un service, une imputation : la clé est celle de la demande servie.
    CONSTRAINT cout_service_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT cout_service_demande_fk FOREIGN KEY (locataire_id, id) REFERENCES traiteur.demande (locataire_id, id),
    CONSTRAINT cout_service_categorie_ck CHECK (categorie IN ('CONSOMMATION', 'ENGAGEMENT', 'AUCUNE')),
    CONSTRAINT cout_service_montants_ck CHECK (valeur_sorties >= 0 AND forfait_par_personne BETWEEN 0 AND 1000
        AND montant = valeur_sorties + forfait_par_personne * personnes),
    CONSTRAINT cout_service_personnes_ck CHECK (personnes BETWEEN 1 AND 500)
);
ALTER TABLE traiteur.parametres_imputation ENABLE ROW LEVEL SECURITY;
ALTER TABLE traiteur.parametres_imputation FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON traiteur.parametres_imputation
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE traiteur.forfait_type ENABLE ROW LEVEL SECURITY;
ALTER TABLE traiteur.forfait_type FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON traiteur.forfait_type
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE traiteur.cout_service ENABLE ROW LEVEL SECURITY;
ALTER TABLE traiteur.cout_service FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON traiteur.cout_service
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON traiteur.parametres_imputation TO ${role_application};
GRANT SELECT, INSERT, DELETE ON traiteur.forfait_type TO ${role_application};
GRANT SELECT, INSERT ON traiteur.cout_service TO ${role_application};
--rollback DROP TABLE traiteur.cout_service;
--rollback DROP TABLE traiteur.forfait_type;
--rollback DROP TABLE traiteur.parametres_imputation;
