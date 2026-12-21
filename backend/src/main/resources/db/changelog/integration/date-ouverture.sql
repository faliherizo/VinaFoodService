--liquibase formatted sql

--changeset vinafood:integration:vf64-date-ouverture
-- VF-64 (EF-59, ADR 0136) : date d'ouverture saisie au dépôt d'un lot (inventaire d'ouverture), relue à chaque application ; nulle si
-- elle n'a pas été saisie. Écrite à l'insertion seulement : le rôle applicatif n'a pas UPDATE sur la colonne.
ALTER TABLE integration.lot_reprise ADD COLUMN date_ouverture DATE;
--rollback ALTER TABLE integration.lot_reprise DROP COLUMN date_ouverture;
