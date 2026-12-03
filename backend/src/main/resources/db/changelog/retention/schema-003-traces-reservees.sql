--liquibase formatted sql

--changeset vinafood:retention:006-traces-reservees splitStatements:false
-- VM-04b : une trace RECU n'est jamais validée (réservation dans l'unité de travail, propagation MANDATORY) ; si un arrêt brutal en
-- laissait une malgré tout, elle quitte les données actives avec la catégorie QUARANTAINE_MESSAGES (un an par défaut). Seules les
-- branches de cette catégorie changent.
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
    IF p_categorie = 'TRACES_MESSAGES' THEN
        DELETE FROM integration.message WHERE ctid IN (SELECT ctid FROM integration.message WHERE locataire_id = p_locataire
            AND statut IN ('TRAITE', 'SANS_EFFET') AND recu_le < p_avant ORDER BY recu_le LIMIT p_limite);
    ELSIF p_categorie = 'QUARANTAINE_MESSAGES' THEN
        -- Traces en exception jamais traitées, et traces RECU orphelines (jamais validées en principe : arrêt brutal) ; le
        -- contenu chiffré part avec elles (ON DELETE CASCADE).
        DELETE FROM integration.message WHERE ctid IN (SELECT ctid FROM integration.message WHERE locataire_id = p_locataire
            AND statut IN ('EXCEPTION', 'RECU') AND recu_le < p_avant ORDER BY recu_le LIMIT p_limite);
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
    ELSIF p_categorie = 'QUARANTAINE_MESSAGES' THEN
        -- La trace (en-tête et motif) est archivée ; le contenu chiffré ne l'est jamais : il part avec la trace (ON DELETE CASCADE).
        WITH cibles AS (
            SELECT m.id, m.recu_le, to_jsonb(m) AS contenu FROM integration.message m WHERE m.locataire_id = p_locataire
                AND m.statut IN ('EXCEPTION', 'RECU') AND m.recu_le < p_avant ORDER BY m.recu_le LIMIT p_limite),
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
--rollback SELECT 1;
