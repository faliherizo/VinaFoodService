--liquibase formatted sql

--changeset vinafood:finance:006-devise-de-tenue
--preconditions onFail:HALT onError:HALT
--precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM finance.facture WHERE devise <> 'CAD'
-- VF-44 (EF-43, EF-51, EF-52 ; ADR 0172) : devise de tenue du tenant et taux de change datés. 1) La devise de tenue est un paramètre
-- financier, CAD par défaut. 2) Les taux de change sont un référentiel du tenant en AJOUT SEUL (SELECT, INSERT) : le dernier ajouté
-- fait foi pour une même devise et une même date d'effet. 3) Chaque facture enregistre le taux appliqué vers la devise de tenue et
-- chaque ligne son montant converti. Les factures déjà saisies l'ont été en CAD, devise de tenue de tous les tenants jusqu'ici : elles
-- reçoivent le taux 1. La précondition arrête la migration si une facture existante est dans une autre devise, plutôt que de la
-- convertir en silence. Inclus après les jeux de démonstration et de volume, dont il reprend les factures.
ALTER TABLE finance.parametres ADD COLUMN devise_tenue CHAR(3) NOT NULL DEFAULT 'CAD';
ALTER TABLE finance.parametres ADD CONSTRAINT parametres_devise_tenue_ck CHECK (devise_tenue ~ '^[A-Z]{3}$');
CREATE TABLE finance.taux_change (
    locataire_id UUID           NOT NULL,
    id           UUID           NOT NULL,
    devise       CHAR(3)        NOT NULL,
    date_effet   DATE           NOT NULL,
    taux         NUMERIC(20, 10) NOT NULL,
    source       VARCHAR(10)    NOT NULL,
    saisi_par    VARCHAR(255)   NOT NULL,
    saisi_le     TIMESTAMPTZ    NOT NULL,
    CONSTRAINT taux_change_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT taux_change_devise_ck CHECK (devise ~ '^[A-Z]{3}$'),
    CONSTRAINT taux_change_taux_ck CHECK (taux > 0 AND taux <= 1000000),
    CONSTRAINT taux_change_source_ck CHECK (source IN ('SAISIE', 'COMPTABLE'))
);
CREATE INDEX taux_change_vigueur_ix ON finance.taux_change (locataire_id, devise, date_effet DESC, saisi_le DESC);
ALTER TABLE finance.taux_change ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.taux_change FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.taux_change
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON finance.taux_change TO ${role_application};
ALTER TABLE finance.facture ADD COLUMN devise_tenue CHAR(3);
ALTER TABLE finance.facture ADD COLUMN taux NUMERIC(20, 10);
ALTER TABLE finance.facture ADD COLUMN taux_date_effet DATE;
UPDATE finance.facture SET devise_tenue = devise, taux = 1, taux_date_effet = date_facture WHERE devise_tenue IS NULL;
ALTER TABLE finance.facture ALTER COLUMN devise_tenue SET NOT NULL;
ALTER TABLE finance.facture ALTER COLUMN taux SET NOT NULL;
ALTER TABLE finance.facture ALTER COLUMN taux_date_effet SET NOT NULL;
ALTER TABLE finance.facture ADD CONSTRAINT facture_taux_ck CHECK (devise_tenue ~ '^[A-Z]{3}$' AND taux > 0
    AND (devise <> devise_tenue OR taux = 1) AND taux_date_effet <= date_facture);
ALTER TABLE finance.ligne_facture ADD COLUMN montant_tenue NUMERIC(14, 2);
UPDATE finance.ligne_facture SET montant_tenue = ROUND(quantite * prix, 2) WHERE montant_tenue IS NULL;
ALTER TABLE finance.ligne_facture ALTER COLUMN montant_tenue SET NOT NULL;
--rollback ALTER TABLE finance.ligne_facture DROP COLUMN montant_tenue;
--rollback ALTER TABLE finance.facture DROP CONSTRAINT facture_taux_ck;
--rollback ALTER TABLE finance.facture DROP COLUMN taux_date_effet, DROP COLUMN taux, DROP COLUMN devise_tenue;
--rollback DROP TABLE finance.taux_change;
--rollback ALTER TABLE finance.parametres DROP CONSTRAINT parametres_devise_tenue_ck, DROP COLUMN devise_tenue;
