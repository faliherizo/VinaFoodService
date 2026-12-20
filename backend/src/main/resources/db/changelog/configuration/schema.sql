--liquibase formatted sql

--changeset vinafood:configuration:001-tableau-de-bord
-- MT-06 a : composition du tableau de bord du tenant (indicateurs du code, dans l'ordre choisi) ; une ligne par tenant.
CREATE SCHEMA IF NOT EXISTS configuration;
CREATE TABLE configuration.tableau_de_bord (
    locataire_id UUID  NOT NULL,
    indicateurs  JSONB NOT NULL DEFAULT '[]'::jsonb,
    CONSTRAINT tableau_de_bord_pk PRIMARY KEY (locataire_id)
);
ALTER TABLE configuration.tableau_de_bord ENABLE ROW LEVEL SECURITY;
ALTER TABLE configuration.tableau_de_bord FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON configuration.tableau_de_bord
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA configuration TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON configuration.tableau_de_bord TO ${role_application};
--rollback DROP TABLE configuration.tableau_de_bord;
--rollback DROP SCHEMA configuration;

--changeset vinafood:configuration:002-formulaires
-- MT-06 b : formulaires d'événement du tenant ; versions (champs, rédaction, publication) en JSON, une version publiée n'est
-- jamais réécrite par l'application (seule la dernière, brouillon, est remplacée).
CREATE TABLE configuration.formulaire (
    locataire_id UUID        NOT NULL,
    id           UUID        NOT NULL,
    code         VARCHAR(40) NOT NULL,
    libelles     JSONB       NOT NULL,
    versions     JSONB       NOT NULL,
    CONSTRAINT formulaire_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT formulaire_code_uk UNIQUE (locataire_id, code)
);
ALTER TABLE configuration.formulaire ENABLE ROW LEVEL SECURITY;
ALTER TABLE configuration.formulaire FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON configuration.formulaire
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON configuration.formulaire TO ${role_application};
--rollback DROP TABLE configuration.formulaire;

--changeset vinafood:configuration:003-complement-aide
-- MT-11 (ADR 0029) : complément d'aide d'un écran, propre au tenant (blocs par langue en JSON, validés par le domaine) ; un par écran,
-- défini, remplacé ou retiré (DELETE permis : donnée de configuration journalisée, non une trace).
CREATE TABLE configuration.complement_aide (
    locataire_id UUID        NOT NULL,
    cle_ecran    VARCHAR(60) NOT NULL,
    blocs        JSONB       NOT NULL,
    CONSTRAINT complement_aide_pk PRIMARY KEY (locataire_id, cle_ecran)
);
ALTER TABLE configuration.complement_aide ENABLE ROW LEVEL SECURITY;
ALTER TABLE configuration.complement_aide FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON configuration.complement_aide
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE, DELETE ON configuration.complement_aide TO ${role_application};
--rollback REVOKE ALL ON configuration.complement_aide FROM ${role_application};
--rollback DROP TABLE configuration.complement_aide;

--changeset vinafood:configuration:demo-001-complement-aide context:demo
-- MT-11 : complément d'aide fictif du registre des cas (consigne locale), pour la démonstration ; aucune donnée client.
INSERT INTO configuration.complement_aide (locataire_id, cle_ecran, blocs)
SELECT t.id::uuid, 'cas', '{"fr-CA": [{"type": "PARAGRAPHE", "texte": "Joindre l''équipe d''antibiogouvernance au poste 1234 avant de confirmer un cas de C. difficile."}, {"type": "LIEN", "libelle": "Guide de surveillance de l''organisation", "adresse": "/aide"}], "en-CA": [{"type": "PARAGRAPHE", "texte": "Call the IPC team at extension 1234 before confirming a C. difficile case."}]}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
ON CONFLICT (locataire_id, cle_ecran) DO NOTHING;
--rollback DELETE FROM configuration.complement_aide WHERE cle_ecran = 'cas';

--changeset vinafood:configuration:004-profils-tableau-de-bord
-- VF-52 (EF-60, ADR 0180) : profils du tableau de bord, données du tenant — nom, priorité (1 la plus forte), indicateurs retenus
-- dans l'ordre, version et dernier auteur (ADR 0040) — et rattachement des rôles du tenant, un rôle relevant d'un seul profil (clé
-- (locataire_id, role_id)). Aucune clé étrangère vers identite (référence logique entre modules). La composition existante
-- (configuration.tableau_de_bord) reste celle des personnes qu'aucun profil ne concerne : rien n'est repris ni réécrit.
CREATE TABLE configuration.profil_tableau (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    nom          VARCHAR(80)  NOT NULL,
    priorite     SMALLINT     NOT NULL,
    indicateurs  JSONB        NOT NULL,
    version      BIGINT       NOT NULL,
    modifie_par  VARCHAR(200) NOT NULL,
    modifie_le   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT profil_tableau_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT profil_tableau_nom_ck CHECK (char_length(btrim(nom)) BETWEEN 1 AND 80),
    CONSTRAINT profil_tableau_priorite_ck CHECK (priorite BETWEEN 1 AND 99),
    CONSTRAINT profil_tableau_indicateurs_ck CHECK (jsonb_typeof(indicateurs) = 'array'),
    CONSTRAINT profil_tableau_version_ck CHECK (version >= 0)
);
CREATE UNIQUE INDEX profil_tableau_nom_uk ON configuration.profil_tableau (locataire_id, lower(nom));
CREATE TABLE configuration.profil_tableau_role (
    locataire_id UUID NOT NULL,
    role_id      UUID NOT NULL,
    profil_id    UUID NOT NULL,
    CONSTRAINT profil_tableau_role_pk PRIMARY KEY (locataire_id, role_id),
    CONSTRAINT profil_tableau_role_profil_fk FOREIGN KEY (locataire_id, profil_id)
        REFERENCES configuration.profil_tableau (locataire_id, id) ON DELETE CASCADE
);
CREATE INDEX profil_tableau_role_profil_ix ON configuration.profil_tableau_role (locataire_id, profil_id);
ALTER TABLE configuration.profil_tableau ENABLE ROW LEVEL SECURITY;
ALTER TABLE configuration.profil_tableau FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON configuration.profil_tableau
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE configuration.profil_tableau_role ENABLE ROW LEVEL SECURITY;
ALTER TABLE configuration.profil_tableau_role FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON configuration.profil_tableau_role
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE, DELETE ON configuration.profil_tableau TO ${role_application};
GRANT SELECT, INSERT, DELETE ON configuration.profil_tableau_role TO ${role_application};
--rollback REVOKE ALL ON configuration.profil_tableau_role FROM ${role_application};
--rollback REVOKE ALL ON configuration.profil_tableau FROM ${role_application};
--rollback DROP TABLE configuration.profil_tableau_role;
--rollback DROP TABLE configuration.profil_tableau;
