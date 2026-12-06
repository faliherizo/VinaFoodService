--liquibase formatted sql

--changeset vinafood:inventaire:002-lots-congelation splitStatements:false
-- VF-12 (EF-34, EF-44 ; ADR 0132, ADR 0133) : lots et leurs imputations (quantité restante = somme des imputations), registre de
-- congélation et ses retraits ; les quatre tables en AJOUT SEUL (SELECT, INSERT pour le rôle applicatif). Site, denrée, unité,
-- lieu de stockage, durée de conservation et surplus : références logiques vers organisation, catalogue, referentiel et production.
CREATE TABLE inventaire.lot (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    site_id      UUID         NOT NULL,
    denree_id    UUID         NOT NULL,
    unite_id     UUID         NOT NULL,
    numero       VARCHAR(40),
    peremption   DATE,
    lieu_id      UUID,
    congele_le   DATE,
    parent_id    UUID,
    cree_par     VARCHAR(255) NOT NULL,
    cree_le      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT lot_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT lot_identifiable_ck CHECK (peremption IS NOT NULL OR numero IS NOT NULL),
    CONSTRAINT lot_congele_ck CHECK (congele_le IS NULL OR peremption IS NOT NULL),
    CONSTRAINT lot_parent_fk FOREIGN KEY (locataire_id, parent_id) REFERENCES inventaire.lot (locataire_id, id)
);
CREATE INDEX lot_denree_ix ON inventaire.lot (locataire_id, site_id, denree_id);
CREATE INDEX lot_peremption_ix ON inventaire.lot (locataire_id, site_id, peremption);
CREATE TABLE inventaire.imputation_lot (
    locataire_id UUID           NOT NULL,
    id           UUID           NOT NULL DEFAULT gen_random_uuid(),
    lot_id       UUID           NOT NULL,
    quantite     NUMERIC(14, 3) NOT NULL,
    raison       VARCHAR(12)    NOT NULL,
    mouvement_id UUID,
    auteur       VARCHAR(255)   NOT NULL,
    survenu_le   TIMESTAMPTZ    NOT NULL,
    CONSTRAINT imputation_lot_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT imputation_lot_lot_fk FOREIGN KEY (locataire_id, lot_id) REFERENCES inventaire.lot (locataire_id, id),
    CONSTRAINT imputation_lot_quantite_ck CHECK (quantite <> 0),
    CONSTRAINT imputation_lot_raison_ck CHECK (raison IN ('CREATION', 'MOUVEMENT', 'CONGELATION')),
    CONSTRAINT imputation_lot_mouvement_ck CHECK (raison <> 'MOUVEMENT' OR mouvement_id IS NOT NULL)
);
CREATE INDEX imputation_lot_lot_ix ON inventaire.imputation_lot (locataire_id, lot_id);
CREATE TABLE inventaire.congelation (
    locataire_id          UUID           NOT NULL,
    id                    UUID           NOT NULL,
    site_id               UUID           NOT NULL,
    type_produit          VARCHAR(10)    NOT NULL,
    nom_produit           VARCHAR(255)   NOT NULL,
    denree_id             UUID,
    lot_id                UUID,
    surplus_id            UUID,
    quantite              NUMERIC(14, 3) NOT NULL,
    unite_id              UUID,
    congele_le            DATE           NOT NULL,
    duree_id              UUID           NOT NULL,
    duree_code            VARCHAR(20)    NOT NULL,
    lieu_id               UUID           NOT NULL,
    nom_lieu              VARCHAR(255)   NOT NULL,
    precision_emplacement VARCHAR(60),
    utiliser_au_plus_tard DATE           NOT NULL,
    auteur                VARCHAR(255)   NOT NULL,
    enregistre_le         TIMESTAMPTZ    NOT NULL,
    CONSTRAINT congelation_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT congelation_lot_fk FOREIGN KEY (locataire_id, lot_id) REFERENCES inventaire.lot (locataire_id, id),
    CONSTRAINT congelation_type_ck CHECK ((type_produit = 'DENREE' AND denree_id IS NOT NULL AND lot_id IS NOT NULL
        AND unite_id IS NOT NULL AND surplus_id IS NULL)
        OR (type_produit = 'SURPLUS' AND surplus_id IS NOT NULL AND denree_id IS NULL AND lot_id IS NULL AND unite_id IS NULL)),
    CONSTRAINT congelation_quantite_ck CHECK (quantite > 0),
    CONSTRAINT congelation_limite_ck CHECK (utiliser_au_plus_tard > congele_le)
);
CREATE INDEX congelation_site_ix ON inventaire.congelation (locataire_id, site_id, utiliser_au_plus_tard);
CREATE INDEX congelation_surplus_ix ON inventaire.congelation (locataire_id, surplus_id) WHERE surplus_id IS NOT NULL;
CREATE TABLE inventaire.retrait_congelation (
    locataire_id   UUID           NOT NULL,
    id             UUID           NOT NULL,
    congelation_id UUID           NOT NULL,
    quantite       NUMERIC(14, 3) NOT NULL,
    auteur         VARCHAR(255)   NOT NULL,
    retire_le      TIMESTAMPTZ    NOT NULL,
    CONSTRAINT retrait_congelation_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT retrait_congelation_fk FOREIGN KEY (locataire_id, congelation_id) REFERENCES inventaire.congelation (locataire_id, id),
    CONSTRAINT retrait_congelation_quantite_ck CHECK (quantite > 0)
);
CREATE INDEX retrait_congelation_ix ON inventaire.retrait_congelation (locataire_id, congelation_id);
ALTER TABLE inventaire.lot ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventaire.lot FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON inventaire.lot
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE inventaire.imputation_lot ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventaire.imputation_lot FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON inventaire.imputation_lot
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE inventaire.congelation ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventaire.congelation FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON inventaire.congelation
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE inventaire.retrait_congelation ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventaire.retrait_congelation FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON inventaire.retrait_congelation
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
-- Délai d'échéance du tenant (jours) : un lot ou un produit congelé approche de son échéance au plus tard aujourd'hui + ce délai.
ALTER TABLE inventaire.parametres ADD COLUMN delai_echeance INTEGER NOT NULL DEFAULT 3;
ALTER TABLE inventaire.parametres ADD CONSTRAINT parametres_delai_ck CHECK (delai_echeance BETWEEN 1 AND 90);
GRANT SELECT, INSERT ON inventaire.lot TO ${role_application};
GRANT SELECT, INSERT ON inventaire.imputation_lot TO ${role_application};
GRANT SELECT, INSERT ON inventaire.congelation TO ${role_application};
GRANT SELECT, INSERT ON inventaire.retrait_congelation TO ${role_application};
GRANT UPDATE (delai_echeance) ON inventaire.parametres TO ${role_application};
--rollback DROP TABLE inventaire.retrait_congelation; DROP TABLE inventaire.congelation; DROP TABLE inventaire.imputation_lot; DROP TABLE inventaire.lot; ALTER TABLE inventaire.parametres DROP COLUMN delai_echeance;
