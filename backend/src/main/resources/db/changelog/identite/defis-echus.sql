--liquibase formatted sql

--changeset vinafood:identite:008-defis-echus
-- VM-06 (ADR 0045) : les défis du second facteur expirés ou épuisés sont retirés au refus et par la purge planifiée, tenant par
-- tenant ; l'index les trouve sans parcourir la table.
CREATE INDEX defi_second_facteur_expire_ix ON identite.defi_second_facteur (locataire_id, expire_le);
--rollback DROP INDEX identite.defi_second_facteur_expire_ix;
