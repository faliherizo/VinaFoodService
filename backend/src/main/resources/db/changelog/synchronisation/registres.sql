--liquibase formatted sql

--changeset vinafood:synchronisation:002-registres-parametres-purge
-- VF-40 (EF-38, EF-58, ENF-15 ; ADR 0168) : nouveaux types de saisie rejouée (registres de production et de congélation, lots) ;
-- paramètres du tenant versionnés et modifiables par l'administration (ADR 0040), l'auteur étant absent pour une ligne antérieure au
-- suivi des versions ; purge planifiée du journal des clés au-delà de la fenêtre hors ligne (seule suppression admise).
ALTER TABLE synchronisation.operation DROP CONSTRAINT operation_type_ck;
ALTER TABLE synchronisation.operation ADD CONSTRAINT operation_type_ck CHECK (type IN ('CONSTAT_RECEPTION', 'COMPTE_INVENTAIRE',
    'PRODUCTION_REPAS', 'SURPLUS_REPAS', 'CONGELATION_SURPLUS', 'SORTIE_CONGELATION', 'INSCRIPTION_LOT'));
ALTER TABLE synchronisation.parametres ADD COLUMN version BIGINT NOT NULL DEFAULT 1;
ALTER TABLE synchronisation.parametres ADD COLUMN modifie_par VARCHAR(255);
ALTER TABLE synchronisation.parametres ADD COLUMN modifie_le TIMESTAMPTZ NOT NULL DEFAULT now();
ALTER TABLE synchronisation.parametres ALTER COLUMN version DROP DEFAULT;
ALTER TABLE synchronisation.parametres ALTER COLUMN modifie_le DROP DEFAULT;
ALTER TABLE synchronisation.parametres ADD CONSTRAINT parametres_version_ck CHECK (version >= 1);
GRANT INSERT, UPDATE ON synchronisation.parametres TO ${role_application};
GRANT DELETE ON synchronisation.operation TO ${role_application};
--rollback REVOKE DELETE ON synchronisation.operation FROM ${role_application};
--rollback REVOKE INSERT, UPDATE ON synchronisation.parametres FROM ${role_application};
--rollback ALTER TABLE synchronisation.parametres DROP CONSTRAINT parametres_version_ck, DROP COLUMN modifie_le, DROP COLUMN modifie_par, DROP COLUMN version;
--rollback ALTER TABLE synchronisation.operation DROP CONSTRAINT operation_type_ck;
--rollback ALTER TABLE synchronisation.operation ADD CONSTRAINT operation_type_ck CHECK (type IN ('CONSTAT_RECEPTION', 'COMPTE_INVENTAIRE'));
