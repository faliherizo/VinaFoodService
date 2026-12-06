--liquibase formatted sql

--changeset vinafood:finance:001-transferts-charges-internes
-- VF-23 (EF-54 ; ADR 0134, ADR 0135) : transactions intersites. Un transfert (denrées ou production centralisée) va d'un site
-- émetteur à un autre site du tenant ; à approuver au-delà du seuil du tenant, il est expédié (sortie de l'inventaire de l'émetteur,
-- valeur figée), puis reçu (quantités confirmées, entrée à l'inventaire du bénéficiaire) ; la réception inscrit la charge interne au
-- site bénéficiaire. Les charges internes sont en AJOUT SEUL (SELECT, INSERT) ; des lignes, seules la valorisation (à l'expédition)
-- et la quantité reçue se mettent à jour. Sites, denrées, mets, unités et types de charge : références logiques vers organisation,
-- catalogue, recette et referentiel, sans clé étrangère entre modules ; le nom de l'objet est retenu tel qu'à l'envoi.
CREATE SCHEMA IF NOT EXISTS finance;
CREATE TABLE finance.transfert (
    locataire_id         UUID           NOT NULL,
    id                   UUID           NOT NULL,
    numero               VARCHAR(20)    NOT NULL,
    nature               VARCHAR(30)    NOT NULL,
    site_emetteur_id     UUID           NOT NULL,
    site_beneficiaire_id UUID           NOT NULL,
    type_charge_id       UUID           NOT NULL,
    etat                 VARCHAR(20)    NOT NULL,
    version              BIGINT         NOT NULL,
    envoye_par           VARCHAR(255)   NOT NULL,
    envoye_le            TIMESTAMPTZ    NOT NULL,
    modifie_par          VARCHAR(255)   NOT NULL,
    modifie_le           TIMESTAMPTZ    NOT NULL,
    decide_par           VARCHAR(255),
    decide_le            TIMESTAMPTZ,
    motif_refus          VARCHAR(500),
    expedie_le           TIMESTAMPTZ,
    recu_par             VARCHAR(255),
    recu_le              TIMESTAMPTZ,
    motif_ecart          VARCHAR(500),
    CONSTRAINT transfert_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT transfert_numero_uk UNIQUE (locataire_id, numero),
    CONSTRAINT transfert_nature_ck CHECK (nature IN ('DENREES', 'PRODUCTION_CENTRALISEE')),
    CONSTRAINT transfert_etat_ck CHECK (etat IN ('A_APPROUVER', 'EN_TRANSIT', 'RECU', 'REFUSE')),
    CONSTRAINT transfert_sites_ck CHECK (site_emetteur_id <> site_beneficiaire_id),
    CONSTRAINT transfert_version_ck CHECK (version >= 0),
    -- Un transfert en transit ou reçu est sorti de l'inventaire de l'émetteur ; un transfert à approuver ou refusé ne l'est pas.
    CONSTRAINT transfert_expedition_ck CHECK ((etat IN ('EN_TRANSIT', 'RECU')) = (expedie_le IS NOT NULL)),
    CONSTRAINT transfert_refus_ck CHECK ((etat = 'REFUSE') = (motif_refus IS NOT NULL)),
    CONSTRAINT transfert_reception_ck CHECK ((etat = 'RECU') = (recu_le IS NOT NULL) AND (recu_le IS NULL) = (recu_par IS NULL)),
    CONSTRAINT transfert_decision_ck CHECK ((decide_le IS NULL) = (decide_par IS NULL))
);
CREATE INDEX transfert_emetteur_ix ON finance.transfert (locataire_id, site_emetteur_id, envoye_le DESC, id);
CREATE INDEX transfert_beneficiaire_ix ON finance.transfert (locataire_id, site_beneficiaire_id, envoye_le DESC, id);
CREATE TABLE finance.ligne_transfert (
    locataire_id   UUID           NOT NULL,
    transfert_id   UUID           NOT NULL,
    rang           SMALLINT       NOT NULL,
    objet_id       UUID           NOT NULL,
    objet_nom      VARCHAR(200)   NOT NULL,
    unite_id       UUID,
    quantite       NUMERIC(14, 3) NOT NULL,
    cout_unitaire  NUMERIC(14, 6) NOT NULL,
    valeur         NUMERIC(14, 2) NOT NULL,
    quantite_recue NUMERIC(14, 3),
    CONSTRAINT ligne_transfert_pk PRIMARY KEY (locataire_id, transfert_id, rang),
    CONSTRAINT ligne_transfert_fk FOREIGN KEY (locataire_id, transfert_id) REFERENCES finance.transfert (locataire_id, id),
    CONSTRAINT ligne_transfert_objet_uk UNIQUE (locataire_id, transfert_id, objet_id),
    CONSTRAINT ligne_transfert_rang_ck CHECK (rang BETWEEN 1 AND 100),
    CONSTRAINT ligne_transfert_quantite_ck CHECK (quantite > 0 AND quantite <= 1000000),
    CONSTRAINT ligne_transfert_recue_ck CHECK (quantite_recue IS NULL OR quantite_recue BETWEEN 0 AND quantite),
    CONSTRAINT ligne_transfert_valeur_ck CHECK (cout_unitaire >= 0 AND valeur >= 0)
);
CREATE TABLE finance.charge_interne (
    locataire_id    UUID           NOT NULL,
    id              UUID           NOT NULL,
    transfert_id    UUID           NOT NULL,
    site_id         UUID           NOT NULL,
    site_origine_id UUID           NOT NULL,
    type_charge_id  UUID           NOT NULL,
    montant         NUMERIC(14, 2) NOT NULL,
    inscrite_par    VARCHAR(255)   NOT NULL,
    inscrite_le     TIMESTAMPTZ    NOT NULL,
    CONSTRAINT charge_interne_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT charge_interne_transfert_fk FOREIGN KEY (locataire_id, transfert_id) REFERENCES finance.transfert (locataire_id, id),
    -- Une seule charge par transfert : deux réceptions simultanées, la seconde est refusée.
    CONSTRAINT charge_interne_transfert_uk UNIQUE (locataire_id, transfert_id),
    CONSTRAINT charge_interne_montant_ck CHECK (montant >= 0)
);
CREATE INDEX charge_interne_site_ix ON finance.charge_interne (locataire_id, site_id, inscrite_le DESC);
CREATE TABLE finance.compteur_transfert (
    locataire_id UUID    NOT NULL,
    annee        INTEGER NOT NULL,
    dernier      INTEGER NOT NULL,
    CONSTRAINT compteur_transfert_pk PRIMARY KEY (locataire_id, annee),
    CONSTRAINT compteur_transfert_ck CHECK (dernier BETWEEN 1 AND 9999)
);
CREATE TABLE finance.parametres (
    locataire_id      UUID           NOT NULL,
    seuil_approbation NUMERIC(14, 2),
    version           BIGINT         NOT NULL,
    modifie_par       VARCHAR(255)   NOT NULL,
    modifie_le        TIMESTAMPTZ    NOT NULL,
    CONSTRAINT parametres_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_seuil_ck CHECK (seuil_approbation IS NULL OR seuil_approbation BETWEEN 0 AND 10000000),
    CONSTRAINT parametres_version_ck CHECK (version >= 1)
);
ALTER TABLE finance.transfert ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.transfert FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.transfert
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.ligne_transfert ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.ligne_transfert FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.ligne_transfert
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.charge_interne ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.charge_interne FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.charge_interne
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.compteur_transfert ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.compteur_transfert FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.compteur_transfert
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.parametres ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.parametres FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.parametres
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA finance TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON finance.transfert, finance.compteur_transfert, finance.parametres TO ${role_application};
GRANT SELECT, INSERT ON finance.ligne_transfert, finance.charge_interne TO ${role_application};
GRANT UPDATE (cout_unitaire, valeur, quantite_recue) ON finance.ligne_transfert TO ${role_application};
--rollback DROP SCHEMA finance CASCADE;
