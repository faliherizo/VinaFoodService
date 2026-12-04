--liquibase formatted sql

--changeset vinafood:recette:001-recettes-versions
-- VF-04 (EF-01, EF-03 à EF-06, ADR 0113) : bottin de recettes du tenant. Une recette porte un mets unique dans le tenant
-- (nom normalisé) et des versions numérotées : au plus une ACTIVE et au plus un BROUILLON, garantis par des contraintes
-- d'exclusion différées (l'activation change deux lignes dans la même transaction). Type de plat, mode de cuisson, ustensiles,
-- unités : valeurs des catalogues désignés (références logiques vers referentiel) ; denrées : références logiques vers catalogue.
-- Bornes du domaine en CHECK ; colonnes assez larges pour chaque borne (100 000,000 en NUMERIC(9, 3), 95,0 % et 350,0 °C en
-- NUMERIC(4, 1)).
CREATE SCHEMA IF NOT EXISTS recette;
CREATE TABLE recette.recette (
    locataire_id  UUID         NOT NULL,
    id            UUID         NOT NULL,
    nom           VARCHAR(120) NOT NULL,
    nom_normalise VARCHAR(120) NOT NULL,
    type_plat_id  UUID         NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0,
    modifie_par   VARCHAR(255),
    modifie_le    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    cree_le       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT recette_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT recette_mets_uk UNIQUE (locataire_id, nom_normalise),
    CONSTRAINT recette_version_ck CHECK (version >= 0)
);
CREATE INDEX recette_type_plat_ix ON recette.recette (locataire_id, type_plat_id);
CREATE TABLE recette.version_recette (
    locataire_id         UUID         NOT NULL,
    recette_id           UUID         NOT NULL,
    numero               INTEGER      NOT NULL,
    etat                 VARCHAR(10)  NOT NULL,
    portions_base        INTEGER      NOT NULL,
    portion_valeur       NUMERIC(9, 3),
    portion_unite_id     UUID,
    perte_preparation    NUMERIC(4, 1) NOT NULL DEFAULT 0,
    perte_cuisson        NUMERIC(4, 1) NOT NULL DEFAULT 0,
    mode_cuisson_id      UUID,
    temps_preparation    INTEGER,
    temps_cuisson        INTEGER,
    temperature_cuisson  NUMERIC(4, 1),
    consigne_maintien    VARCHAR(500),
    temperature_maintien NUMERIC(4, 1),
    duree_maintien       INTEGER,
    creee_le             TIMESTAMPTZ  NOT NULL,
    activee_le           TIMESTAMPTZ,
    remplacee_le         TIMESTAMPTZ,
    CONSTRAINT version_recette_pk PRIMARY KEY (locataire_id, recette_id, numero),
    CONSTRAINT version_recette_recette_fk FOREIGN KEY (locataire_id, recette_id) REFERENCES recette.recette (locataire_id, id),
    CONSTRAINT version_recette_numero_ck CHECK (numero BETWEEN 1 AND 99),
    CONSTRAINT version_recette_etat_ck CHECK (etat IN ('BROUILLON', 'ACTIVE', 'REMPLACEE')),
    CONSTRAINT version_recette_portions_ck CHECK (portions_base BETWEEN 1 AND 10000),
    CONSTRAINT version_recette_portion_ck CHECK ((portion_valeur IS NULL) = (portion_unite_id IS NULL)
        AND (portion_valeur IS NULL OR portion_valeur > 0 AND portion_valeur <= 10000)),
    CONSTRAINT version_recette_pertes_ck CHECK (perte_preparation BETWEEN 0 AND 95 AND perte_cuisson BETWEEN 0 AND 95),
    CONSTRAINT version_recette_durees_ck CHECK (temps_preparation BETWEEN 0 AND 1440 AND temps_cuisson BETWEEN 0 AND 1440
        AND duree_maintien BETWEEN 0 AND 1440),
    CONSTRAINT version_recette_temperatures_ck CHECK (temperature_cuisson BETWEEN -50 AND 350
        AND temperature_maintien BETWEEN -50 AND 350),
    CONSTRAINT version_active_ux EXCLUDE USING btree (locataire_id WITH =, recette_id WITH =) WHERE (etat = 'ACTIVE')
        DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT version_brouillon_ux EXCLUDE USING btree (locataire_id WITH =, recette_id WITH =) WHERE (etat = 'BROUILLON')
        DEFERRABLE INITIALLY DEFERRED
);
CREATE TABLE recette.ingredient (
    locataire_id     UUID          NOT NULL,
    recette_id       UUID          NOT NULL,
    numero_version   INTEGER       NOT NULL,
    rang             INTEGER       NOT NULL,
    denree_id        UUID          NOT NULL,
    quantite         NUMERIC(9, 3) NOT NULL,
    unite_id         UUID          NOT NULL,
    precision_saisie VARCHAR(100),
    CONSTRAINT ingredient_pk PRIMARY KEY (locataire_id, recette_id, numero_version, rang),
    CONSTRAINT ingredient_version_fk FOREIGN KEY (locataire_id, recette_id, numero_version)
        REFERENCES recette.version_recette (locataire_id, recette_id, numero),
    CONSTRAINT ingredient_rang_ck CHECK (rang BETWEEN 1 AND 60),
    CONSTRAINT ingredient_quantite_ck CHECK (quantite > 0 AND quantite <= 100000)
);
-- Filtre « allergène exclu » du bottin : recettes qui emploient une denrée donnée.
CREATE INDEX ingredient_denree_ix ON recette.ingredient (locataire_id, denree_id);
CREATE TABLE recette.etape (
    locataire_id   UUID          NOT NULL,
    recette_id     UUID          NOT NULL,
    numero_version INTEGER       NOT NULL,
    numero         INTEGER       NOT NULL,
    texte          VARCHAR(1000) NOT NULL,
    CONSTRAINT etape_pk PRIMARY KEY (locataire_id, recette_id, numero_version, numero),
    CONSTRAINT etape_version_fk FOREIGN KEY (locataire_id, recette_id, numero_version)
        REFERENCES recette.version_recette (locataire_id, recette_id, numero),
    CONSTRAINT etape_numero_ck CHECK (numero BETWEEN 1 AND 40)
);
CREATE TABLE recette.ustensile_version (
    locataire_id   UUID    NOT NULL,
    recette_id     UUID    NOT NULL,
    numero_version INTEGER NOT NULL,
    rang           INTEGER NOT NULL,
    ustensile_id   UUID    NOT NULL,
    nombre         INTEGER NOT NULL,
    CONSTRAINT ustensile_version_pk PRIMARY KEY (locataire_id, recette_id, numero_version, rang),
    CONSTRAINT ustensile_version_version_fk FOREIGN KEY (locataire_id, recette_id, numero_version)
        REFERENCES recette.version_recette (locataire_id, recette_id, numero),
    CONSTRAINT ustensile_version_rang_ck CHECK (rang BETWEEN 1 AND 10),
    CONSTRAINT ustensile_version_nombre_ck CHECK (nombre BETWEEN 1 AND 20)
);
ALTER TABLE recette.recette ENABLE ROW LEVEL SECURITY;
ALTER TABLE recette.recette FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON recette.recette
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE recette.version_recette ENABLE ROW LEVEL SECURITY;
ALTER TABLE recette.version_recette FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON recette.version_recette
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE recette.ingredient ENABLE ROW LEVEL SECURITY;
ALTER TABLE recette.ingredient FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON recette.ingredient
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE recette.etape ENABLE ROW LEVEL SECURITY;
ALTER TABLE recette.etape FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON recette.etape
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE recette.ustensile_version ENABLE ROW LEVEL SECURITY;
ALTER TABLE recette.ustensile_version FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON recette.ustensile_version
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA recette TO ${role_application};
-- Ni une recette ni une version ne se suppriment (ADR 0113) ; seules les colonnes qui évoluent se mettent à jour.
GRANT SELECT, INSERT ON recette.recette TO ${role_application};
GRANT UPDATE (nom, nom_normalise, type_plat_id, version, modifie_par, modifie_le) ON recette.recette TO ${role_application};
GRANT SELECT, INSERT ON recette.version_recette TO ${role_application};
GRANT UPDATE (etat, portions_base, portion_valeur, portion_unite_id, perte_preparation, perte_cuisson, mode_cuisson_id,
              temps_preparation, temps_cuisson, temperature_cuisson, consigne_maintien, temperature_maintien, duree_maintien,
              activee_le, remplacee_le) ON recette.version_recette TO ${role_application};
-- Les lignes d'un brouillon se remplacent ; celles d'une autre version sont figées par déclencheur (changeset 002).
GRANT SELECT, INSERT, UPDATE, DELETE ON recette.ingredient TO ${role_application};
GRANT SELECT, INSERT, UPDATE, DELETE ON recette.etape TO ${role_application};
GRANT SELECT, INSERT, UPDATE, DELETE ON recette.ustensile_version TO ${role_application};
--rollback DROP SCHEMA recette CASCADE;

--changeset vinafood:recette:002-versions-immuables splitStatements:false
-- ADR 0113 : défense en profondeur de l'immuabilité. Une version qui n'est pas un brouillon ne change plus de contenu, et ne
-- passe que de BROUILLON à ACTIVE puis à REMPLACEE ; les lignes (ingrédients, étapes, ustensiles) d'une version qui n'est pas
-- un brouillon ne s'ajoutent, ne se modifient ni ne se suppriment. Les fonctions s'exécutent avec les droits de l'appelant, sous
-- la RLS de sa transaction.
CREATE FUNCTION recette.version_recette_immuable() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF NOT (OLD.etat = NEW.etat OR (OLD.etat = 'BROUILLON' AND NEW.etat = 'ACTIVE')
            OR (OLD.etat = 'ACTIVE' AND NEW.etat = 'REMPLACEE')) THEN
        RAISE EXCEPTION 'recette.version_recette : passage % → % refusé', OLD.etat, NEW.etat USING ERRCODE = '23514';
    END IF;
    IF OLD.etat <> 'BROUILLON' AND ROW(OLD.portions_base, OLD.portion_valeur, OLD.portion_unite_id, OLD.perte_preparation,
            OLD.perte_cuisson, OLD.mode_cuisson_id, OLD.temps_preparation, OLD.temps_cuisson, OLD.temperature_cuisson,
            OLD.consigne_maintien, OLD.temperature_maintien, OLD.duree_maintien) IS DISTINCT FROM ROW(NEW.portions_base,
            NEW.portion_valeur, NEW.portion_unite_id, NEW.perte_preparation, NEW.perte_cuisson, NEW.mode_cuisson_id,
            NEW.temps_preparation, NEW.temps_cuisson, NEW.temperature_cuisson, NEW.consigne_maintien, NEW.temperature_maintien,
            NEW.duree_maintien) THEN
        RAISE EXCEPTION 'recette.version_recette : le contenu d''une version % est immuable', OLD.etat USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER version_recette_immuable BEFORE UPDATE ON recette.version_recette
    FOR EACH ROW EXECUTE FUNCTION recette.version_recette_immuable();
CREATE FUNCTION recette.ligne_version_immuable() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
DECLARE
    v_ligne RECORD;
BEGIN
    IF TG_OP = 'DELETE' THEN
        v_ligne := OLD;
    ELSE
        v_ligne := NEW;
    END IF;
    IF EXISTS (SELECT 1 FROM recette.version_recette v WHERE v.locataire_id = v_ligne.locataire_id
            AND v.recette_id = v_ligne.recette_id AND v.numero = v_ligne.numero_version AND v.etat <> 'BROUILLON') THEN
        RAISE EXCEPTION 'recette.% : les lignes d''une version qui n''est pas un brouillon sont immuables', TG_TABLE_NAME
            USING ERRCODE = '23514';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER ingredient_immuable BEFORE INSERT OR UPDATE OR DELETE ON recette.ingredient
    FOR EACH ROW EXECUTE FUNCTION recette.ligne_version_immuable();
CREATE TRIGGER etape_immuable BEFORE INSERT OR UPDATE OR DELETE ON recette.etape
    FOR EACH ROW EXECUTE FUNCTION recette.ligne_version_immuable();
CREATE TRIGGER ustensile_version_immuable BEFORE INSERT OR UPDATE OR DELETE ON recette.ustensile_version
    FOR EACH ROW EXECUTE FUNCTION recette.ligne_version_immuable();
--rollback DROP TRIGGER ustensile_version_immuable ON recette.ustensile_version; DROP TRIGGER etape_immuable ON recette.etape; DROP TRIGGER ingredient_immuable ON recette.ingredient; DROP TRIGGER version_recette_immuable ON recette.version_recette; DROP FUNCTION recette.ligne_version_immuable(); DROP FUNCTION recette.version_recette_immuable();

--changeset vinafood:recette:003-destruction-du-tenant splitStatements:false
-- ADR 0017 : seule locataire.detruire_tenant détruit les données d'un tenant, et elle n'agit qu'en portée plateforme. Les lignes
-- d'une version active ou remplacée restent immuables pour le tenant, mais leur suppression doit céder à cette destruction, sinon
-- elle échoue (23514 n'est pas une violation de clé étrangère) dès que le tenant a une recette activée.
CREATE OR REPLACE FUNCTION recette.ligne_version_immuable() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
DECLARE
    v_ligne RECORD;
BEGIN
    IF TG_OP = 'DELETE' THEN
        IF current_setting('app.portee', true) = 'plateforme' THEN
            RETURN OLD;
        END IF;
        v_ligne := OLD;
    ELSE
        v_ligne := NEW;
    END IF;
    IF EXISTS (SELECT 1 FROM recette.version_recette v WHERE v.locataire_id = v_ligne.locataire_id
            AND v.recette_id = v_ligne.recette_id AND v.numero = v_ligne.numero_version AND v.etat <> 'BROUILLON') THEN
        RAISE EXCEPTION 'recette.% : les lignes d''une version qui n''est pas un brouillon sont immuables', TG_TABLE_NAME
            USING ERRCODE = '23514';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$;
--rollback SELECT 1; -- le retour de 002-versions-immuables supprime la fonction
