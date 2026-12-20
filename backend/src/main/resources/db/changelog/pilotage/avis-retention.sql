--liquibase formatted sql

--changeset vinafood:pilotage:005-avis-alertes-retention-compteur
-- VF-56 (EF-47, ENF-05 ; ADR 0184) : la purge des avis échus (retention.purger, catégorie AVIS_ALERTES) parcourt les avis du
-- tenant par date d'émission, et le compteur de l'en-tête lit les seuls avis non lus d'une personne à chaque écran : deux index
-- bornent ces lectures sans parcourir tous les avis du tenant.
CREATE INDEX avis_alerte_emission_ix ON pilotage.avis_alerte (locataire_id, emis_le);
CREATE INDEX avis_alerte_non_lus_ix ON pilotage.avis_alerte (locataire_id, destinataire) WHERE lu_le IS NULL;
--rollback DROP INDEX pilotage.avis_alerte_non_lus_ix, pilotage.avis_alerte_emission_ix;
