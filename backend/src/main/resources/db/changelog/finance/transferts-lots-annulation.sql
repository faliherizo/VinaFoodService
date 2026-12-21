--liquibase formatted sql

--changeset vinafood:finance:vf58-transferts-lots-annulation
-- VF-58 (EF-54, EF-34 ; ADR 0185) : lots et péremption dans les transferts ; annulation d'un transfert en transit. 1) Chaque ligne
-- d'un transfert de denrées porte ses parts de lots : désignées à l'envoi (lot et quantité), puis remplacées à l'expédition par les
-- lots réellement sortis avec leur traçabilité (numéro du fournisseur, péremption, jour de congélation) ; leur somme ne dépasse
-- jamais la quantité de la ligne (le reste voyage hors lot). 2) Un transfert en transit peut être annulé (émetteur) ou refusé à
-- l'arrivée (bénéficiaire), avec un motif : l'état ANNULE, déjà expédié, garde qui, quand et pourquoi.
ALTER TABLE finance.transfert DROP CONSTRAINT transfert_etat_ck;
ALTER TABLE finance.transfert ADD CONSTRAINT transfert_etat_ck CHECK (etat IN ('A_APPROUVER', 'EN_TRANSIT', 'RECU', 'REFUSE', 'ANNULE'));
ALTER TABLE finance.transfert DROP CONSTRAINT transfert_expedition_ck;
ALTER TABLE finance.transfert ADD CONSTRAINT transfert_expedition_ck
    CHECK ((etat IN ('EN_TRANSIT', 'RECU', 'ANNULE')) = (expedie_le IS NOT NULL));
ALTER TABLE finance.transfert ADD COLUMN annule_par VARCHAR(255);
ALTER TABLE finance.transfert ADD COLUMN annule_le TIMESTAMPTZ;
ALTER TABLE finance.transfert ADD COLUMN motif_annulation VARCHAR(500);
ALTER TABLE finance.transfert ADD CONSTRAINT transfert_annulation_ck
    CHECK ((etat = 'ANNULE') = (annule_le IS NOT NULL) AND (annule_le IS NULL) = (annule_par IS NULL)
        AND (annule_le IS NULL) = (motif_annulation IS NULL));
CREATE TABLE finance.lot_transfert (
    locataire_id UUID           NOT NULL,
    transfert_id UUID           NOT NULL,
    rang         INTEGER        NOT NULL,
    ordre        INTEGER        NOT NULL,
    lot_id       UUID           NOT NULL,
    numero       VARCHAR(40),
    peremption   DATE,
    congele_le   DATE,
    quantite     NUMERIC(14, 3) NOT NULL,
    CONSTRAINT lot_transfert_pk PRIMARY KEY (locataire_id, transfert_id, rang, ordre),
    CONSTRAINT lot_transfert_ligne_fk FOREIGN KEY (locataire_id, transfert_id, rang)
        REFERENCES finance.ligne_transfert (locataire_id, transfert_id, rang),
    CONSTRAINT lot_transfert_lot_uk UNIQUE (locataire_id, transfert_id, rang, lot_id),
    CONSTRAINT lot_transfert_ordre_ck CHECK (ordre BETWEEN 1 AND 100),
    CONSTRAINT lot_transfert_quantite_ck CHECK (quantite > 0 AND quantite <= 1000000)
);
ALTER TABLE finance.lot_transfert ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.lot_transfert FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.lot_transfert
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
-- Les parts désignées sont remplacées par les lots sortis à l'expédition : DELETE puis INSERT, dans la transaction du suivi.
GRANT SELECT, INSERT, DELETE ON finance.lot_transfert TO ${role_application};
--rollback DROP TABLE finance.lot_transfert; ALTER TABLE finance.transfert DROP CONSTRAINT transfert_annulation_ck; ALTER TABLE finance.transfert DROP COLUMN motif_annulation; ALTER TABLE finance.transfert DROP COLUMN annule_le; ALTER TABLE finance.transfert DROP COLUMN annule_par; ALTER TABLE finance.transfert DROP CONSTRAINT transfert_expedition_ck; ALTER TABLE finance.transfert ADD CONSTRAINT transfert_expedition_ck CHECK ((etat IN ('EN_TRANSIT', 'RECU')) = (expedie_le IS NOT NULL)); ALTER TABLE finance.transfert DROP CONSTRAINT transfert_etat_ck; ALTER TABLE finance.transfert ADD CONSTRAINT transfert_etat_ck CHECK (etat IN ('A_APPROUVER', 'EN_TRANSIT', 'RECU', 'REFUSE'));
