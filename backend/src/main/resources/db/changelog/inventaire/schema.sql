--liquibase formatted sql

--changeset vinafood:inventaire:001-journal-prises-parametres splitStatements:false
-- VF-11 (EF-31, EF-32, EF-33, EF-35 ; ADR 0123, ADR 0124) : journal des mouvements d'inventaire en AJOUT SEUL (le rôle applicatif
-- n'a que SELECT et INSERT : un mouvement n'est jamais modifié ni supprimé), prises d'inventaire et leurs lignes de comptage,
-- paramètres du tenant. Site, denrée, unité, motif et périodicité : références logiques vers organisation, catalogue et
-- referentiel, sans clé étrangère entre modules. Montants dans la devise unique du tenant.
CREATE SCHEMA IF NOT EXISTS inventaire;
CREATE TABLE inventaire.mouvement (
    locataire_id  UUID           NOT NULL,
    id            UUID           NOT NULL,
    site_id       UUID           NOT NULL,
    denree_id     UUID           NOT NULL,
    nature        VARCHAR(20)    NOT NULL,
    quantite      NUMERIC(14, 3) NOT NULL,
    unite_id      UUID           NOT NULL,
    cout_unitaire NUMERIC(14, 6) NOT NULL,
    valeur        NUMERIC(16, 4) NOT NULL,
    motif_id      UUID,
    commentaire   VARCHAR(500),
    origine_type  VARCHAR(20),
    origine_id    UUID,
    auteur        VARCHAR(255)   NOT NULL,
    survenu_le    TIMESTAMPTZ    NOT NULL,
    CONSTRAINT mouvement_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT mouvement_nature_ck CHECK (nature IN ('ENTREE', 'SORTIE_PRODUCTION', 'SORTIE_TRAITEUR', 'PERTE', 'TRANSFERT', 'AJUSTEMENT')),
    CONSTRAINT mouvement_sens_ck CHECK ((nature = 'ENTREE' AND quantite > 0)
        OR (nature IN ('SORTIE_PRODUCTION', 'SORTIE_TRAITEUR', 'PERTE') AND quantite < 0)
        OR (nature IN ('TRANSFERT', 'AJUSTEMENT') AND quantite <> 0)),
    CONSTRAINT mouvement_cout_ck CHECK (cout_unitaire >= 0),
    CONSTRAINT mouvement_origine_ck CHECK ((origine_type IS NULL) = (origine_id IS NULL)),
    CONSTRAINT mouvement_justification_ck CHECK (nature <> 'AJUSTEMENT' OR motif_id IS NOT NULL OR origine_id IS NOT NULL),
    CONSTRAINT mouvement_origine_uk UNIQUE (locataire_id, site_id, origine_type, origine_id, denree_id)
);
CREATE INDEX mouvement_position_ix ON inventaire.mouvement (locataire_id, site_id, denree_id);
CREATE INDEX mouvement_chronologie_ix ON inventaire.mouvement (locataire_id, site_id, survenu_le DESC, id);
CREATE TABLE inventaire.prise (
    locataire_id   UUID         NOT NULL,
    id             UUID         NOT NULL,
    site_id        UUID         NOT NULL,
    periodicite_id UUID         NOT NULL,
    etat           VARCHAR(10)  NOT NULL,
    commencee_par  VARCHAR(255) NOT NULL,
    commencee_le   TIMESTAMPTZ  NOT NULL,
    terminee_le    TIMESTAMPTZ,
    CONSTRAINT prise_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT prise_etat_ck CHECK ((etat = 'EN_COURS' AND terminee_le IS NULL) OR (etat = 'TERMINEE' AND terminee_le IS NOT NULL))
);
CREATE UNIQUE INDEX prise_en_cours_uk ON inventaire.prise (locataire_id, site_id) WHERE etat = 'EN_COURS';
CREATE INDEX prise_site_ix ON inventaire.prise (locataire_id, site_id, commencee_le DESC);
CREATE TABLE inventaire.ligne_comptage (
    locataire_id  UUID           NOT NULL,
    prise_id      UUID           NOT NULL,
    denree_id     UUID           NOT NULL,
    quantite      NUMERIC(14, 3),
    est_confirmee BOOLEAN        NOT NULL DEFAULT false,
    comptee_par   VARCHAR(255),
    comptee_le    TIMESTAMPTZ,
    theorique     NUMERIC(14, 3),
    ecart         NUMERIC(14, 3),
    CONSTRAINT ligne_comptage_pk PRIMARY KEY (locataire_id, prise_id, denree_id),
    CONSTRAINT ligne_comptage_prise_fk FOREIGN KEY (locataire_id, prise_id) REFERENCES inventaire.prise (locataire_id, id),
    CONSTRAINT ligne_comptage_quantite_ck CHECK (quantite IS NULL OR quantite >= 0),
    CONSTRAINT ligne_comptage_compte_ck CHECK ((quantite IS NULL) = (comptee_le IS NULL) AND (quantite IS NULL) = (comptee_par IS NULL))
);
CREATE TABLE inventaire.parametres (
    locataire_id     UUID         NOT NULL,
    seuil_ecart      INTEGER      NOT NULL,
    comptage_aveugle BOOLEAN      NOT NULL,
    version          BIGINT       NOT NULL,
    modifie_par      VARCHAR(255) NOT NULL,
    modifie_le       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_seuil_ck CHECK (seuil_ecart BETWEEN 1 AND 100),
    CONSTRAINT parametres_version_ck CHECK (version >= 1)
);
ALTER TABLE inventaire.mouvement ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventaire.mouvement FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON inventaire.mouvement
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE inventaire.prise ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventaire.prise FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON inventaire.prise
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE inventaire.ligne_comptage ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventaire.ligne_comptage FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON inventaire.ligne_comptage
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE inventaire.parametres ENABLE ROW LEVEL SECURITY;
ALTER TABLE inventaire.parametres FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON inventaire.parametres
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
-- Une prise terminée et ses lignes sont immuables pour le tenant ; seule la destruction du tenant (portée plateforme, ADR 0017)
-- supprime ses lignes. Deux fonctions : PL/pgSQL résout OLD.etat même derrière un test du nom de la table.
CREATE FUNCTION inventaire.prise_terminee_immuable() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF TG_OP = 'DELETE' AND current_setting('app.portee', true) = 'plateforme' THEN
        RETURN OLD;
    END IF;
    IF OLD.etat = 'TERMINEE' THEN
        RAISE EXCEPTION 'inventaire.prise : une prise terminée est immuable' USING ERRCODE = '23514';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$;
CREATE FUNCTION inventaire.ligne_prise_terminee_immuable() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF TG_OP = 'DELETE' AND current_setting('app.portee', true) = 'plateforme' THEN
        RETURN OLD;
    END IF;
    IF EXISTS (SELECT 1 FROM inventaire.prise p WHERE p.locataire_id = OLD.locataire_id AND p.id = OLD.prise_id
            AND p.etat = 'TERMINEE') THEN
        RAISE EXCEPTION 'inventaire.ligne_comptage : les lignes d''une prise terminée sont immuables' USING ERRCODE = '23514';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER prise_terminee_immuable BEFORE UPDATE OR DELETE ON inventaire.prise
    FOR EACH ROW EXECUTE FUNCTION inventaire.prise_terminee_immuable();
CREATE TRIGGER ligne_comptage_terminee_immuable BEFORE UPDATE OR DELETE ON inventaire.ligne_comptage
    FOR EACH ROW EXECUTE FUNCTION inventaire.ligne_prise_terminee_immuable();
GRANT USAGE ON SCHEMA inventaire TO ${role_application};
GRANT SELECT, INSERT ON inventaire.mouvement TO ${role_application};
GRANT SELECT, INSERT ON inventaire.prise TO ${role_application};
GRANT UPDATE (etat, terminee_le) ON inventaire.prise TO ${role_application};
GRANT SELECT, INSERT ON inventaire.ligne_comptage TO ${role_application};
GRANT UPDATE (quantite, est_confirmee, comptee_par, comptee_le, theorique, ecart) ON inventaire.ligne_comptage TO ${role_application};
GRANT SELECT, INSERT ON inventaire.parametres TO ${role_application};
GRANT UPDATE (seuil_ecart, comptage_aveugle, version, modifie_par, modifie_le) ON inventaire.parametres TO ${role_application};
--rollback DROP SCHEMA inventaire CASCADE;
