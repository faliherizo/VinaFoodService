--liquibase formatted sql

--changeset vinafood:finance:005-unicite-demande-en-cours
-- VF-41 (EF-43 ; ADR 0169) : chaque ligne figée porte la facture de sa demande et n'est en cours que si sa demande n'est pas refusée ;
-- l'index unique partiel garantit qu'une ligne de facture n'est réclamée que par une seule demande en cours, même entre deux
-- préparations simultanées. Inclus après les jeux de démonstration et de volume, dont il reprend les lignes.
UPDATE finance.ligne_ajustement l SET facture_id = d.facture_id, en_cours = (d.etat <> 'REFUSEE')
    FROM finance.demande_ajustement d WHERE d.locataire_id = l.locataire_id AND d.id = l.demande_id AND l.facture_id IS NULL;
ALTER TABLE finance.ligne_ajustement ALTER COLUMN facture_id SET NOT NULL;
ALTER TABLE finance.ligne_ajustement ADD CONSTRAINT ligne_ajustement_facture_fk FOREIGN KEY (locataire_id, facture_id)
    REFERENCES finance.facture (locataire_id, id);
CREATE UNIQUE INDEX ligne_ajustement_en_cours_uk ON finance.ligne_ajustement (locataire_id, facture_id, denree_id) WHERE en_cours;
--rollback DROP INDEX finance.ligne_ajustement_en_cours_uk;
--rollback ALTER TABLE finance.ligne_ajustement DROP CONSTRAINT ligne_ajustement_facture_fk;
--rollback ALTER TABLE finance.ligne_ajustement ALTER COLUMN facture_id DROP NOT NULL;
