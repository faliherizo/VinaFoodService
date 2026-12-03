--liquibase formatted sql

--changeset vinafood:locataire:001-registre
-- Registre des tenants (MT-01, ADR 0011). Aucun tenant n'est versionné ici : l'éditeur les inscrit par la console plateforme.
CREATE SCHEMA IF NOT EXISTS locataire;
CREATE TABLE locataire.locataire (
    locataire_id           UUID         NOT NULL,
    code                   VARCHAR(40)  NOT NULL,
    nom                    VARCHAR(150) NOT NULL,
    langues_actives        VARCHAR(100) NOT NULL,
    fuseau_horaire         VARCHAR(64)  NOT NULL,
    administrateur_initial VARCHAR(200) NOT NULL,
    motif_suspension       VARCHAR(500),
    cree_le                TIMESTAMPTZ  NOT NULL DEFAULT now(),
    modifie_le             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT locataire_pk PRIMARY KEY (locataire_id),
    CONSTRAINT locataire_code_uk UNIQUE (code)
);
--rollback DROP TABLE locataire.locataire;
--rollback DROP SCHEMA locataire;

--changeset vinafood:locataire:002-isolation
-- Un tenant ne voit que sa ligne (contrôle du tenant actif) ; la portée plateforme, posée par le seul module locataire, voit
-- tout le registre (console de l'éditeur). Aucune autre table ne reconnaît cette portée.
ALTER TABLE locataire.locataire ENABLE ROW LEVEL SECURITY;
ALTER TABLE locataire.locataire FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON locataire.locataire
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid
           OR current_setting('app.portee', true) = 'plateforme')
    WITH CHECK (current_setting('app.portee', true) = 'plateforme');
GRANT USAGE ON SCHEMA locataire TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON locataire.locataire TO ${role_application};
--rollback DROP POLICY isolation_locataire ON locataire.locataire;
--rollback REVOKE ALL ON locataire.locataire FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA locataire FROM ${role_application};

--changeset vinafood:locataire:003-destruction
-- MT-09 b : demande de destruction du tenant, puis son attestation (décompte par table, empreinte, expiration déclarée des
-- sauvegardes), portées par le registre des tenants lui-même : seule table visible de la portée plateforme (ADR 0011, ADR 0017).
ALTER TABLE locataire.locataire ADD COLUMN destruction JSONB;
--rollback ALTER TABLE locataire.locataire DROP COLUMN destruction;

--changeset vinafood:locataire:004-fonction-destruction splitStatements:false
-- ADR 0017 : seule cette fonction détruit les données d'un tenant. Portée plateforme et tenant suspendu exigés ; toutes les tables
-- portant locataire_id (hors registre des tenants), par passes successives pour respecter les clés étrangères ; le tenant de la
-- transaction est posé pour que la RLS forcée s'applique aussi au propriétaire.
CREATE FUNCTION locataire.detruire_tenant(p_locataire UUID) RETURNS JSONB
    LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog, pg_temp AS $$
DECLARE
    v_restantes TEXT[];
    v_bloquees  TEXT[];
    v_table     TEXT;
    v_detruites BIGINT;
    v_progres   BOOLEAN;
    v_decompte  JSONB := '{}'::jsonb;
BEGIN
    IF current_setting('app.portee', true) IS DISTINCT FROM 'plateforme' THEN
        RAISE EXCEPTION 'locataire.detruire_tenant : portée plateforme exigée' USING ERRCODE = '42501';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM locataire.locataire WHERE locataire_id = p_locataire AND motif_suspension IS NOT NULL) THEN
        RAISE EXCEPTION 'locataire.detruire_tenant : tenant inconnu ou actif' USING ERRCODE = '22023';
    END IF;
    PERFORM set_config('app.locataire_id', p_locataire::text, true);
    SELECT array_agg(format('%I.%I', c.table_schema, c.table_name) ORDER BY c.table_schema, c.table_name) INTO v_restantes
    FROM information_schema.columns c
    JOIN information_schema.tables t ON t.table_schema = c.table_schema AND t.table_name = c.table_name
    WHERE c.column_name = 'locataire_id' AND t.table_type = 'BASE TABLE'
      AND c.table_schema NOT IN ('locataire', 'public', 'pg_catalog', 'information_schema');
    WHILE cardinality(coalesce(v_restantes, '{}')) > 0 LOOP
        v_progres := false;
        v_bloquees := '{}';
        FOREACH v_table IN ARRAY v_restantes LOOP
            BEGIN
                EXECUTE format('DELETE FROM %s WHERE locataire_id = $1', v_table) USING p_locataire;
                GET DIAGNOSTICS v_detruites = ROW_COUNT;
                v_decompte := v_decompte || jsonb_build_object(v_table, v_detruites);
                v_progres := true;
            EXCEPTION WHEN foreign_key_violation THEN
                v_bloquees := v_bloquees || v_table;
            END;
        END LOOP;
        IF NOT v_progres THEN
            RAISE EXCEPTION 'locataire.detruire_tenant : dépendances circulaires entre %', v_bloquees USING ERRCODE = '23503';
        END IF;
        v_restantes := v_bloquees;
    END LOOP;
    PERFORM set_config('app.locataire_id', '', true);
    UPDATE locataire.locataire SET motif_suspension = 'Données détruites (MT-09 b)', modifie_le = now() WHERE locataire_id = p_locataire;
    RETURN v_decompte;
END;
$$;
REVOKE ALL ON FUNCTION locataire.detruire_tenant(UUID) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION locataire.detruire_tenant(UUID) TO ${role_application};
--rollback DROP FUNCTION locataire.detruire_tenant(UUID);

--changeset vinafood:locataire:005-modules
-- MT-10 a (ADR 0019) : modules fonctionnels désactivés pour le tenant ; vide = tous actifs (aucun tenant existant ne perd de fonction).
-- Porté par le registre des tenants, seule table de la portée plateforme (ADR 0011).
ALTER TABLE locataire.locataire ADD COLUMN modules_inactifs TEXT[] NOT NULL DEFAULT '{}';
--rollback ALTER TABLE locataire.locataire DROP COLUMN modules_inactifs;

--changeset vinafood:locataire:006-offres
-- MT-10 b (ADR 0020) : catalogue des offres, donnée de l'éditeur, dans le schéma plateforme (aucune donnée de tenant). Lecture et
-- écriture en portée plateforme ; un tenant ne lit que l'offre désignée par sa ligne du registre (que sa RLS lui montre seule).
CREATE SCHEMA IF NOT EXISTS plateforme;
CREATE TABLE plateforme.offre (
    offre_id           UUID         NOT NULL,
    code               VARCHAR(40)  NOT NULL,
    nom                VARCHAR(150) NOT NULL,
    modules_inclus     TEXT[]       NOT NULL DEFAULT '{}',
    modules_optionnels TEXT[]       NOT NULL DEFAULT '{}',
    licences_incluses  INTEGER      NOT NULL,
    plafond_licences   INTEGER,
    cree_le            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT offre_pk PRIMARY KEY (offre_id),
    CONSTRAINT offre_code_uk UNIQUE (code),
    CONSTRAINT offre_licences_ck CHECK (licences_incluses >= 0
        AND (plafond_licences IS NULL OR plafond_licences >= licences_incluses))
);
ALTER TABLE locataire.locataire ADD COLUMN offre_id UUID CONSTRAINT locataire_offre_fk REFERENCES plateforme.offre (offre_id);
ALTER TABLE plateforme.offre ENABLE ROW LEVEL SECURITY;
ALTER TABLE plateforme.offre FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_plateforme ON plateforme.offre
    USING (current_setting('app.portee', true) = 'plateforme'
           OR offre_id IN (SELECT l.offre_id FROM locataire.locataire l))
    WITH CHECK (current_setting('app.portee', true) = 'plateforme');
GRANT USAGE ON SCHEMA plateforme TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON plateforme.offre TO ${role_application};
--rollback ALTER TABLE locataire.locataire DROP COLUMN offre_id;
--rollback DROP POLICY isolation_plateforme ON plateforme.offre;
--rollback REVOKE ALL ON plateforme.offre FROM ${role_application};
--rollback DROP TABLE plateforme.offre;
--rollback REVOKE USAGE ON SCHEMA plateforme FROM ${role_application};
--rollback DROP SCHEMA plateforme;

--changeset vinafood:locataire:007-facturation
-- MT-10 c (ADR 0021) : tarifs portés par l'offre, taxes et préfactures de la plateforme, en portée plateforme seulement. La
-- préfacture désigne le tenant par locataire_facture (ni locataire_id ni clé étrangère) : pièce comptable de l'éditeur, conservée
-- après la destruction des données du tenant (ADR 0017).
ALTER TABLE plateforme.offre ADD COLUMN prix_abonnement NUMERIC(12, 2) NOT NULL DEFAULT 0;
ALTER TABLE plateforme.offre ADD COLUMN prix_licence_sus NUMERIC(12, 2) NOT NULL DEFAULT 0;
ALTER TABLE plateforme.offre ADD COLUMN prix_modules_codes TEXT[] NOT NULL DEFAULT '{}';
ALTER TABLE plateforme.offre ADD COLUMN prix_modules_montants NUMERIC(12, 2)[] NOT NULL DEFAULT '{}';
ALTER TABLE plateforme.offre ADD CONSTRAINT offre_prix_ck CHECK (prix_abonnement >= 0 AND prix_licence_sus >= 0
    AND cardinality(prix_modules_codes) = cardinality(prix_modules_montants));
CREATE TABLE plateforme.taxe (
    taxe_id  UUID          NOT NULL,
    code     VARCHAR(20)   NOT NULL,
    libelle  VARCHAR(100)  NOT NULL,
    taux     NUMERIC(6, 3) NOT NULL,
    ordre    INTEGER       NOT NULL,
    active   BOOLEAN       NOT NULL,
    CONSTRAINT taxe_pk PRIMARY KEY (taxe_id),
    CONSTRAINT taxe_code_uk UNIQUE (code),
    CONSTRAINT taxe_taux_ck CHECK (taux >= 0 AND taux <= 100)
);
CREATE TABLE plateforme.prefacture (
    prefacture_id     UUID           NOT NULL,
    periode           CHAR(7)        NOT NULL,
    locataire_facture UUID           NOT NULL,
    code_locataire    VARCHAR(40)    NOT NULL,
    nom_locataire     VARCHAR(150)   NOT NULL,
    lignes            JSONB          NOT NULL,
    taxes             JSONB          NOT NULL,
    sous_total        NUMERIC(14, 2) NOT NULL,
    total             NUMERIC(14, 2) NOT NULL,
    validee_par       VARCHAR(200),
    validee_le        TIMESTAMPTZ,
    calculee_le       TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT prefacture_pk PRIMARY KEY (prefacture_id),
    CONSTRAINT prefacture_periode_uk UNIQUE (locataire_facture, periode)
);
ALTER TABLE plateforme.taxe ENABLE ROW LEVEL SECURITY;
ALTER TABLE plateforme.taxe FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_plateforme ON plateforme.taxe
    USING (current_setting('app.portee', true) = 'plateforme') WITH CHECK (current_setting('app.portee', true) = 'plateforme');
ALTER TABLE plateforme.prefacture ENABLE ROW LEVEL SECURITY;
ALTER TABLE plateforme.prefacture FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_plateforme ON plateforme.prefacture
    USING (current_setting('app.portee', true) = 'plateforme') WITH CHECK (current_setting('app.portee', true) = 'plateforme');
GRANT SELECT, INSERT, UPDATE ON plateforme.taxe, plateforme.prefacture TO ${role_application};
--rollback DROP TABLE plateforme.prefacture;
--rollback DROP TABLE plateforme.taxe;
--rollback ALTER TABLE plateforme.offre DROP CONSTRAINT offre_prix_ck, DROP COLUMN prix_abonnement, DROP COLUMN prix_licence_sus, DROP COLUMN prix_modules_codes, DROP COLUMN prix_modules_montants;

--changeset vinafood:locataire:008-fournisseur-identite
-- MT-12 a (ADR 0036) : fournisseur d'identité OIDC du tenant (client public, aucun secret), porté par le registre des tenants, seule
-- table de la portée plateforme (ADR 0011). Un émetteur ne désigne qu'un tenant.
ALTER TABLE locataire.locataire ADD COLUMN fournisseur_identite JSONB;
CREATE UNIQUE INDEX locataire_emetteur_uk ON locataire.locataire ((fournisseur_identite ->> 'emetteur'));
--rollback ALTER TABLE locataire.locataire DROP COLUMN fournisseur_identite;

--changeset vinafood:locataire:009-vm05-microbiologie-inactive-par-defaut
-- VM-05 (ADR 0043) : la microbiologie est inactive pour chaque tenant tant que l'opérateur ne l'active pas dans la console
-- (MT-10 a) : un tenant existant reçoit ses cultures exactement comme avant VM-05 ; un tenant créé ensuite naît sans elle.
SELECT set_config('app.portee', 'plateforme', true);
ALTER TABLE locataire.locataire ALTER COLUMN modules_inactifs SET DEFAULT '{microbiologie}';
UPDATE locataire.locataire SET modules_inactifs = array_append(modules_inactifs, 'microbiologie')
WHERE NOT ('microbiologie' = ANY (modules_inactifs));
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback UPDATE locataire.locataire SET modules_inactifs = array_remove(modules_inactifs, 'microbiologie');
--rollback ALTER TABLE locataire.locataire ALTER COLUMN modules_inactifs SET DEFAULT '{}';
