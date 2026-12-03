--liquibase formatted sql

--changeset vinafood:retention:001-politique-et-registre
-- MT-08 b : durées de conservation fixées par le tenant (aucune par défaut) et registre des purges, en ajout seul (ADR 0015).
CREATE SCHEMA IF NOT EXISTS retention;
CREATE TABLE retention.politique (
    locataire_id UUID  NOT NULL,
    durees       JSONB NOT NULL DEFAULT '{}'::jsonb,
    CONSTRAINT politique_pk PRIMARY KEY (locataire_id)
);
CREATE TABLE retention.purge (
    locataire_id UUID        NOT NULL,
    id           UUID        NOT NULL,
    categorie    VARCHAR(40) NOT NULL,
    avant        TIMESTAMPTZ NOT NULL,
    detruites    INTEGER     NOT NULL CONSTRAINT purge_detruites_ck CHECK (detruites > 0),
    executee_le  TIMESTAMPTZ NOT NULL,
    CONSTRAINT purge_pk PRIMARY KEY (locataire_id, id)
);
CREATE INDEX purge_recentes_ix ON retention.purge (locataire_id, executee_le DESC);
ALTER TABLE retention.politique ENABLE ROW LEVEL SECURITY;
ALTER TABLE retention.politique FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON retention.politique
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE retention.purge ENABLE ROW LEVEL SECURITY;
ALTER TABLE retention.purge FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON retention.purge
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA retention TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON retention.politique TO ${role_application};
GRANT SELECT, INSERT ON retention.purge TO ${role_application};
--rollback DROP TABLE retention.purge;
--rollback DROP TABLE retention.politique;
--rollback DROP SCHEMA retention;

--changeset vinafood:retention:002-fonction-purge splitStatements:false
-- ADR 0015 : seule cette fonction détruit. Liste blanche des catégories (aucun SQL dynamique), tenant de la transaction exigé ;
-- la RLS forcée s'applique aussi au propriétaire : seules les lignes du tenant sont visibles. États terminés seulement.
CREATE FUNCTION retention.purger(p_categorie TEXT, p_locataire UUID, p_avant TIMESTAMPTZ, p_limite INTEGER) RETURNS INTEGER
    LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog, pg_temp AS $$
DECLARE
    v_detruites INTEGER;
BEGIN
    IF p_locataire IS NULL OR p_locataire IS DISTINCT FROM NULLIF(current_setting('app.locataire_id', true), '')::uuid THEN
        RAISE EXCEPTION 'retention.purger : tenant différent de celui de la transaction' USING ERRCODE = '42501';
    END IF;
    IF p_avant IS NULL OR p_limite IS NULL OR p_limite < 1 OR p_limite > 5000 THEN
        RAISE EXCEPTION 'retention.purger : date limite absente ou lot hors 1-5000' USING ERRCODE = '22023';
    END IF;
    IF p_categorie = 'TRACES_MESSAGES' THEN
        DELETE FROM integration.message WHERE ctid IN (SELECT ctid FROM integration.message WHERE locataire_id = p_locataire
            AND statut IN ('TRAITE', 'SANS_EFFET') AND recu_le < p_avant ORDER BY recu_le LIMIT p_limite);
    ELSIF p_categorie = 'NOTIFICATIONS' THEN
        DELETE FROM notification.notification WHERE ctid IN (SELECT ctid FROM notification.notification
            WHERE locataire_id = p_locataire AND statut IN ('ENVOYEE', 'ECHEC') AND preparee < p_avant ORDER BY preparee LIMIT p_limite);
    ELSIF p_categorie = 'CONSULTATIONS_SENSIBLES' THEN
        DELETE FROM audit.consultation_sensible WHERE ctid IN (SELECT ctid FROM audit.consultation_sensible
            WHERE locataire_id = p_locataire AND horodatage < p_avant ORDER BY horodatage LIMIT p_limite);
    ELSE
        RAISE EXCEPTION 'retention.purger : catégorie inconnue' USING ERRCODE = '22023';
    END IF;
    GET DIAGNOSTICS v_detruites = ROW_COUNT;
    RETURN v_detruites;
END;
$$;
REVOKE ALL ON FUNCTION retention.purger(TEXT, UUID, TIMESTAMPTZ, INTEGER) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION retention.purger(TEXT, UUID, TIMESTAMPTZ, INTEGER) TO ${role_application};
--rollback DROP FUNCTION retention.purger(TEXT, UUID, TIMESTAMPTZ, INTEGER);

--changeset vinafood:retention:003-archive-et-disposition
-- MT-08 c (ADR 0031) : archive des données échues (schéma dédié, documents JSONB, RLS forcée, lecture seule pour le rôle applicatif),
-- durées d'archivage par catégorie, registre étendu (opération, acteur), demandes de disposition approuvées par une autre personne.
CREATE SCHEMA IF NOT EXISTS archive;
CREATE TABLE archive.document (
    locataire_id UUID        NOT NULL,
    id           UUID        NOT NULL DEFAULT gen_random_uuid(),
    famille      VARCHAR(20) NOT NULL CONSTRAINT document_famille_ck CHECK (famille IN ('CLINIQUE', 'SURVEILLANCE', 'ADMINISTRATIVE', 'AUDIT')),
    categorie    VARCHAR(40) NOT NULL,
    source_id    UUID        NOT NULL,
    reference_le TIMESTAMPTZ NOT NULL,
    archive_le   TIMESTAMPTZ NOT NULL,
    contenu      JSONB       NOT NULL,
    CONSTRAINT document_pk PRIMARY KEY (locataire_id, id)
);
CREATE INDEX document_categorie_ix ON archive.document (locataire_id, categorie, archive_le);
ALTER TABLE archive.document ENABLE ROW LEVEL SECURITY;
ALTER TABLE archive.document FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON archive.document
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA archive TO ${role_application};
GRANT SELECT ON archive.document TO ${role_application};
ALTER TABLE retention.politique ADD COLUMN archivages JSONB NOT NULL DEFAULT '{}'::jsonb;
ALTER TABLE retention.purge
    ADD COLUMN operation VARCHAR(20) NOT NULL DEFAULT 'DESTRUCTION'
        CONSTRAINT purge_operation_ck CHECK (operation IN ('ARCHIVAGE', 'DESTRUCTION', 'DISPOSITION')),
    ADD COLUMN acteur VARCHAR(255) NOT NULL DEFAULT 'tache-planifiee';
CREATE TABLE retention.disposition (
    locataire_id  UUID         NOT NULL,
    id            UUID         NOT NULL,
    categorie     VARCHAR(40)  NOT NULL,
    demandee_par  VARCHAR(255) NOT NULL,
    demandee_le   TIMESTAMPTZ  NOT NULL,
    approuvee_par VARCHAR(255),
    approuvee_le  TIMESTAMPTZ,
    volume        INTEGER,
    CONSTRAINT disposition_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT disposition_approbation_ck CHECK ((approuvee_par IS NULL) = (approuvee_le IS NULL)
        AND (approuvee_par IS NULL OR approuvee_par <> demandee_par))
);
CREATE INDEX disposition_recentes_ix ON retention.disposition (locataire_id, demandee_le DESC);
ALTER TABLE retention.disposition ENABLE ROW LEVEL SECURITY;
ALTER TABLE retention.disposition FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON retention.disposition
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON retention.disposition TO ${role_application};
--rollback REVOKE ALL ON retention.disposition FROM ${role_application};
--rollback DROP TABLE retention.disposition;
--rollback ALTER TABLE retention.purge DROP COLUMN acteur, DROP COLUMN operation;
--rollback ALTER TABLE retention.politique DROP COLUMN archivages;
--rollback REVOKE ALL ON archive.document FROM ${role_application};
--rollback REVOKE USAGE ON SCHEMA archive FROM ${role_application};
--rollback DROP TABLE archive.document;
--rollback DROP SCHEMA archive;

--changeset vinafood:retention:004-fonctions-archivage splitStatements:false
-- ADR 0031 : seules ces fonctions archivent et disposent. Mêmes garanties que retention.purger (liste blanche, tenant de la transaction,
-- lot borné) ; la RLS forcée s'applique au propriétaire. Une ligne archivée est copiée puis retirée dans la même instruction.
CREATE FUNCTION retention.archiver(p_categorie TEXT, p_locataire UUID, p_avant TIMESTAMPTZ, p_limite INTEGER) RETURNS INTEGER
    LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog, pg_temp AS $$
DECLARE
    v_archivees INTEGER;
BEGIN
    IF p_locataire IS NULL OR p_locataire IS DISTINCT FROM NULLIF(current_setting('app.locataire_id', true), '')::uuid THEN
        RAISE EXCEPTION 'retention.archiver : tenant différent de celui de la transaction' USING ERRCODE = '42501';
    END IF;
    IF p_avant IS NULL OR p_limite IS NULL OR p_limite < 1 OR p_limite > 5000 THEN
        RAISE EXCEPTION 'retention.archiver : date limite absente ou lot hors 1-5000' USING ERRCODE = '22023';
    END IF;
    IF p_categorie = 'SEJOURS_CLOS' THEN
        WITH cibles AS (
            SELECT s.id, s.sorti_le, jsonb_build_object('sejour', to_jsonb(s), 'mouvements', COALESCE((SELECT jsonb_agg(to_jsonb(m) ORDER BY m.rang)
                FROM parcours.mouvement m WHERE m.locataire_id = s.locataire_id AND m.sejour_id = s.id), '[]'::jsonb)) AS contenu
            FROM parcours.sejour s WHERE s.locataire_id = p_locataire AND s.sorti_le IS NOT NULL AND s.sorti_le < p_avant::timestamp
            ORDER BY s.sorti_le LIMIT p_limite),
        copie AS (
            INSERT INTO archive.document (locataire_id, famille, categorie, source_id, reference_le, archive_le, contenu)
            SELECT p_locataire, 'CLINIQUE', p_categorie, id, sorti_le::timestamptz, now(), contenu FROM cibles RETURNING source_id),
        mouvements AS (
            DELETE FROM parcours.mouvement m USING copie WHERE m.locataire_id = p_locataire AND m.sejour_id = copie.source_id)
        DELETE FROM parcours.sejour s USING copie WHERE s.locataire_id = p_locataire AND s.id = copie.source_id;
    ELSIF p_categorie = 'TRACES_MESSAGES' THEN
        WITH cibles AS (
            SELECT m.id, m.recu_le, to_jsonb(m) AS contenu FROM integration.message m WHERE m.locataire_id = p_locataire
                AND m.statut IN ('TRAITE', 'SANS_EFFET') AND m.recu_le < p_avant ORDER BY m.recu_le LIMIT p_limite),
        copie AS (
            INSERT INTO archive.document (locataire_id, famille, categorie, source_id, reference_le, archive_le, contenu)
            SELECT p_locataire, 'ADMINISTRATIVE', p_categorie, id, recu_le, now(), contenu FROM cibles RETURNING source_id)
        DELETE FROM integration.message m USING copie WHERE m.locataire_id = p_locataire AND m.id = copie.source_id;
    ELSIF p_categorie = 'NOTIFICATIONS' THEN
        WITH cibles AS (
            SELECT n.id, n.preparee, to_jsonb(n) AS contenu FROM notification.notification n WHERE n.locataire_id = p_locataire
                AND n.statut IN ('ENVOYEE', 'ECHEC') AND n.preparee < p_avant ORDER BY n.preparee LIMIT p_limite),
        copie AS (
            INSERT INTO archive.document (locataire_id, famille, categorie, source_id, reference_le, archive_le, contenu)
            SELECT p_locataire, 'ADMINISTRATIVE', p_categorie, id, preparee, now(), contenu FROM cibles RETURNING source_id)
        DELETE FROM notification.notification n USING copie WHERE n.locataire_id = p_locataire AND n.id = copie.source_id;
    ELSIF p_categorie = 'CONSULTATIONS_SENSIBLES' THEN
        WITH cibles AS (
            SELECT c.id, c.horodatage, to_jsonb(c) AS contenu FROM audit.consultation_sensible c WHERE c.locataire_id = p_locataire
                AND c.horodatage < p_avant ORDER BY c.horodatage LIMIT p_limite),
        copie AS (
            INSERT INTO archive.document (locataire_id, famille, categorie, source_id, reference_le, archive_le, contenu)
            SELECT p_locataire, 'AUDIT', p_categorie, id, horodatage, now(), contenu FROM cibles RETURNING source_id)
        DELETE FROM audit.consultation_sensible c USING copie WHERE c.locataire_id = p_locataire AND c.id = copie.source_id;
    ELSE
        RAISE EXCEPTION 'retention.archiver : catégorie inconnue' USING ERRCODE = '22023';
    END IF;
    GET DIAGNOSTICS v_archivees = ROW_COUNT;
    RETURN v_archivees;
END;
$$;
CREATE FUNCTION retention.disposer(p_categorie TEXT, p_locataire UUID, p_avant TIMESTAMPTZ, p_limite INTEGER) RETURNS INTEGER
    LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog, pg_temp AS $$
DECLARE
    v_detruites INTEGER;
BEGIN
    IF p_locataire IS NULL OR p_locataire IS DISTINCT FROM NULLIF(current_setting('app.locataire_id', true), '')::uuid THEN
        RAISE EXCEPTION 'retention.disposer : tenant différent de celui de la transaction' USING ERRCODE = '42501';
    END IF;
    IF p_avant IS NULL OR p_limite IS NULL OR p_limite < 1 OR p_limite > 5000 THEN
        RAISE EXCEPTION 'retention.disposer : date limite absente ou lot hors 1-5000' USING ERRCODE = '22023';
    END IF;
    IF p_categorie NOT IN ('SEJOURS_CLOS', 'TRACES_MESSAGES', 'NOTIFICATIONS', 'CONSULTATIONS_SENSIBLES') THEN
        RAISE EXCEPTION 'retention.disposer : catégorie inconnue' USING ERRCODE = '22023';
    END IF;
    DELETE FROM archive.document WHERE ctid IN (SELECT ctid FROM archive.document WHERE locataire_id = p_locataire
        AND categorie = p_categorie AND archive_le < p_avant ORDER BY archive_le LIMIT p_limite);
    GET DIAGNOSTICS v_detruites = ROW_COUNT;
    RETURN v_detruites;
END;
$$;
REVOKE ALL ON FUNCTION retention.archiver(TEXT, UUID, TIMESTAMPTZ, INTEGER) FROM PUBLIC;
REVOKE ALL ON FUNCTION retention.disposer(TEXT, UUID, TIMESTAMPTZ, INTEGER) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION retention.archiver(TEXT, UUID, TIMESTAMPTZ, INTEGER) TO ${role_application};
GRANT EXECUTE ON FUNCTION retention.disposer(TEXT, UUID, TIMESTAMPTZ, INTEGER) TO ${role_application};
--rollback DROP FUNCTION retention.disposer(TEXT, UUID, TIMESTAMPTZ, INTEGER);
--rollback DROP FUNCTION retention.archiver(TEXT, UUID, TIMESTAMPTZ, INTEGER);
