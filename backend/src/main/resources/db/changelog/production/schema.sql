--liquibase formatted sql

--changeset vinafood:production:001-production-surplus-pertes
-- VF-13 (EF-45, EF-46, EF-50) : production planifiée, produite et servie par repas et par mets (une saisie corrige la
-- précédente), registre des surplus et registre des pertes, paramètres de production du tenant (ADR 0040). Les registres sont en
-- ajout seul (architecture : « historique en ajout seul ») : ni UPDATE ni DELETE accordés ; une perte se corrige par une nouvelle
-- écriture motivée (corrige_id), une seule par perte corrigée. Site, repas, mets, denrées, lieux, catégories et causes sont des
-- références logiques vers organisation, referentiel, recette et catalogue, sans clé étrangère entre modules ; les noms du mets,
-- de la denrée et du lieu sont retenus tels qu'au moment de l'écriture.
CREATE SCHEMA IF NOT EXISTS production;
CREATE TABLE production.production (
    locataire_id  UUID          NOT NULL,
    id            UUID          NOT NULL,
    site_id       UUID          NOT NULL,
    jour          DATE          NOT NULL,
    type_repas_id UUID          NOT NULL,
    recette_id    UUID          NOT NULL,
    nom_mets      VARCHAR(200)  NOT NULL,
    planifiee     NUMERIC(9, 3) NOT NULL,
    produite      NUMERIC(9, 3),
    servie        NUMERIC(9, 3),
    motif_ecart   VARCHAR(200),
    saisie_par    VARCHAR(200)  NOT NULL,
    saisie_le     TIMESTAMPTZ   NOT NULL,
    CONSTRAINT production_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT production_mets_uk UNIQUE (locataire_id, site_id, jour, type_repas_id, recette_id),
    CONSTRAINT production_quantites_ck CHECK (planifiee BETWEEN 0 AND 100000 AND (produite IS NULL OR produite BETWEEN 0 AND 100000)
        AND (servie IS NULL OR (produite IS NOT NULL AND servie BETWEEN 0 AND produite)))
);
CREATE TABLE production.surplus (
    locataire_id          UUID          NOT NULL,
    id                    UUID          NOT NULL,
    site_id               UUID          NOT NULL,
    jour                  DATE          NOT NULL,
    type_repas_id         UUID          NOT NULL,
    recette_id            UUID          NOT NULL,
    nom_mets              VARCHAR(200)  NOT NULL,
    portions              NUMERIC(9, 3) NOT NULL,
    utiliser_au_plus_tard DATE          NOT NULL,
    lieu_id               UUID          NOT NULL,
    nom_lieu              VARCHAR(200)  NOT NULL,
    production_id         UUID,
    saisie_par            VARCHAR(200)  NOT NULL,
    saisie_le             TIMESTAMPTZ   NOT NULL,
    CONSTRAINT surplus_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT surplus_production_fk FOREIGN KEY (locataire_id, production_id) REFERENCES production.production (locataire_id, id),
    CONSTRAINT surplus_portions_ck CHECK (portions > 0 AND portions <= 100000),
    CONSTRAINT surplus_limite_ck CHECK (utiliser_au_plus_tard BETWEEN jour AND jour + 30)
);
CREATE INDEX surplus_site_ix ON production.surplus (locataire_id, site_id, utiliser_au_plus_tard);
CREATE TABLE production.perte (
    locataire_id         UUID          NOT NULL,
    id                   UUID          NOT NULL,
    site_id              UUID          NOT NULL,
    jour                 DATE          NOT NULL,
    type_repas_id        UUID,
    objet_nature         VARCHAR(10)   NOT NULL,
    objet_id             UUID          NOT NULL,
    objet_nom            VARCHAR(200)  NOT NULL,
    quantite             NUMERIC(9, 3) NOT NULL,
    unite_id             UUID,
    categorie_id         UUID          NOT NULL,
    cause_id             UUID          NOT NULL,
    lieu_id              UUID,
    commentaire          VARCHAR(500),
    valeur               NUMERIC(12, 2),
    valeur_partielle     BOOLEAN       NOT NULL,
    depassement_confirme BOOLEAN       NOT NULL,
    corrige_id           UUID,
    motif_correction     VARCHAR(200),
    saisie_par           VARCHAR(200)  NOT NULL,
    saisie_le            TIMESTAMPTZ   NOT NULL,
    CONSTRAINT perte_pk PRIMARY KEY (locataire_id, id),
    -- Une perte n'est corrigée qu'une fois : deux corrections simultanées de la même écriture, la seconde est refusée (409).
    CONSTRAINT perte_correction_uk UNIQUE (locataire_id, corrige_id),
    CONSTRAINT perte_nature_ck CHECK (objet_nature IN ('METS', 'DENREE')),
    CONSTRAINT perte_unite_ck CHECK ((objet_nature = 'METS') = (unite_id IS NULL)),
    CONSTRAINT perte_quantite_ck CHECK (quantite BETWEEN 0 AND 100000 AND (quantite > 0 OR corrige_id IS NOT NULL)),
    CONSTRAINT perte_correction_ck CHECK ((corrige_id IS NULL) = (motif_correction IS NULL)),
    CONSTRAINT perte_valeur_ck CHECK (valeur IS NULL OR valeur >= 0)
);
CREATE INDEX perte_site_ix ON production.perte (locataire_id, site_id, jour);
CREATE TABLE production.parametres (
    locataire_id        UUID         NOT NULL,
    seuil_ecart         INTEGER      NOT NULL,
    duree_conservation  INTEGER      NOT NULL,
    version             BIGINT       NOT NULL,
    modifie_par         VARCHAR(200) NOT NULL,
    modifie_le          TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_seuil_ck CHECK (seuil_ecart BETWEEN 0 AND 100),
    CONSTRAINT parametres_duree_ck CHECK (duree_conservation BETWEEN 1 AND 30),
    CONSTRAINT parametres_version_ck CHECK (version >= 1)
);
ALTER TABLE production.production ENABLE ROW LEVEL SECURITY;
ALTER TABLE production.production FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON production.production
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE production.surplus ENABLE ROW LEVEL SECURITY;
ALTER TABLE production.surplus FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON production.surplus
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE production.perte ENABLE ROW LEVEL SECURITY;
ALTER TABLE production.perte FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON production.perte
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE production.parametres ENABLE ROW LEVEL SECURITY;
ALTER TABLE production.parametres FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON production.parametres
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA production TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON production.production, production.parametres TO ${role_application};
GRANT SELECT, INSERT ON production.surplus, production.perte TO ${role_application};
--rollback DROP SCHEMA production CASCADE;
