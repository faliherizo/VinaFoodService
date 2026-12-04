--liquibase formatted sql

--changeset vinafood:catalogue:001-denrees-articles
-- VF-02 (EF-29, EF-30, ADR 0103) : catalogue centralisé des denrées du tenant. Catégorie, unités, allergènes : valeurs des
-- catalogues que le tenant a désignés (références logiques vers referentiel) ; fournisseur : organisation partenaire de nature
-- fournisseur (référence logique vers organisation). Une denrée n'est jamais supprimée : elle est retirée (est_active). Ses
-- allergènes, nutriments, conversions et articles sont des lignes de l'agrégat, remplacées avec lui sous verrou optimiste
-- (version, ADR 0040) ; l'identifiant d'un article ne change jamais (les prix de VF-03 s'y rattacheront).
CREATE SCHEMA IF NOT EXISTS catalogue;
CREATE TABLE catalogue.denree (
    locataire_id        UUID          NOT NULL,
    id                  UUID          NOT NULL,
    code                VARCHAR(40)   NOT NULL,
    nom                 VARCHAR(150)  NOT NULL,
    categorie_id        UUID          NOT NULL,
    unite_principale_id UUID          NOT NULL,
    est_active          BOOLEAN       NOT NULL DEFAULT TRUE,
    base_nutritive      VARCHAR(12),
    portion_valeur      NUMERIC(9, 3),
    portion_unite_id    UUID,
    source_valeurs      VARCHAR(200),
    version             BIGINT        NOT NULL DEFAULT 0,
    modifie_par         VARCHAR(255),
    modifie_le          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    cree_le             TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT denree_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT denree_code_uk UNIQUE (locataire_id, code),
    CONSTRAINT denree_base_ck CHECK (base_nutritive IN ('CENT_GRAMMES', 'PORTION')),
    CONSTRAINT denree_portion_ck CHECK ((base_nutritive = 'PORTION') = (portion_valeur IS NOT NULL AND portion_unite_id IS NOT NULL)
        OR (base_nutritive IS NULL AND portion_valeur IS NULL AND portion_unite_id IS NULL)),
    CONSTRAINT denree_portion_valeur_ck CHECK (portion_valeur > 0),
    CONSTRAINT denree_version_ck CHECK (version >= 0)
);
CREATE INDEX denree_nom_ix ON catalogue.denree (locataire_id, lower(nom), code);
CREATE INDEX denree_categorie_ix ON catalogue.denree (locataire_id, categorie_id);
CREATE TABLE catalogue.allergene_denree (
    locataire_id UUID        NOT NULL,
    denree_id    UUID        NOT NULL,
    allergene_id UUID        NOT NULL,
    presence     VARCHAR(10) NOT NULL,
    CONSTRAINT allergene_denree_pk PRIMARY KEY (locataire_id, denree_id, allergene_id),
    CONSTRAINT allergene_denree_denree_fk FOREIGN KEY (locataire_id, denree_id) REFERENCES catalogue.denree (locataire_id, id),
    CONSTRAINT allergene_denree_presence_ck CHECK (presence IN ('CONTIENT', 'TRACES'))
);
CREATE INDEX allergene_denree_allergene_ix ON catalogue.allergene_denree (locataire_id, allergene_id);
CREATE TABLE catalogue.nutriment_denree (
    locataire_id UUID          NOT NULL,
    denree_id    UUID          NOT NULL,
    nutriment    VARCHAR(30)   NOT NULL,
    quantite     NUMERIC(9, 3) NOT NULL,
    CONSTRAINT nutriment_denree_pk PRIMARY KEY (locataire_id, denree_id, nutriment),
    CONSTRAINT nutriment_denree_denree_fk FOREIGN KEY (locataire_id, denree_id) REFERENCES catalogue.denree (locataire_id, id),
    CONSTRAINT nutriment_denree_quantite_ck CHECK (quantite BETWEEN 0 AND 100000)
);
CREATE TABLE catalogue.conversion_unite (
    locataire_id UUID           NOT NULL,
    denree_id    UUID           NOT NULL,
    unite_id     UUID           NOT NULL,
    facteur      NUMERIC(13, 6) NOT NULL,
    CONSTRAINT conversion_unite_pk PRIMARY KEY (locataire_id, denree_id, unite_id),
    CONSTRAINT conversion_unite_denree_fk FOREIGN KEY (locataire_id, denree_id) REFERENCES catalogue.denree (locataire_id, id),
    CONSTRAINT conversion_unite_facteur_ck CHECK (facteur > 0 AND facteur <= 1000000)
);
CREATE TABLE catalogue.article_fournisseur (
    locataire_id      UUID           NOT NULL,
    id                UUID           NOT NULL,
    denree_id         UUID           NOT NULL,
    fournisseur_id    UUID           NOT NULL,
    code_produit      VARCHAR(40)    NOT NULL,
    format            VARCHAR(100)   NOT NULL,
    unite_commande_id UUID           NOT NULL,
    facteur           NUMERIC(13, 6) NOT NULL,
    est_actif         BOOLEAN        NOT NULL,
    CONSTRAINT article_fournisseur_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT article_fournisseur_denree_fk FOREIGN KEY (locataire_id, denree_id) REFERENCES catalogue.denree (locataire_id, id),
    CONSTRAINT article_fournisseur_facteur_ck CHECK (facteur > 0 AND facteur <= 1000000)
);
-- Un produit d'un fournisseur ne désigne qu'une denrée du tenant tant que son article est actif (listes de prix sans ambiguïté).
CREATE UNIQUE INDEX article_fournisseur_code_uk ON catalogue.article_fournisseur (locataire_id, fournisseur_id, code_produit)
    WHERE est_actif;
CREATE INDEX article_fournisseur_denree_ix ON catalogue.article_fournisseur (locataire_id, denree_id);
ALTER TABLE catalogue.denree ENABLE ROW LEVEL SECURITY;
ALTER TABLE catalogue.denree FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON catalogue.denree
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE catalogue.allergene_denree ENABLE ROW LEVEL SECURITY;
ALTER TABLE catalogue.allergene_denree FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON catalogue.allergene_denree
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE catalogue.nutriment_denree ENABLE ROW LEVEL SECURITY;
ALTER TABLE catalogue.nutriment_denree FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON catalogue.nutriment_denree
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE catalogue.conversion_unite ENABLE ROW LEVEL SECURITY;
ALTER TABLE catalogue.conversion_unite FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON catalogue.conversion_unite
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE catalogue.article_fournisseur ENABLE ROW LEVEL SECURITY;
ALTER TABLE catalogue.article_fournisseur FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON catalogue.article_fournisseur
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA catalogue TO ${role_application};
GRANT SELECT, INSERT ON catalogue.denree TO ${role_application};
GRANT UPDATE (code, nom, categorie_id, est_active, base_nutritive, portion_valeur, portion_unite_id, source_valeurs, version,
              modifie_par, modifie_le) ON catalogue.denree TO ${role_application};
GRANT SELECT, INSERT, DELETE ON catalogue.allergene_denree TO ${role_application};
GRANT SELECT, INSERT, DELETE ON catalogue.nutriment_denree TO ${role_application};
GRANT SELECT, INSERT, DELETE ON catalogue.conversion_unite TO ${role_application};
-- Un article ne se supprime pas (ses prix s'y rattacheront) : il se retire, seul son conditionnement change.
GRANT SELECT, INSERT ON catalogue.article_fournisseur TO ${role_application};
GRANT UPDATE (format, unite_commande_id, facteur, est_actif) ON catalogue.article_fournisseur TO ${role_application};
--rollback DROP SCHEMA catalogue CASCADE;
