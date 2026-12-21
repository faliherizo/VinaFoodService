--liquibase formatted sql

--changeset vinafood:notification:001-destinataires-et-boite-envoi
-- MT-08 a : destinataires désignés par le tenant (par type de notification, aucun par défaut) et boîte d'envoi (type et
-- destinataire seulement : aucune donnée de l'événement, aucun renseignement de santé).
CREATE SCHEMA IF NOT EXISTS notification;
CREATE TABLE notification.destinataires (
    locataire_id UUID  NOT NULL,
    par_type     JSONB NOT NULL DEFAULT '{}'::jsonb,
    CONSTRAINT destinataires_pk PRIMARY KEY (locataire_id)
);
CREATE TABLE notification.notification (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    type         VARCHAR(40)  NOT NULL,
    destinataire VARCHAR(254) NOT NULL,
    statut       VARCHAR(20)  NOT NULL,
    tentatives   INTEGER      NOT NULL,
    motif        VARCHAR(40),
    preparee     TIMESTAMPTZ  NOT NULL,
    traitee      TIMESTAMPTZ,
    CONSTRAINT notification_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT notification_tentatives_ck CHECK (tentatives BETWEEN 0 AND 3)
);
CREATE INDEX notification_attente_ix ON notification.notification (locataire_id, preparee) WHERE statut = 'EN_ATTENTE';
CREATE INDEX notification_recentes_ix ON notification.notification (locataire_id, preparee DESC);
ALTER TABLE notification.destinataires ENABLE ROW LEVEL SECURITY;
ALTER TABLE notification.destinataires FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON notification.destinataires
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE notification.notification ENABLE ROW LEVEL SECURITY;
ALTER TABLE notification.notification FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON notification.notification
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA notification TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON notification.destinataires TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON notification.notification TO ${role_application};
--rollback DROP TABLE notification.notification;
--rollback DROP TABLE notification.destinataires;
--rollback DROP SCHEMA notification;

--changeset vinafood:notification:002-langue-du-courriel
-- VF-59 (ADR 0186) : langue d'un courriel adressé à une personne qui l'a choisie (avis d'alertes) ; nulle, le courriel reste
-- bilingue (fr-CA puis en-CA), comme les autres types.
ALTER TABLE notification.notification ADD COLUMN langue VARCHAR(5);
ALTER TABLE notification.notification ADD CONSTRAINT notification_langue_ck CHECK (langue IS NULL OR langue IN ('fr-CA', 'en-CA'));
--rollback ALTER TABLE notification.notification DROP COLUMN langue;
