--liquibase formatted sql

--changeset vinafood:audit:005-consultation-personne
-- VF-54 : le journal des consultations sensibles nomme la personne dont un identifiant a été consulté, et non plus un « patient »
-- (vocabulaire du socle de santé, ADR 0100). Renommage seul : aucune donnée ne change, la table reste en ajout seul.
ALTER TABLE audit.consultation_sensible RENAME COLUMN patient_id TO personne_id;
ALTER INDEX audit.consultation_sensible_patient_idx RENAME TO consultation_sensible_personne_idx;
--rollback ALTER INDEX audit.consultation_sensible_personne_idx RENAME TO consultation_sensible_patient_idx;
--rollback ALTER TABLE audit.consultation_sensible RENAME COLUMN personne_id TO patient_id;
