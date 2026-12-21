--liquibase formatted sql

--changeset vinafood:pilotage:006-canal-courriel-avis-alertes
-- VF-59 (EF-47, ENF-05 ; ADR 0186) : canal courriel des avis d'alertes, par personne (sujet, jamais son nom ni son adresse : l'adresse
-- nominative est relue à l'identité à chaque envoi). Consentement explicite (date, langue, finalité) et date du dernier retrait,
-- preuve exigée par la Loi 25 ; envois de la période glissante de 24 heures, bornés par le plafond du tenant (1 à 24, 4 par défaut).
CREATE TABLE pilotage.canal_courriel_avis (
    locataire_id  UUID         NOT NULL,
    id            UUID         NOT NULL,
    destinataire  VARCHAR(255) NOT NULL,
    consenti_le   TIMESTAMPTZ,
    langue        VARCHAR(5),
    finalite      VARCHAR(60),
    retire_le     TIMESTAMPTZ,
    periode_debut TIMESTAMPTZ,
    envois        INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT canal_courriel_avis_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT canal_courriel_avis_destinataire_uk UNIQUE (locataire_id, destinataire),
    CONSTRAINT canal_courriel_avis_consentement_ck CHECK ((consenti_le IS NULL) = (langue IS NULL) AND (consenti_le IS NULL) = (finalite IS NULL)),
    CONSTRAINT canal_courriel_avis_langue_ck CHECK (langue IS NULL OR langue IN ('fr-CA', 'en-CA')),
    CONSTRAINT canal_courriel_avis_envois_ck CHECK (envois >= 0)
);
CREATE TABLE pilotage.parametres_courriels_avis (
    locataire_id      UUID         NOT NULL,
    plafond_quotidien INTEGER      NOT NULL,
    modifie_par       VARCHAR(255) NOT NULL,
    modifie_le        TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_courriels_avis_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_courriels_avis_plafond_ck CHECK (plafond_quotidien BETWEEN 1 AND 24)
);
ALTER TABLE pilotage.canal_courriel_avis ENABLE ROW LEVEL SECURITY;
ALTER TABLE pilotage.canal_courriel_avis FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pilotage.canal_courriel_avis
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE pilotage.parametres_courriels_avis ENABLE ROW LEVEL SECURITY;
ALTER TABLE pilotage.parametres_courriels_avis FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pilotage.parametres_courriels_avis
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON pilotage.canal_courriel_avis TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON pilotage.parametres_courriels_avis TO ${role_application};
--rollback DROP TABLE pilotage.parametres_courriels_avis, pilotage.canal_courriel_avis;
