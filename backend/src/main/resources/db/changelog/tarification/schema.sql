--liquibase formatted sql

--changeset vinafood:tarification:001-prix-listes-contrats
-- VF-03 (EF-09, EF-43, ADR 0112) : listes de prix chargées, prix en AJOUT SEUL, quarantaine, contrats d'approvisionnement et
-- seuil de variation du tenant. Fournisseur, article, denrée et site : références logiques vers organisation et catalogue,
-- sans clé étrangère entre modules. Montants NUMERIC(14, 4) dans la devise unique du tenant. Aucun DELETE n'est accordé au rôle
-- applicatif : un prix, une ligne, un prix convenu ne disparaissent jamais.
CREATE SCHEMA IF NOT EXISTS tarification;
CREATE TABLE tarification.parametres_tarification (
    locataire_id    UUID         NOT NULL,
    seuil_variation INTEGER      NOT NULL,
    version         BIGINT       NOT NULL,
    modifie_par     VARCHAR(255) NOT NULL,
    modifie_le      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_tarification_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_tarification_seuil_ck CHECK (seuil_variation BETWEEN 1 AND 1000),
    CONSTRAINT parametres_tarification_version_ck CHECK (version >= 0)
);
CREATE TABLE tarification.liste_prix (
    locataire_id   UUID         NOT NULL,
    id             UUID         NOT NULL,
    fournisseur_id UUID         NOT NULL,
    en_vigueur_le  DATE         NOT NULL,
    source         VARCHAR(10)  NOT NULL,
    etat           VARCHAR(10)  NOT NULL,
    nombre_lignes  INTEGER      NOT NULL,
    en_quarantaine INTEGER      NOT NULL,
    en_erreur      INTEGER      NOT NULL,
    charge_par     VARCHAR(255) NOT NULL,
    charge_le      TIMESTAMPTZ  NOT NULL,
    version        BIGINT       NOT NULL DEFAULT 0,
    modifie_par    VARCHAR(255) NOT NULL,
    modifie_le     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT liste_prix_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT liste_prix_source_ck CHECK (source IN ('FICHIER', 'API')),
    CONSTRAINT liste_prix_etat_ck CHECK (etat IN ('APPLIQUEE', 'EN_EXAMEN', 'REJETEE')),
    CONSTRAINT liste_prix_compteurs_ck CHECK (nombre_lignes BETWEEN 0 AND 5000 AND en_quarantaine >= 0 AND en_erreur >= 0),
    CONSTRAINT liste_prix_version_ck CHECK (version >= 0)
);
CREATE INDEX liste_prix_recentes_ix ON tarification.liste_prix (locataire_id, en_vigueur_le DESC, charge_le DESC);
CREATE INDEX liste_prix_fournisseur_ix ON tarification.liste_prix (locataire_id, fournisseur_id, en_vigueur_le);
CREATE INDEX liste_prix_etat_ix ON tarification.liste_prix (locataire_id, etat);
CREATE TABLE tarification.ligne_liste_prix (
    locataire_id UUID          NOT NULL,
    liste_id     UUID          NOT NULL,
    numero       INTEGER       NOT NULL,
    code_produit VARCHAR(40)   NOT NULL,
    prix_saisi   VARCHAR(40)   NOT NULL,
    article_id   UUID,
    denree_id    UUID,
    designation  VARCHAR(150),
    format       VARCHAR(100),
    prix         NUMERIC(14, 4),
    ancien_prix  NUMERIC(14, 4),
    variation    NUMERIC(9, 1),
    statut       VARCHAR(15)   NOT NULL,
    motif        VARCHAR(200),
    examine_par  VARCHAR(255),
    examine_le   TIMESTAMPTZ,
    CONSTRAINT ligne_liste_prix_pk PRIMARY KEY (locataire_id, liste_id, numero),
    CONSTRAINT ligne_liste_prix_liste_fk FOREIGN KEY (locataire_id, liste_id) REFERENCES tarification.liste_prix (locataire_id, id),
    CONSTRAINT ligne_liste_prix_statut_ck CHECK (statut IN ('APPLIQUEE', 'EN_QUARANTAINE', 'ACCEPTEE', 'REJETEE', 'EN_ERREUR')),
    CONSTRAINT ligne_liste_prix_reconnue_ck CHECK ((statut = 'EN_ERREUR') = (article_id IS NULL)),
    CONSTRAINT ligne_liste_prix_prix_ck CHECK (prix > 0 AND prix <= 1000000 AND ancien_prix > 0)
);
CREATE INDEX ligne_liste_prix_statut_ix ON tarification.ligne_liste_prix (locataire_id, statut);
CREATE TABLE tarification.erreur_ligne_prix (
    locataire_id UUID        NOT NULL,
    liste_id     UUID        NOT NULL,
    numero       INTEGER     NOT NULL,
    rang         INTEGER     NOT NULL,
    colonne      VARCHAR(20),
    code         VARCHAR(80) NOT NULL,
    CONSTRAINT erreur_ligne_prix_pk PRIMARY KEY (locataire_id, liste_id, numero, rang),
    CONSTRAINT erreur_ligne_prix_ligne_fk FOREIGN KEY (locataire_id, liste_id, numero)
        REFERENCES tarification.ligne_liste_prix (locataire_id, liste_id, numero)
);
-- Prix en ajout seul : le prix en vigueur d'un article à un jour est le dernier entré en vigueur au plus tard ce jour, et à date
-- égale le dernier ajouté (rang croissant).
CREATE TABLE tarification.prix (
    locataire_id   UUID           NOT NULL,
    id             UUID           NOT NULL,
    rang           BIGINT         GENERATED ALWAYS AS IDENTITY,
    article_id     UUID           NOT NULL,
    fournisseur_id UUID           NOT NULL,
    denree_id      UUID           NOT NULL,
    montant        NUMERIC(14, 4) NOT NULL,
    en_vigueur_le  DATE           NOT NULL,
    source         VARCHAR(10)    NOT NULL,
    liste_id       UUID           NOT NULL,
    numero_ligne   INTEGER        NOT NULL,
    cree_par       VARCHAR(255)   NOT NULL,
    cree_le        TIMESTAMPTZ    NOT NULL,
    CONSTRAINT prix_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT prix_ligne_uk UNIQUE (locataire_id, liste_id, numero_ligne),
    CONSTRAINT prix_ligne_fk FOREIGN KEY (locataire_id, liste_id, numero_ligne)
        REFERENCES tarification.ligne_liste_prix (locataire_id, liste_id, numero),
    CONSTRAINT prix_montant_ck CHECK (montant > 0 AND montant <= 1000000),
    CONSTRAINT prix_source_ck CHECK (source IN ('FICHIER', 'API'))
);
CREATE INDEX prix_en_vigueur_ix ON tarification.prix (locataire_id, article_id, en_vigueur_le DESC, rang DESC);
CREATE TABLE tarification.contrat (
    locataire_id   UUID         NOT NULL,
    id             UUID         NOT NULL,
    fournisseur_id UUID         NOT NULL,
    numero         VARCHAR(40)  NOT NULL,
    debut          DATE         NOT NULL,
    fin            DATE         NOT NULL,
    version        BIGINT       NOT NULL DEFAULT 0,
    cree_par       VARCHAR(255) NOT NULL,
    cree_le        TIMESTAMPTZ  NOT NULL,
    modifie_par    VARCHAR(255) NOT NULL,
    modifie_le     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT contrat_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT contrat_numero_uk UNIQUE (locataire_id, numero),
    CONSTRAINT contrat_periode_ck CHECK (fin >= debut),
    CONSTRAINT contrat_version_ck CHECK (version >= 0)
);
CREATE INDEX contrat_recents_ix ON tarification.contrat (locataire_id, debut DESC, numero);
CREATE INDEX contrat_fournisseur_ix ON tarification.contrat (locataire_id, fournisseur_id);
CREATE TABLE tarification.site_contrat (
    locataire_id UUID NOT NULL,
    contrat_id   UUID NOT NULL,
    site_id      UUID NOT NULL,
    CONSTRAINT site_contrat_pk PRIMARY KEY (locataire_id, contrat_id, site_id),
    CONSTRAINT site_contrat_contrat_fk FOREIGN KEY (locataire_id, contrat_id) REFERENCES tarification.contrat (locataire_id, id)
);
CREATE TABLE tarification.prix_convenu (
    locataire_id UUID           NOT NULL,
    contrat_id   UUID           NOT NULL,
    article_id   UUID           NOT NULL,
    rang         INTEGER        NOT NULL,
    denree_id    UUID           NOT NULL,
    code_produit VARCHAR(40)    NOT NULL,
    designation  VARCHAR(150)   NOT NULL,
    format       VARCHAR(100)   NOT NULL,
    prix         NUMERIC(14, 4) NOT NULL,
    tolerance    NUMERIC(5, 2)  NOT NULL,
    CONSTRAINT prix_convenu_pk PRIMARY KEY (locataire_id, contrat_id, article_id),
    CONSTRAINT prix_convenu_contrat_fk FOREIGN KEY (locataire_id, contrat_id) REFERENCES tarification.contrat (locataire_id, id),
    CONSTRAINT prix_convenu_prix_ck CHECK (prix > 0 AND prix <= 1000000),
    CONSTRAINT prix_convenu_tolerance_ck CHECK (tolerance BETWEEN 0 AND 100)
);
ALTER TABLE tarification.parametres_tarification ENABLE ROW LEVEL SECURITY;
ALTER TABLE tarification.parametres_tarification FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON tarification.parametres_tarification
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE tarification.liste_prix ENABLE ROW LEVEL SECURITY;
ALTER TABLE tarification.liste_prix FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON tarification.liste_prix
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE tarification.ligne_liste_prix ENABLE ROW LEVEL SECURITY;
ALTER TABLE tarification.ligne_liste_prix FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON tarification.ligne_liste_prix
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE tarification.erreur_ligne_prix ENABLE ROW LEVEL SECURITY;
ALTER TABLE tarification.erreur_ligne_prix FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON tarification.erreur_ligne_prix
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE tarification.prix ENABLE ROW LEVEL SECURITY;
ALTER TABLE tarification.prix FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON tarification.prix
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE tarification.contrat ENABLE ROW LEVEL SECURITY;
ALTER TABLE tarification.contrat FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON tarification.contrat
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE tarification.site_contrat ENABLE ROW LEVEL SECURITY;
ALTER TABLE tarification.site_contrat FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON tarification.site_contrat
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE tarification.prix_convenu ENABLE ROW LEVEL SECURITY;
ALTER TABLE tarification.prix_convenu FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON tarification.prix_convenu
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA tarification TO ${role_application};
GRANT SELECT, INSERT ON tarification.parametres_tarification TO ${role_application};
GRANT UPDATE (seuil_variation, version, modifie_par, modifie_le) ON tarification.parametres_tarification TO ${role_application};
GRANT SELECT, INSERT ON tarification.liste_prix TO ${role_application};
GRANT UPDATE (etat, en_quarantaine, version, modifie_par, modifie_le) ON tarification.liste_prix TO ${role_application};
GRANT SELECT, INSERT ON tarification.ligne_liste_prix TO ${role_application};
GRANT UPDATE (statut, motif, examine_par, examine_le) ON tarification.ligne_liste_prix TO ${role_application};
GRANT SELECT, INSERT ON tarification.erreur_ligne_prix TO ${role_application};
GRANT SELECT, INSERT ON tarification.prix TO ${role_application};
GRANT SELECT, INSERT ON tarification.contrat TO ${role_application};
GRANT UPDATE (version, modifie_par, modifie_le) ON tarification.contrat TO ${role_application};
GRANT SELECT, INSERT ON tarification.site_contrat TO ${role_application};
GRANT SELECT, INSERT ON tarification.prix_convenu TO ${role_application};
--rollback DROP SCHEMA tarification CASCADE;
