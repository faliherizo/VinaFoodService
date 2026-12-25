--liquibase formatted sql

--changeset vinafood:finance:vf97-contrepassation-reponse
-- VF-97 (EF-40, EF-43, EF-51 ; ADR 0209) : la réponse du fournisseur contrepasse au journal la part refusée d'une demande (source
-- « REPONSE », fait = la demande) ; la file de reprise des imputations l'admet aussi. Une acceptation partielle garde le montant
-- accepté, strictement entre 0 et le montant demandé, sur une demande acceptée ou réglée. Aucune table nouvelle : la RLS forcée des
-- trois tables est inchangée.
ALTER TABLE finance.ecriture DROP CONSTRAINT ecriture_source_ck;
ALTER TABLE finance.ecriture ADD CONSTRAINT ecriture_source_ck
    CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE', 'TRAITEUR', 'REPONSE'));
ALTER TABLE finance.imputation_en_echec DROP CONSTRAINT imputation_en_echec_source_ck;
ALTER TABLE finance.imputation_en_echec ADD CONSTRAINT imputation_en_echec_source_ck
    CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE', 'TRAITEUR', 'REPONSE'));
ALTER TABLE finance.demande_ajustement ADD COLUMN reponse_montant_accepte NUMERIC(14, 2);
ALTER TABLE finance.demande_ajustement ADD CONSTRAINT demande_ajustement_montant_accepte_ck
    CHECK (reponse_montant_accepte IS NULL
        OR reponse_montant_accepte > 0 AND reponse_montant_accepte < montant AND etat IN ('ACCEPTEE', 'REGLEE'));
GRANT UPDATE (reponse_montant_accepte) ON finance.demande_ajustement TO ${role_application};
--rollback ALTER TABLE finance.demande_ajustement DROP COLUMN reponse_montant_accepte;
--rollback ALTER TABLE finance.imputation_en_echec DROP CONSTRAINT imputation_en_echec_source_ck;
--rollback ALTER TABLE finance.imputation_en_echec ADD CONSTRAINT imputation_en_echec_source_ck CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE', 'TRAITEUR'));
--rollback ALTER TABLE finance.ecriture DROP CONSTRAINT ecriture_source_ck;
--rollback ALTER TABLE finance.ecriture ADD CONSTRAINT ecriture_source_ck CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE', 'TRAITEUR'));
