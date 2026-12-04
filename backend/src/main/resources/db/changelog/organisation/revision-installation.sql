--liquibase formatted sql
-- VF-01d (EF-61, ADR 0040) : verrou optimiste des sites ; auteur (sujet) et instant de la version courante, nommés dans le 409
-- d'une modification concurrente. Un site antérieur n'a pas d'auteur ; son instant est celui de cette migration.

--changeset vinafood:organisation:008-revision-installation
ALTER TABLE organisation.installation ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE organisation.installation ADD COLUMN modifie_par VARCHAR(200);
ALTER TABLE organisation.installation ADD COLUMN modifie_le TIMESTAMPTZ NOT NULL DEFAULT now();
ALTER TABLE organisation.installation ADD CONSTRAINT installation_version_ck CHECK (version >= 0);
--rollback ALTER TABLE organisation.installation DROP CONSTRAINT installation_version_ck;
--rollback ALTER TABLE organisation.installation DROP COLUMN modifie_le;
--rollback ALTER TABLE organisation.installation DROP COLUMN modifie_par;
--rollback ALTER TABLE organisation.installation DROP COLUMN version;
