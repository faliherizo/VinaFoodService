--liquibase formatted sql

--changeset vinafood:notification:vf92-reference-avis
-- VF-92 (EF-37, ADR 0206) : un avis peut référencer l'objet qu'il annonce (la commande d'un bon ou d'un avenant) et son rang (numéro
-- d'avenant, 0 pour le bon d'origine), pour que son échec définitif soit signalé au module émetteur (« Envoi en échec ») s'il porte
-- encore sur le bon en vigueur. Identifiant opaque, sans renseignement personnel ; nuls pour les autres avis.
ALTER TABLE notification.notification ADD COLUMN reference_id UUID;
ALTER TABLE notification.notification ADD COLUMN reference_rang SMALLINT;
ALTER TABLE notification.notification ADD CONSTRAINT notification_reference_ck
    CHECK ((reference_id IS NULL) = (reference_rang IS NULL) AND (reference_rang IS NULL OR reference_rang BETWEEN 0 AND 99));
--rollback ALTER TABLE notification.notification DROP CONSTRAINT notification_reference_ck;
--rollback ALTER TABLE notification.notification DROP COLUMN reference_rang;
--rollback ALTER TABLE notification.notification DROP COLUMN reference_id;
