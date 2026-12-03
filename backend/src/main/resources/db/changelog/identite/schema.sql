--liquibase formatted sql

--changeset vinafood:identite:001-acces
-- Rôles, utilisateurs et attributions du tenant (MT-07, ADR 0007) ; aucun n'est versionné ici. Persistance Spring Data JPA /
-- Hibernate (ADR 0009) : chaque table garde la clé composite (locataire_id, …) et la RLS forcée.
CREATE SCHEMA IF NOT EXISTS identite;
CREATE TABLE identite.role (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    code         VARCHAR(40)  NOT NULL,
    nom          VARCHAR(100) NOT NULL,
    cree_le      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT role_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT role_code_uk UNIQUE (locataire_id, code)
);
CREATE TABLE identite.permission_role (
    locataire_id UUID        NOT NULL,
    role_id      UUID        NOT NULL,
    permission   VARCHAR(80) NOT NULL,
    CONSTRAINT permission_role_pk PRIMARY KEY (locataire_id, role_id, permission),
    CONSTRAINT permission_role_role_fk FOREIGN KEY (locataire_id, role_id) REFERENCES identite.role (locataire_id, id),
    CONSTRAINT permission_role_hors_plateforme_ck CHECK (permission NOT LIKE 'plateforme.%')
);
CREATE TABLE identite.utilisateur (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    sujet        VARCHAR(200) NOT NULL,
    nom_affiche  VARCHAR(150) NOT NULL,
    est_actif    BOOLEAN      NOT NULL,
    cree_le      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT utilisateur_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT utilisateur_sujet_uk UNIQUE (locataire_id, sujet)
);
CREATE TABLE identite.attribution (
    locataire_id    UUID        NOT NULL,
    id              UUID        NOT NULL,
    utilisateur_id  UUID        NOT NULL,
    role_id         UUID        NOT NULL,
    installation_id UUID,
    cree_le         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT attribution_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT attribution_utilisateur_fk FOREIGN KEY (locataire_id, utilisateur_id)
        REFERENCES identite.utilisateur (locataire_id, id),
    CONSTRAINT attribution_role_fk FOREIGN KEY (locataire_id, role_id) REFERENCES identite.role (locataire_id, id)
);
-- Une même attribution (utilisateur, rôle, portée) n'existe qu'une fois ; la portée « tout le tenant » est un NULL.
CREATE UNIQUE INDEX attribution_unique_uk ON identite.attribution (locataire_id, utilisateur_id, role_id,
    COALESCE(installation_id, '00000000-0000-0000-0000-000000000000'::uuid));
CREATE INDEX attribution_utilisateur_ix ON identite.attribution (locataire_id, utilisateur_id);
--rollback DROP TABLE identite.attribution;
--rollback DROP TABLE identite.utilisateur;
--rollback DROP TABLE identite.permission_role;
--rollback DROP TABLE identite.role;
--rollback DROP SCHEMA identite;

--changeset vinafood:identite:002-isolation
ALTER TABLE identite.role ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.role FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.role
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.permission_role ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.permission_role FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.permission_role
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.utilisateur ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.utilisateur FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.utilisateur
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.attribution ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.attribution FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.attribution
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA identite TO ${role_application};
GRANT SELECT, INSERT ON identite.role, identite.permission_role TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON identite.utilisateur TO ${role_application};
GRANT SELECT, INSERT, DELETE ON identite.attribution TO ${role_application};
--rollback REVOKE ALL ON identite.role, identite.permission_role, identite.utilisateur, identite.attribution FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA identite FROM ${role_application};

--changeset vinafood:identite:003-identite-externe
-- MT-12 a (ADR 0036) : identités externes rattachées aux comptes et invitations (empreinte seule) ; jamais de rattachement par courriel.
CREATE TABLE identite.identite_externe (
    locataire_id   UUID         NOT NULL,
    id             UUID         NOT NULL,
    utilisateur_id UUID         NOT NULL,
    emetteur       VARCHAR(500) NOT NULL,
    sujet_externe  VARCHAR(200) NOT NULL,
    cree_le        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT identite_externe_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT identite_externe_uk UNIQUE (locataire_id, emetteur, sujet_externe),
    CONSTRAINT identite_externe_utilisateur_fk FOREIGN KEY (locataire_id, utilisateur_id)
        REFERENCES identite.utilisateur (locataire_id, id)
);
CREATE INDEX identite_externe_utilisateur_ix ON identite.identite_externe (locataire_id, utilisateur_id);
CREATE TABLE identite.invitation (
    locataire_id   UUID        NOT NULL,
    empreinte      CHAR(64)    NOT NULL,
    utilisateur_id UUID        NOT NULL,
    expire_le      TIMESTAMPTZ NOT NULL,
    cree_le        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT invitation_pk PRIMARY KEY (locataire_id, empreinte),
    CONSTRAINT invitation_utilisateur_uk UNIQUE (locataire_id, utilisateur_id),
    CONSTRAINT invitation_utilisateur_fk FOREIGN KEY (locataire_id, utilisateur_id) REFERENCES identite.utilisateur (locataire_id, id)
);
ALTER TABLE identite.identite_externe ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.identite_externe FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.identite_externe
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.invitation ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.invitation FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.invitation
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, DELETE ON identite.identite_externe, identite.invitation TO ${role_application};
--rollback DROP TABLE identite.invitation;
--rollback DROP TABLE identite.identite_externe;

--changeset vinafood:identite:004-parametres-session
-- ST-25 (B.8.3) : délai d'inactivité du tenant, en minutes ; absent = 30 minutes (H-1).
CREATE TABLE identite.parametres_session (
    locataire_id       UUID    NOT NULL,
    inactivite_minutes INTEGER NOT NULL,
    CONSTRAINT parametres_session_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_session_inactivite_ck CHECK (inactivite_minutes BETWEEN 5 AND 480)
);
ALTER TABLE identite.parametres_session ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.parametres_session FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.parametres_session
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON identite.parametres_session TO ${role_application};
--rollback DROP TABLE identite.parametres_session;
