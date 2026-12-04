--liquibase formatted sql

--changeset vinafood:tarification:003-perimetre-sites
-- VF-03b (ADR 0139) : le périmètre d'un chef de site cherche les contrats qui desservent ses sites ; la clé primaire de
-- site_contrat commence par le contrat, d'où cet index par site.
CREATE INDEX site_contrat_site_ix ON tarification.site_contrat (locataire_id, site_id);
--rollback DROP INDEX tarification.site_contrat_site_ix;
