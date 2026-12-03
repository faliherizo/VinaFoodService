--liquibase formatted sql

--changeset vinafood:referentiel:001-type-identifiant
-- Types d'identifiant patient définis par chaque tenant (ADR 0006). Aucune valeur de référence n'est versionnée ici.
CREATE SCHEMA IF NOT EXISTS referentiel;
CREATE TABLE referentiel.type_identifiant (
    locataire_id             UUID         NOT NULL,
    id                       UUID         NOT NULL,
    code                     VARCHAR(30)  NOT NULL,
    libelles                 JSONB        NOT NULL,
    portee                   VARCHAR(20)  NOT NULL CONSTRAINT type_identifiant_portee_ck CHECK (portee IN ('LOCATAIRE', 'INSTALLATION')),
    algorithme_validation    VARCHAR(30)  NOT NULL,
    parametre_validation     VARCHAR(120),
    sensibilite              VARCHAR(10)  NOT NULL CONSTRAINT type_identifiant_sensibilite_ck CHECK (sensibilite IN ('FAIBLE', 'MODEREE', 'ELEVEE')),
    caracteres_visibles      SMALLINT     NOT NULL CONSTRAINT type_identifiant_visibles_ck CHECK (caracteres_visibles BETWEEN 0 AND 4),
    est_unique               BOOLEAN      NOT NULL,
    exige_motif_demasquage   BOOLEAN      NOT NULL,
    est_actif                BOOLEAN      NOT NULL,
    justification_activation VARCHAR(500),
    cree_le                  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT type_identifiant_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT type_identifiant_code_uk UNIQUE (locataire_id, code),
    -- Principe de nécessité (EF-027) : un type de sensibilité élevée n'est actif qu'avec une justification.
    CONSTRAINT type_identifiant_justification_ck CHECK (sensibilite <> 'ELEVEE' OR NOT est_actif OR justification_activation IS NOT NULL)
);
--rollback DROP TABLE referentiel.type_identifiant;
--rollback DROP SCHEMA referentiel;

--changeset vinafood:referentiel:002-isolation-locataire
ALTER TABLE referentiel.type_identifiant ENABLE ROW LEVEL SECURITY;
ALTER TABLE referentiel.type_identifiant FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON referentiel.type_identifiant
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
--rollback DROP POLICY isolation_locataire ON referentiel.type_identifiant;
--rollback ALTER TABLE referentiel.type_identifiant NO FORCE ROW LEVEL SECURITY;
--rollback ALTER TABLE referentiel.type_identifiant DISABLE ROW LEVEL SECURITY;

--changeset vinafood:referentiel:003-droits-application
GRANT USAGE ON SCHEMA referentiel TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON referentiel.type_identifiant TO ${role_application};
--rollback REVOKE ALL ON referentiel.type_identifiant FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA referentiel FROM ${role_application};

--changeset vinafood:referentiel:004-catalogue
-- Catalogues génériques du tenant (ADR 0005, MT-04) : aucune liste ni valeur n'est versionnée ici.
CREATE TABLE referentiel.catalogue (
    locataire_id UUID        NOT NULL,
    id           UUID        NOT NULL,
    code         VARCHAR(40) NOT NULL,
    libelles     JSONB       NOT NULL,
    cree_le      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT catalogue_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT catalogue_code_uk UNIQUE (locataire_id, code)
);
CREATE TABLE referentiel.valeur_catalogue (
    locataire_id UUID        NOT NULL,
    id           UUID        NOT NULL,
    catalogue_id UUID        NOT NULL,
    code         VARCHAR(40) NOT NULL,
    libelles     JSONB       NOT NULL,
    ordre        INTEGER     NOT NULL CONSTRAINT valeur_catalogue_ordre_ck CHECK (ordre BETWEEN 0 AND 9999),
    effet_du     DATE        NOT NULL,
    effet_au     DATE,
    cree_le      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT valeur_catalogue_pk PRIMARY KEY (locataire_id, id),
    -- Clé composite : une valeur ne peut appartenir au catalogue d'un autre tenant.
    CONSTRAINT valeur_catalogue_catalogue_fk FOREIGN KEY (locataire_id, catalogue_id)
        REFERENCES referentiel.catalogue (locataire_id, id),
    CONSTRAINT valeur_catalogue_code_uk UNIQUE (locataire_id, catalogue_id, code),
    CONSTRAINT valeur_catalogue_periode_ck CHECK (effet_au IS NULL OR effet_au >= effet_du),
    -- Cible des clés composites (catalogue, valeur) des correspondances.
    CONSTRAINT valeur_catalogue_cible_uk UNIQUE (locataire_id, catalogue_id, id)
);
CREATE INDEX valeur_catalogue_liste_ix ON referentiel.valeur_catalogue (locataire_id, catalogue_id, ordre, code);
CREATE TABLE referentiel.correspondance_code (
    locataire_id        UUID         NOT NULL,
    id                  UUID         NOT NULL,
    catalogue_id        UUID         NOT NULL,
    systeme_source      VARCHAR(30)  NOT NULL,
    code_source         VARCHAR(100) NOT NULL,
    valeur_catalogue_id UUID         NOT NULL,
    effet_du            DATE         NOT NULL,
    effet_au            DATE,
    cree_le             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT correspondance_code_pk PRIMARY KEY (locataire_id, id),
    -- La cible appartient au même tenant ET au même catalogue que la correspondance.
    CONSTRAINT correspondance_code_cible_fk FOREIGN KEY (locataire_id, catalogue_id, valeur_catalogue_id)
        REFERENCES referentiel.valeur_catalogue (locataire_id, catalogue_id, id),
    CONSTRAINT correspondance_code_periode_ck CHECK (effet_au IS NULL OR effet_au >= effet_du)
);
-- Règle 5 : une seule correspondance non fermée par origine, garantie même entre deux administrateurs concurrents.
CREATE UNIQUE INDEX correspondance_code_en_vigueur_uk ON referentiel.correspondance_code
    (locataire_id, catalogue_id, systeme_source, code_source) WHERE effet_au IS NULL;
CREATE INDEX correspondance_code_resolution_ix ON referentiel.correspondance_code
    (locataire_id, catalogue_id, systeme_source, code_source, effet_du);
--rollback DROP TABLE referentiel.correspondance_code;
--rollback DROP TABLE referentiel.valeur_catalogue;
--rollback DROP TABLE referentiel.catalogue;

--changeset vinafood:referentiel:005-catalogue-isolation-locataire
ALTER TABLE referentiel.catalogue ENABLE ROW LEVEL SECURITY;
ALTER TABLE referentiel.catalogue FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON referentiel.catalogue
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE referentiel.valeur_catalogue ENABLE ROW LEVEL SECURITY;
ALTER TABLE referentiel.valeur_catalogue FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON referentiel.valeur_catalogue
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE referentiel.correspondance_code ENABLE ROW LEVEL SECURITY;
ALTER TABLE referentiel.correspondance_code FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON referentiel.correspondance_code
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
--rollback DROP POLICY isolation_locataire ON referentiel.correspondance_code;
--rollback DROP POLICY isolation_locataire ON referentiel.valeur_catalogue;
--rollback DROP POLICY isolation_locataire ON referentiel.catalogue;

--changeset vinafood:referentiel:006-catalogue-droits-application
-- Aucune suppression : une valeur se retire, une correspondance se ferme (historique, résultats calculés).
GRANT SELECT, INSERT ON referentiel.catalogue TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON referentiel.valeur_catalogue TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON referentiel.correspondance_code TO ${role_application};
--rollback REVOKE ALL ON referentiel.correspondance_code FROM ${role_application};
--rollback REVOKE ALL ON referentiel.valeur_catalogue FROM ${role_application};
--rollback REVOKE ALL ON referentiel.catalogue FROM ${role_application};

--changeset vinafood:referentiel:007-designation-catalogue
-- ST-13 bis : catalogue que le tenant désigne pour un rôle défini par un module (ex. patient.sexe) ; journalisé comme configuration.
CREATE TABLE referentiel.designation_catalogue (
    locataire_id UUID        NOT NULL,
    role         VARCHAR(70) NOT NULL,
    catalogue_id UUID        NOT NULL,
    CONSTRAINT designation_catalogue_pk PRIMARY KEY (locataire_id, role),
    CONSTRAINT designation_catalogue_catalogue_fk FOREIGN KEY (locataire_id, catalogue_id)
        REFERENCES referentiel.catalogue (locataire_id, id)
);
ALTER TABLE referentiel.designation_catalogue ENABLE ROW LEVEL SECURITY;
ALTER TABLE referentiel.designation_catalogue FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON referentiel.designation_catalogue
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE, DELETE ON referentiel.designation_catalogue TO ${role_application};
--rollback DROP TABLE referentiel.designation_catalogue;

--changeset vinafood:referentiel:008-suspension-valeur-libelles-catalogue
-- MT-04 bis : une valeur se suspend et se réactive (état courant, non daté, distinct du retrait) ; les libellés d'un catalogue se
-- modifient, jamais son code (droit UPDATE limité à la colonne libelles).
ALTER TABLE referentiel.valeur_catalogue ADD COLUMN est_suspendue BOOLEAN NOT NULL DEFAULT false;
GRANT UPDATE (libelles) ON referentiel.catalogue TO ${role_application};
--rollback REVOKE UPDATE (libelles) ON referentiel.catalogue FROM ${role_application};
--rollback ALTER TABLE referentiel.valeur_catalogue DROP COLUMN est_suspendue;

--changeset vinafood:referentiel:009-version-catalogue
-- VM-03 (EF-03, ADR 0040) : verrou optimiste des libellés d'un catalogue ; auteur (sujet) et instant de la version courante,
-- nommés dans le 409 d'une édition concurrente. Un catalogue antérieur n'a pas d'auteur ; son instant est alors cree_le.
ALTER TABLE referentiel.catalogue ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE referentiel.catalogue ADD COLUMN modifie_par VARCHAR(200);
ALTER TABLE referentiel.catalogue ADD COLUMN modifie_le TIMESTAMPTZ;
ALTER TABLE referentiel.catalogue ADD CONSTRAINT catalogue_version_ck CHECK (version >= 0);
GRANT UPDATE (version, modifie_par, modifie_le) ON referentiel.catalogue TO ${role_application};
--rollback REVOKE UPDATE (version, modifie_par, modifie_le) ON referentiel.catalogue FROM ${role_application};
--rollback ALTER TABLE referentiel.catalogue DROP CONSTRAINT catalogue_version_ck;
--rollback ALTER TABLE referentiel.catalogue DROP COLUMN modifie_le;
--rollback ALTER TABLE referentiel.catalogue DROP COLUMN modifie_par;
--rollback ALTER TABLE referentiel.catalogue DROP COLUMN version;
