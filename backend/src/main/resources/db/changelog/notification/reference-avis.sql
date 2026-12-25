--liquibase formatted sql

--changeset vinafood:notification:vf92-reference-avis
-- VF-92 (EF-37, ADR 0206) : un avis peut référencer l'objet qu'il annonce (la commande d'un bon ou d'un avenant), pour que son échec
-- définitif soit signalé au module émetteur (« Envoi en échec »). Identifiant opaque, sans renseignement personnel ; nul pour les
-- autres avis.
ALTER TABLE notification.notification ADD COLUMN reference_id UUID;
--rollback ALTER TABLE notification.notification DROP COLUMN reference_id;
