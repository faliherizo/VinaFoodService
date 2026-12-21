--liquibase formatted sql

--changeset vinafood:locataire:009-colonnes-fournisseur-identite
-- VF-69 (ADR 0036, ADR 0189) : champs du fournisseur d'identité que filtrent la reconnaissance d'un émetteur et la page de connexion,
-- sortis du document JSON pour être cherchés en HQL. Colonnes calculées par la base : les lignes existantes sont reprises à l'ajout, et
-- une version antérieure de l'application, qui n'écrit que le document, ne peut pas les laisser en retard pendant un déploiement.
-- L'index sur l'expression JSON (008) reste jusqu'au retrait de cette version : elle cherche encore par lui.
ALTER TABLE locataire.locataire
    ADD COLUMN fournisseur_emetteur    TEXT GENERATED ALWAYS AS (fournisseur_identite ->> 'emetteur') STORED,
    ADD COLUMN fournisseur_est_actif   BOOLEAN NOT NULL
        GENERATED ALWAYS AS (coalesce(fournisseur_identite ->> 'estActif', 'false') = 'true') STORED,
    ADD COLUMN fournisseur_est_visible BOOLEAN NOT NULL
        GENERATED ALWAYS AS (coalesce(fournisseur_identite ->> 'estVisibleAuChoix', 'false') = 'true') STORED;
CREATE UNIQUE INDEX locataire_fournisseur_emetteur_uk ON locataire.locataire (fournisseur_emetteur);
--rollback DROP INDEX locataire.locataire_fournisseur_emetteur_uk;
--rollback ALTER TABLE locataire.locataire DROP COLUMN fournisseur_est_visible, DROP COLUMN fournisseur_est_actif, DROP COLUMN fournisseur_emetteur;
