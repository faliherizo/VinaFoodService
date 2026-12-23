--liquibase formatted sql

--changeset vinafood:retention:012-journal-saisies splitStatements:false
-- VF-83 (EF-62, ENF-05 ; hypothèse de travail sur Q-38) : catégorie JOURNAL_SAISIES (famille AUDIT, 365 à 3 650 jours, 730 par
-- défaut). Les traces du journal des saisies (audit.trace_saisie, VF-31, ADR 0156) quittent les données actives à l'échéance de la
-- durée du tenant, comptée depuis l'instant de la saisie : destruction, ou archivage si le tenant fixe une durée d'archivage. Le
-- rôle applicatif garde SELECT et INSERT seulement (ajout seul) : seule la fonction, propriétaire, retire des lignes. L'index
-- trace_saisie_recentes_ix (locataire_id, saisie_le DESC, id DESC) borne la lecture des plus anciennes traces du tenant. Les
-- fonctions sont reprises en entier depuis retention:011-avis-alertes ; seules les branches de la catégorie s'ajoutent, et disposer
-- admet la catégorie.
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
    ELSIF p_categorie = 'AVIS_ALERTES' THEN
        -- Avis lus et non lus : l'échéance court depuis l'émission (VF-56) ; l'alerte elle-même est calculée à la lecture.
        DELETE FROM pilotage.avis_alerte WHERE ctid IN (SELECT ctid FROM pilotage.avis_alerte
            WHERE locataire_id = p_locataire AND emis_le < p_avant ORDER BY emis_le LIMIT p_limite);
    ELSIF p_categorie = 'JOURNAL_SAISIES' THEN
        -- Traces des saisies : l'échéance court depuis l'instant de la saisie (VF-83).
        DELETE FROM audit.trace_saisie WHERE ctid IN (SELECT ctid FROM audit.trace_saisie
            WHERE locataire_id = p_locataire AND saisie_le < p_avant ORDER BY saisie_le LIMIT p_limite);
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
    ELSIF p_categorie = 'AVIS_ALERTES' THEN
        WITH cibles AS (
            SELECT a.id, a.emis_le, to_jsonb(a) AS contenu FROM pilotage.avis_alerte a WHERE a.locataire_id = p_locataire
                AND a.emis_le < p_avant ORDER BY a.emis_le LIMIT p_limite),
        copie AS (
            INSERT INTO archive.document (locataire_id, famille, categorie, source_id, reference_le, archive_le, contenu)
            SELECT p_locataire, 'ADMINISTRATIVE', p_categorie, id, emis_le, now(), contenu FROM cibles RETURNING source_id)
        DELETE FROM pilotage.avis_alerte a USING copie WHERE a.locataire_id = p_locataire AND a.id = copie.source_id;
    ELSIF p_categorie = 'JOURNAL_SAISIES' THEN
        WITH cibles AS (
            SELECT t.id, t.saisie_le, to_jsonb(t) AS contenu FROM audit.trace_saisie t WHERE t.locataire_id = p_locataire
                AND t.saisie_le < p_avant ORDER BY t.saisie_le LIMIT p_limite),
        copie AS (
            INSERT INTO archive.document (locataire_id, famille, categorie, source_id, reference_le, archive_le, contenu)
            SELECT p_locataire, 'AUDIT', p_categorie, id, saisie_le, now(), contenu FROM cibles RETURNING source_id)
        DELETE FROM audit.trace_saisie t USING copie WHERE t.locataire_id = p_locataire AND t.id = copie.source_id;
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
    IF p_categorie NOT IN ('EVENEMENTS_SECURITE', 'NOTIFICATIONS', 'CONSULTATIONS_SENSIBLES', 'JOURNAL_ACCES',
                            'AVIS_ALERTES', 'JOURNAL_SAISIES') THEN
        RAISE EXCEPTION 'retention.disposer : catégorie inconnue' USING ERRCODE = '22023';
    END IF;
    DELETE FROM archive.document WHERE ctid IN (SELECT ctid FROM archive.document WHERE locataire_id = p_locataire
        AND categorie = p_categorie AND archive_le < p_avant ORDER BY archive_le LIMIT p_limite);
    GET DIAGNOSTICS v_detruites = ROW_COUNT;
    RETURN v_detruites;
END;
$$;
--rollback SELECT 1;
