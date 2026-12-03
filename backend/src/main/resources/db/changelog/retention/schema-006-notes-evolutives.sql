--liquibase formatted sql

--changeset vinafood:retention:009-notes-evolutives splitStatements:false
-- VM-13 (EF-14, EF-15, ADR 0054) : les notes évolutives, leurs versions et leurs signatures suivent leur intervention dans la
-- catégorie INTERVENTIONS. La fonction archiver est reprise en entier depuis retention:008-interventions ; seule la branche
-- INTERVENTIONS change (notes copiées dans le document archivé, échéance sur la dernière activité de l'intervention ou de ses notes).
-- purger et disposer sont inchangées.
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
    ELSIF p_categorie = 'JOURNAL_ACCES' THEN
        WITH cibles AS (
            SELECT j.id, j.horodatage, to_jsonb(j) AS contenu FROM identite.journal_acces j WHERE j.locataire_id = p_locataire
                AND j.horodatage < p_avant ORDER BY j.horodatage LIMIT p_limite),
        copie AS (
            INSERT INTO archive.document (locataire_id, famille, categorie, source_id, reference_le, archive_le, contenu)
            SELECT p_locataire, 'AUDIT', p_categorie, id, horodatage, now(), contenu FROM cibles RETURNING source_id)
        DELETE FROM identite.journal_acces j USING copie WHERE j.locataire_id = p_locataire AND j.id = copie.source_id;
    ELSIF p_categorie = 'INTERVENTIONS' THEN
        -- Intervention, tout son historique et ses notes évolutives (versions et signatures, ajout seul, ADR 0052 et 0054)
        -- archivés ensemble à l'échéance de leur dernière activité : celle de l'intervention ou de la plus récente de ses notes.
        -- Les déclencheurs n'admettent la suppression que sous app.archivage = 'INTERVENTIONS', posé ici pour la transaction de la
        -- fonction propriétaire, puis levé.
        PERFORM set_config('app.archivage', 'INTERVENTIONS', true);
        WITH cibles AS (
            SELECT i.id, i.modifie_le, jsonb_build_object('intervention', to_jsonb(i), 'entrees', COALESCE((SELECT jsonb_agg(to_jsonb(e)
                ORDER BY e.rang) FROM intervention.entree e WHERE e.locataire_id = i.locataire_id AND e.intervention_id = i.id),
                '[]'::jsonb), 'notes', COALESCE((SELECT jsonb_agg(jsonb_build_object('note', to_jsonb(n),
                    'versions', (SELECT jsonb_agg(to_jsonb(v) ORDER BY v.no) FROM intervention.version_note v
                        WHERE v.locataire_id = n.locataire_id AND v.note_id = n.id),
                    'signatures', COALESCE((SELECT jsonb_agg(to_jsonb(s) ORDER BY s.version_no) FROM intervention.signature_note s
                        WHERE s.locataire_id = n.locataire_id AND s.note_id = n.id), '[]'::jsonb)) ORDER BY n.cree_le)
                FROM intervention.note n WHERE n.locataire_id = i.locataire_id AND n.intervention_id = i.id), '[]'::jsonb)) AS contenu
            FROM intervention.intervention i WHERE i.locataire_id = p_locataire AND i.modifie_le < p_avant
                AND NOT EXISTS (SELECT 1 FROM intervention.note n WHERE n.locataire_id = i.locataire_id AND n.intervention_id = i.id
                    AND n.modifie_le >= p_avant)
            ORDER BY i.modifie_le LIMIT p_limite),
        copie AS (
            INSERT INTO archive.document (locataire_id, famille, categorie, source_id, reference_le, archive_le, contenu)
            SELECT p_locataire, 'CLINIQUE', p_categorie, id, modifie_le, now(), contenu FROM cibles RETURNING source_id),
        signatures AS (
            DELETE FROM intervention.signature_note s USING intervention.note n, copie WHERE s.locataire_id = p_locataire
                AND n.locataire_id = p_locataire AND s.note_id = n.id AND n.intervention_id = copie.source_id),
        versions AS (
            DELETE FROM intervention.version_note v USING intervention.note n, copie WHERE v.locataire_id = p_locataire
                AND n.locataire_id = p_locataire AND v.note_id = n.id AND n.intervention_id = copie.source_id),
        notes AS (
            DELETE FROM intervention.note n USING copie WHERE n.locataire_id = p_locataire AND n.intervention_id = copie.source_id),
        entrees AS (
            DELETE FROM intervention.entree e USING copie WHERE e.locataire_id = p_locataire AND e.intervention_id = copie.source_id)
        DELETE FROM intervention.intervention i USING copie WHERE i.locataire_id = p_locataire AND i.id = copie.source_id;
        GET DIAGNOSTICS v_archivees = ROW_COUNT;
        PERFORM set_config('app.archivage', '', true);
        RETURN v_archivees;
    ELSE
        RAISE EXCEPTION 'retention.archiver : catégorie inconnue' USING ERRCODE = '22023';
    END IF;
    GET DIAGNOSTICS v_archivees = ROW_COUNT;
    RETURN v_archivees;
END;
$$;
--rollback SELECT 1;
