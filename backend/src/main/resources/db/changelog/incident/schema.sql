--liquibase formatted sql

--changeset vinafood:incident:001-evenements-et-seuils
-- ST-12 a : événements de sécurité du tenant (six rubriques de CT-10.15.04 b, rapport post-événement de CT-10.15.04 c) et seuils
-- de détection propres au tenant. Aucun nom ni valeur d'identifiant : identifiants internes, nombres et textes d'enquête.
CREATE SCHEMA IF NOT EXISTS incident;
CREATE TABLE incident.evenement_securite (
    locataire_id    UUID         NOT NULL,
    id              UUID         NOT NULL,
    nature          VARCHAR(40)  NOT NULL,
    acteur_en_cause VARCHAR(255) NOT NULL,
    signale_le      TIMESTAMPTZ  NOT NULL,
    rubriques       JSONB        NOT NULL,
    rapport         JSONB,
    clos_le         TIMESTAMPTZ,
    CONSTRAINT evenement_securite_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT evenement_securite_cloture_ck CHECK ((rapport IS NULL) = (clos_le IS NULL))
);
CREATE INDEX evenement_securite_recents_ix ON incident.evenement_securite (locataire_id, signale_le DESC);
CREATE INDEX evenement_securite_ouverts_ix ON incident.evenement_securite (locataire_id, acteur_en_cause, signale_le) WHERE clos_le IS NULL;
CREATE TABLE incident.seuils_detection (
    locataire_id    UUID    NOT NULL,
    seuil           INTEGER NOT NULL CONSTRAINT seuils_detection_seuil_ck CHECK (seuil BETWEEN 1 AND 1000),
    fenetre_minutes INTEGER NOT NULL CONSTRAINT seuils_detection_fenetre_ck CHECK (fenetre_minutes BETWEEN 1 AND 1440),
    CONSTRAINT seuils_detection_pk PRIMARY KEY (locataire_id)
);
ALTER TABLE incident.evenement_securite ENABLE ROW LEVEL SECURITY;
ALTER TABLE incident.evenement_securite FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON incident.evenement_securite
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE incident.seuils_detection ENABLE ROW LEVEL SECURITY;
ALTER TABLE incident.seuils_detection FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON incident.seuils_detection
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA incident TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON incident.evenement_securite, incident.seuils_detection TO ${role_application};
--rollback DROP TABLE incident.seuils_detection;
--rollback DROP TABLE incident.evenement_securite;
--rollback DROP SCHEMA incident;
