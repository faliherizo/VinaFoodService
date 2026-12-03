--liquibase formatted sql

--changeset vinafood:retention:010-socle-alimentaire splitStatements:false
-- ADR 0105 : catégories de conservation du socle de VinaFoodService. Les catégories héritées de VinaMedic dont la table n'existe plus
-- (SEJOURS_CLOS, INTERVENTIONS, TRACES_MESSAGES, QUARANTAINE_MESSAGES) sont retirées des trois fonctions ; EVENEMENTS_SECURITE
-- (famille protégée SECURITE) archive les événements de sécurité clos. Chaque module alimentaire ajoute ses catégories avec sa story,
-- par un changeset qui reprend les fonctions en entier. Aucun document archivé n'existe : la contrainte des familles est remplacée.
ALTER TABLE archive.document DROP CONSTRAINT document_famille_ck;
ALTER TABLE archive.document ADD CONSTRAINT document_famille_ck CHECK (famille IN ('SECURITE', 'ADMINISTRATIVE', 'AUDIT'));
CREATE OR REPLACE FUNCTION retention.purger(p_categorie TEXT, p_locataire UUID, p_avant TIMESTAMPTZ, p_limite INTEGER) RETURNS INTEGER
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
    IF p_categorie = 'NOTIFICATIONS' THEN
        DELETE FROM notification.notification WHERE ctid IN (SELECT ctid FROM notification.notification
            WHERE locataire_id = p_locataire AND statut IN ('ENVOYEE', 'ECHEC') AND preparee < p_avant ORDER BY preparee LIMIT p_limite);
    ELSIF p_categorie = 'CONSULTATIONS_SENSIBLES' THEN
        DELETE FROM audit.consultation_sensible WHERE ctid IN (SELECT ctid FROM audit.consultation_sensible
            WHERE locataire_id = p_locataire AND horodatage < p_avant ORDER BY horodatage LIMIT p_limite);
    ELSIF p_categorie = 'JOURNAL_ACCES' THEN
        DELETE FROM identite.journal_acces WHERE ctid IN (SELECT ctid FROM identite.journal_acces
            WHERE locataire_id = p_locataire AND horodatage < p_avant ORDER BY horodatage LIMIT p_limite);
    ELSE
        -- Une catégorie protégée (EVENEMENTS_SECURITE) n'est jamais détruite directement : elle est archivée, puis disposée.
        RAISE EXCEPTION 'retention.purger : catégorie inconnue' USING ERRCODE = '22023';
    END IF;
    GET DIAGNOSTICS v_detruites = ROW_COUNT;
    RETURN v_detruites;
END;
$$;
CREATE OR REPLACE FUNCTION retention.archiver(p_categorie TEXT, p_locataire UUID, p_avant TIMESTAMPTZ, p_limite INTEGER) RETURNS INTEGER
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
    IF p_categorie = 'EVENEMENTS_SECURITE' THEN
        -- Un événement encore ouvert reste actif quelle que soit sa date : l'échéance court depuis sa clôture.
        WITH cibles AS (
            SELECT e.id, e.clos_le, to_jsonb(e) AS contenu FROM incident.evenement_securite e WHERE e.locataire_id = p_locataire
                AND e.clos_le IS NOT NULL AND e.clos_le < p_avant ORDER BY e.clos_le LIMIT p_limite),
        copie AS (
            INSERT INTO archive.document (locataire_id, famille, categorie, source_id, reference_le, archive_le, contenu)
            SELECT p_locataire, 'SECURITE', p_categorie, id, clos_le, now(), contenu FROM cibles RETURNING source_id)
        DELETE FROM incident.evenement_securite e USING copie WHERE e.locataire_id = p_locataire AND e.id = copie.source_id;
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
    ELSIF p_categorie = 'JOURNAL_ACCES' THEN
        WITH cibles AS (
            SELECT j.id, j.horodatage, to_jsonb(j) AS contenu FROM identite.journal_acces j WHERE j.locataire_id = p_locataire
                AND j.horodatage < p_avant ORDER BY j.horodatage LIMIT p_limite),
        copie AS (
            INSERT INTO archive.document (locataire_id, famille, categorie, source_id, reference_le, archive_le, contenu)
            SELECT p_locataire, 'AUDIT', p_categorie, id, horodatage, now(), contenu FROM cibles RETURNING source_id)
        DELETE FROM identite.journal_acces j USING copie WHERE j.locataire_id = p_locataire AND j.id = copie.source_id;
    ELSE
        RAISE EXCEPTION 'retention.archiver : catégorie inconnue' USING ERRCODE = '22023';
    END IF;
    GET DIAGNOSTICS v_archivees = ROW_COUNT;
    RETURN v_archivees;
END;
$$;
CREATE OR REPLACE FUNCTION retention.disposer(p_categorie TEXT, p_locataire UUID, p_avant TIMESTAMPTZ, p_limite INTEGER) RETURNS INTEGER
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
    IF p_categorie NOT IN ('EVENEMENTS_SECURITE', 'NOTIFICATIONS', 'CONSULTATIONS_SENSIBLES', 'JOURNAL_ACCES') THEN
        RAISE EXCEPTION 'retention.disposer : catégorie inconnue' USING ERRCODE = '22023';
    END IF;
    DELETE FROM archive.document WHERE ctid IN (SELECT ctid FROM archive.document WHERE locataire_id = p_locataire
        AND categorie = p_categorie AND archive_le < p_avant ORDER BY archive_le LIMIT p_limite);
    GET DIAGNOSTICS v_detruites = ROW_COUNT;
    RETURN v_detruites;
END;
$$;
--rollback SELECT 1;
