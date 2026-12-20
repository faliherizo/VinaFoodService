--liquibase formatted sql

--changeset vinafood:finance:vf48-source-traiteur
-- VF-48 (EF-51, EF-57 ; ADR 0176) : un service de traiteur servi est imputé au budget de son site, source « TRAITEUR » ; le fait
-- est la demande servie. La file de reprise des imputations (ADR 0169) l'admet aussi.
ALTER TABLE finance.ecriture DROP CONSTRAINT ecriture_source_ck;
ALTER TABLE finance.ecriture ADD CONSTRAINT ecriture_source_ck
    CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE', 'TRAITEUR'));
ALTER TABLE finance.imputation_en_echec DROP CONSTRAINT imputation_en_echec_source_ck;
ALTER TABLE finance.imputation_en_echec ADD CONSTRAINT imputation_en_echec_source_ck
    CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE', 'TRAITEUR'));
--rollback ALTER TABLE finance.imputation_en_echec DROP CONSTRAINT imputation_en_echec_source_ck;
--rollback ALTER TABLE finance.imputation_en_echec ADD CONSTRAINT imputation_en_echec_source_ck CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE'));
--rollback ALTER TABLE finance.ecriture DROP CONSTRAINT ecriture_source_ck;
--rollback ALTER TABLE finance.ecriture ADD CONSTRAINT ecriture_source_ck CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE'));
