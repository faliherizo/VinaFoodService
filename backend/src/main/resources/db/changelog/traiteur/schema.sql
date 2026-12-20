--liquibase formatted sql

--changeset vinafood:traiteur:001-demandes-etapes-proposition
-- VF-30 (EF-57, ADR 0145) : demandes de service de traiteur des résidents, journal des étapes en ajout seul (état atteint, sujet
-- de la personne, instant, message du chef), proposition écrite une fois à l'acceptation, paramètres du tenant (délai minimal,
-- ADR 0040). Le demandeur n'est connu que par son sujet : aucun nom n'est conservé. Site, type de service, mets, denrées et unités
-- sont des références logiques vers organisation, referentiel, recette et catalogue, sans clé étrangère entre modules ; le nom d'un
-- article est retenu tel qu'à l'acceptation. La demande se met à jour sous verrou optimiste (version) ; ni le journal ni la
-- proposition ne s'effacent (ni UPDATE ni DELETE accordés).
CREATE SCHEMA IF NOT EXISTS traiteur;
CREATE TABLE traiteur.demande (
    locataire_id     UUID          NOT NULL,
    id               UUID          NOT NULL,
    site_id          UUID          NOT NULL,
    demandeur        VARCHAR(200)  NOT NULL,
    type_traiteur_id UUID          NOT NULL,
    jour             DATE          NOT NULL,
    heure            TIME          NOT NULL,
    personnes        INTEGER       NOT NULL,
    lieu             VARCHAR(120)  NOT NULL,
    restrictions     VARCHAR(300),
    remarques        VARCHAR(500),
    etat             VARCHAR(20)   NOT NULL,
    message          VARCHAR(500),
    cout_estime      NUMERIC(12, 2),
    cout_partiel     BOOLEAN,
    version          BIGINT        NOT NULL,
    demandee_le      TIMESTAMPTZ   NOT NULL,
    CONSTRAINT demande_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT demande_personnes_ck CHECK (personnes BETWEEN 1 AND 500),
    CONSTRAINT demande_etat_ck CHECK (etat IN ('SOUMISE', 'PRECISION_DEMANDEE', 'ACCEPTEE', 'REFUSEE', 'SERVIE', 'ANNULEE')),
    CONSTRAINT demande_cout_ck CHECK ((cout_estime IS NULL) = (cout_partiel IS NULL) AND (cout_estime IS NULL OR cout_estime >= 0)),
    CONSTRAINT demande_version_ck CHECK (version >= 0)
);
CREATE INDEX demande_site_ix ON traiteur.demande (locataire_id, site_id, jour, heure);
CREATE INDEX demande_demandeur_ix ON traiteur.demande (locataire_id, demandeur, demandee_le);
CREATE TABLE traiteur.etape (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    demande_id   UUID         NOT NULL,
    rang         INTEGER      NOT NULL,
    etat         VARCHAR(20)  NOT NULL,
    par          VARCHAR(200) NOT NULL,
    le           TIMESTAMPTZ  NOT NULL,
    message      VARCHAR(500),
    CONSTRAINT etape_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT etape_rang_uk UNIQUE (locataire_id, demande_id, rang),
    CONSTRAINT etape_demande_fk FOREIGN KEY (locataire_id, demande_id) REFERENCES traiteur.demande (locataire_id, id),
    CONSTRAINT etape_rang_ck CHECK (rang BETWEEN 0 AND 49)
);
CREATE TABLE traiteur.article_propose (
    locataire_id UUID          NOT NULL,
    id           UUID          NOT NULL,
    demande_id   UUID          NOT NULL,
    rang         INTEGER       NOT NULL,
    nature       VARCHAR(10)   NOT NULL,
    objet_id     UUID          NOT NULL,
    nom          VARCHAR(200)  NOT NULL,
    quantite     NUMERIC(9, 3) NOT NULL,
    unite_id     UUID,
    CONSTRAINT article_propose_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT article_propose_rang_uk UNIQUE (locataire_id, demande_id, rang),
    CONSTRAINT article_propose_demande_fk FOREIGN KEY (locataire_id, demande_id) REFERENCES traiteur.demande (locataire_id, id),
    CONSTRAINT article_propose_nature_ck CHECK (nature IN ('METS', 'DENREE')),
    CONSTRAINT article_propose_unite_ck CHECK ((nature = 'DENREE') = (unite_id IS NOT NULL)),
    CONSTRAINT article_propose_quantite_ck CHECK (quantite > 0 AND quantite <= 100000),
    CONSTRAINT article_propose_rang_ck CHECK (rang BETWEEN 0 AND 29)
);
CREATE TABLE traiteur.parametres (
    locataire_id          UUID         NOT NULL,
    delai_minimal_heures  INTEGER      NOT NULL,
    version               BIGINT       NOT NULL,
    modifie_par           VARCHAR(200) NOT NULL,
    modifie_le            TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_delai_ck CHECK (delai_minimal_heures BETWEEN 0 AND 720),
    CONSTRAINT parametres_version_ck CHECK (version >= 1)
);
ALTER TABLE traiteur.demande ENABLE ROW LEVEL SECURITY;
ALTER TABLE traiteur.demande FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON traiteur.demande
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE traiteur.etape ENABLE ROW LEVEL SECURITY;
ALTER TABLE traiteur.etape FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON traiteur.etape
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE traiteur.article_propose ENABLE ROW LEVEL SECURITY;
ALTER TABLE traiteur.article_propose FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON traiteur.article_propose
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE traiteur.parametres ENABLE ROW LEVEL SECURITY;
ALTER TABLE traiteur.parametres FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON traiteur.parametres
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA traiteur TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON traiteur.demande, traiteur.parametres TO ${role_application};
GRANT SELECT, INSERT ON traiteur.etape, traiteur.article_propose TO ${role_application};
--rollback DROP SCHEMA traiteur CASCADE;

--changeset vinafood:traiteur:002-avis-courriel-resident
-- VF-43 (EF-57, ADR 0171) : avis au résident par courriel, consenti à chaque demande. Le tenant active le canal (désactivé par
-- défaut) ; l'adresse donnée par le résident n'est portée que tant que la demande n'est pas finale : la contrainte refuse une adresse
-- sur une demande refusée, servie ou annulée (effacement dans la transaction du passage à l'état final). Aucun droit nouveau : le
-- rôle applicatif met déjà à jour ces deux tables.
ALTER TABLE traiteur.demande ADD COLUMN courriel_avis VARCHAR(254);
ALTER TABLE traiteur.demande ADD CONSTRAINT demande_avis_final_ck
    CHECK (courriel_avis IS NULL OR etat NOT IN ('REFUSEE', 'SERVIE', 'ANNULEE'));
ALTER TABLE traiteur.parametres ADD COLUMN avis_courriel_resident BOOLEAN NOT NULL DEFAULT false;
--rollback ALTER TABLE traiteur.parametres DROP COLUMN avis_courriel_resident;
--rollback ALTER TABLE traiteur.demande DROP CONSTRAINT demande_avis_final_ck;
--rollback ALTER TABLE traiteur.demande DROP COLUMN courriel_avis;
