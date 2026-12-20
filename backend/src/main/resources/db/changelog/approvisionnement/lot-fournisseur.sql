--liquibase formatted sql

--changeset vinafood:approvisionnement:vf55-constat-lot-fournisseur
-- VF-55 (EF-39, EF-41) : le numéro de lot du fournisseur inscrit au constat d'un article est conservé (traçabilité, rappels de
-- produits) puis porté au lot d'inventaire créé à l'attestation. Colonne facultative : les constats antérieurs restent sans lot.
ALTER TABLE approvisionnement.constat_reception ADD COLUMN numero_lot VARCHAR(40);
ALTER TABLE approvisionnement.constat_reception ADD CONSTRAINT constat_reception_numero_lot_ck
    CHECK (numero_lot IS NULL OR numero_lot ~ '^[A-Za-z0-9][A-Za-z0-9 ._/-]{0,39}$');
--rollback ALTER TABLE approvisionnement.constat_reception DROP COLUMN numero_lot;
