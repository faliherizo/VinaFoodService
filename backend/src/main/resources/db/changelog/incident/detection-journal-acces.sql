--liquibase formatted sql

--changeset vinafood:incident:002-detection-journal-acces
-- ADR 0196 : la détection lit le journal des accès (échecs d'authentification, exports) au lieu des démasquages. Les seuils de
-- démasquages enregistrés n'ont pas d'équivalent : ils sont effacés (TRUNCATE, hors RLS forcée), le tenant retrouve les règles de la plateforme à la version 0.
-- Deux règles par tenant, versionnées (ADR 0040) ; facteurs publiés avec chaque événement (ADR 0104), nuls pour les événements
-- déjà consignés.
TRUNCATE incident.seuils_detection;
ALTER TABLE incident.seuils_detection DROP CONSTRAINT seuils_detection_seuil_ck;
ALTER TABLE incident.seuils_detection DROP CONSTRAINT seuils_detection_fenetre_ck;
ALTER TABLE incident.seuils_detection RENAME COLUMN seuil TO echecs_seuil;
ALTER TABLE incident.seuils_detection RENAME COLUMN fenetre_minutes TO echecs_fenetre_minutes;
ALTER TABLE incident.seuils_detection
    ADD COLUMN exports_seuil           INTEGER      NOT NULL,
    ADD COLUMN exports_fenetre_minutes INTEGER      NOT NULL,
    ADD COLUMN version                 BIGINT       NOT NULL,
    ADD COLUMN modifie_par             VARCHAR(255) NOT NULL,
    ADD COLUMN modifie_le              TIMESTAMPTZ  NOT NULL,
    ADD CONSTRAINT seuils_detection_echecs_seuil_ck CHECK (echecs_seuil BETWEEN 1 AND 1000),
    ADD CONSTRAINT seuils_detection_echecs_fenetre_ck CHECK (echecs_fenetre_minutes BETWEEN 1 AND 1440),
    ADD CONSTRAINT seuils_detection_exports_seuil_ck CHECK (exports_seuil BETWEEN 1 AND 1000),
    ADD CONSTRAINT seuils_detection_exports_fenetre_ck CHECK (exports_fenetre_minutes BETWEEN 1 AND 1440),
    ADD CONSTRAINT seuils_detection_version_ck CHECK (version >= 1);
ALTER TABLE incident.evenement_securite
    ADD COLUMN nombre_constate BIGINT,
    ADD COLUMN seuil_applique  INTEGER,
    ADD COLUMN fenetre_minutes INTEGER,
    ADD CONSTRAINT evenement_securite_facteurs_ck CHECK ((nombre_constate IS NULL AND seuil_applique IS NULL AND fenetre_minutes IS NULL)
        OR (nombre_constate >= 0 AND seuil_applique IS NOT NULL AND fenetre_minutes IS NOT NULL));
DROP INDEX incident.evenement_securite_ouverts_ix;
CREATE INDEX evenement_securite_ouverts_ix ON incident.evenement_securite (locataire_id, acteur_en_cause, nature, signale_le)
    WHERE clos_le IS NULL;
--rollback DROP INDEX incident.evenement_securite_ouverts_ix;
--rollback CREATE INDEX evenement_securite_ouverts_ix ON incident.evenement_securite (locataire_id, acteur_en_cause, signale_le) WHERE clos_le IS NULL;
--rollback ALTER TABLE incident.evenement_securite DROP CONSTRAINT evenement_securite_facteurs_ck, DROP COLUMN nombre_constate, DROP COLUMN seuil_applique, DROP COLUMN fenetre_minutes;
--rollback TRUNCATE incident.seuils_detection;
--rollback ALTER TABLE incident.seuils_detection DROP CONSTRAINT seuils_detection_echecs_seuil_ck, DROP CONSTRAINT seuils_detection_echecs_fenetre_ck, DROP CONSTRAINT seuils_detection_exports_seuil_ck, DROP CONSTRAINT seuils_detection_exports_fenetre_ck, DROP CONSTRAINT seuils_detection_version_ck, DROP COLUMN exports_seuil, DROP COLUMN exports_fenetre_minutes, DROP COLUMN version, DROP COLUMN modifie_par, DROP COLUMN modifie_le;
--rollback ALTER TABLE incident.seuils_detection RENAME COLUMN echecs_seuil TO seuil;
--rollback ALTER TABLE incident.seuils_detection RENAME COLUMN echecs_fenetre_minutes TO fenetre_minutes;
--rollback ALTER TABLE incident.seuils_detection ADD CONSTRAINT seuils_detection_seuil_ck CHECK (seuil BETWEEN 1 AND 1000), ADD CONSTRAINT seuils_detection_fenetre_ck CHECK (fenetre_minutes BETWEEN 1 AND 1440);
