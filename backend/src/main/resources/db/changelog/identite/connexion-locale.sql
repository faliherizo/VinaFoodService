--liquibase formatted sql

--changeset vinafood:identite:005-connexion-locale
-- VM-02 (EF-30, EF-32, ADR 0039) : connexion par compte local, donnée du tenant (absente = refusée) ; mot de passe conservé par son
-- empreinte Argon2id seulement ; lien de réinitialisation conservé par l'empreinte SHA-256 de son jeton, un au plus par compte.
CREATE TABLE identite.parametres_connexion_locale (
    locataire_id          UUID    NOT NULL,
    est_active            BOOLEAN NOT NULL,
    essais_maximum        INTEGER NOT NULL,
    verrouillage_minutes  INTEGER NOT NULL,
    validite_lien_minutes INTEGER NOT NULL,
    longueur_minimale     INTEGER NOT NULL,
    CONSTRAINT parametres_connexion_locale_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_connexion_locale_essais_ck CHECK (essais_maximum BETWEEN 3 AND 10),
    CONSTRAINT parametres_connexion_locale_verrouillage_ck CHECK (verrouillage_minutes BETWEEN 1 AND 1440),
    CONSTRAINT parametres_connexion_locale_lien_ck CHECK (validite_lien_minutes BETWEEN 5 AND 60),
    CONSTRAINT parametres_connexion_locale_longueur_ck CHECK (longueur_minimale BETWEEN 8 AND 64)
);
CREATE TABLE identite.compte_local (
    locataire_id           UUID         NOT NULL,
    utilisateur_id         UUID         NOT NULL,
    courriel               VARCHAR(254) NOT NULL,
    empreinte_mot_de_passe VARCHAR(200),
    generation             INTEGER      NOT NULL DEFAULT 0,
    echecs_consecutifs     INTEGER      NOT NULL DEFAULT 0,
    essai_permis_le      TIMESTAMPTZ,
    modifie_le             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT compte_local_pk PRIMARY KEY (locataire_id, utilisateur_id),
    CONSTRAINT compte_local_utilisateur_fk FOREIGN KEY (locataire_id, utilisateur_id)
        REFERENCES identite.utilisateur (locataire_id, id),
    CONSTRAINT compte_local_compteurs_ck CHECK (generation >= 0 AND echecs_consecutifs >= 0)
);
CREATE TABLE identite.lien_reinitialisation (
    locataire_id   UUID        NOT NULL,
    empreinte      CHAR(64)    NOT NULL,
    utilisateur_id UUID        NOT NULL,
    emis_le        TIMESTAMPTZ NOT NULL,
    expire_le      TIMESTAMPTZ NOT NULL,
    CONSTRAINT lien_reinitialisation_pk PRIMARY KEY (locataire_id, empreinte),
    CONSTRAINT lien_reinitialisation_utilisateur_uk UNIQUE (locataire_id, utilisateur_id),
    CONSTRAINT lien_reinitialisation_compte_fk FOREIGN KEY (locataire_id, utilisateur_id)
        REFERENCES identite.compte_local (locataire_id, utilisateur_id)
);
ALTER TABLE identite.parametres_connexion_locale ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.parametres_connexion_locale FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.parametres_connexion_locale
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.compte_local ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.compte_local FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.compte_local
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.lien_reinitialisation ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.lien_reinitialisation FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.lien_reinitialisation
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON identite.parametres_connexion_locale, identite.compte_local TO ${role_application};
GRANT SELECT, INSERT, UPDATE, DELETE ON identite.lien_reinitialisation TO ${role_application};
--rollback DROP TABLE identite.lien_reinitialisation;
--rollback DROP TABLE identite.compte_local;
--rollback DROP TABLE identite.parametres_connexion_locale;

--changeset vinafood:identite:demo-005-connexion-locale context:demo
-- Démonstration : connexion locale active pour le tenant FICTIF de démonstration (code « demo »), et un compte local pour
-- l'utilisateur fictif « developpeur-local », dont le mot de passe DE DÉMONSTRATION, public et documenté, est Demo-VinaFoodService-2026!
-- (docs/connexion-demonstration.md). Contexte demo seulement : jamais chargé hors du profil local ; aucune donnée client.
INSERT INTO identite.parametres_connexion_locale (locataire_id, est_active, essais_maximum, verrouillage_minutes,
                                                  validite_lien_minutes, longueur_minimale)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', true, 5, 15, 15, 8);
--rollback DELETE FROM identite.parametres_connexion_locale WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel, empreinte_mot_de_passe)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'developpeur-local')::uuid,
        'developpeur-local@demo.vinafood.invalid',
        '$argon2id$v=19$m=19456,t=2,p=1$fTUPYRmzVxCtVe++oj/iLw$HBi2NQEi3nMF/zCXiO2ojzNVzbVdrOAPLBHzYaKJzyY');
--rollback DELETE FROM identite.compte_local WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:identite:006-duree-absolue-session
-- VM-02b (ASVS V3.3.2) : durée absolue d'une session, propre au tenant quand elle est plus stricte que celle de la plateforme ;
-- absente = celle de la plateforme.
ALTER TABLE identite.parametres_session ADD COLUMN duree_absolue_minutes INTEGER;
ALTER TABLE identite.parametres_session ADD CONSTRAINT parametres_session_duree_absolue_ck
    CHECK (duree_absolue_minutes IS NULL OR duree_absolue_minutes BETWEEN 60 AND 1440);
--rollback ALTER TABLE identite.parametres_session DROP COLUMN duree_absolue_minutes;
