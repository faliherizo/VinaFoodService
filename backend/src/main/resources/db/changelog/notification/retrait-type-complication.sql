--liquibase formatted sql

--changeset vinafood:notification:003-retrait-type-complication splitStatements:false
-- VF-78 : le type d'avis COMPLICATION, hérité du socle de santé (formulaires de complications), n'a aucun émetteur dans
-- VinaFoodService et quitte le code. Les destinataires qu'un tenant aurait désignés pour ce type sont retirés : la lecture les
-- ignorait déjà, l'export du tenant les aurait encore portés. Aucun émetteur ne produit de notification de ce type ; par
-- défense (base importée d'un socle antérieur), celles qui existeraient sont retirées : leur lecture échouerait sur un type
-- inconnu du code.
-- La RLS est forcée, y compris pour un propriétaire qui n'est pas superutilisateur : le registre est lu sous la portée de la
-- plateforme, puis chaque tenant sous sa propre portée, comme dans locataire.detruire_tenant. Idempotent : sur une base vierge
-- ou déjà nettoyée, aucune ligne ne change.
DO $$
DECLARE
    v_locataire UUID;
BEGIN
    PERFORM set_config('app.portee', 'plateforme', true);
    FOR v_locataire IN SELECT locataire_id FROM locataire.locataire LOOP
        PERFORM set_config('app.locataire_id', v_locataire::text, true);
        UPDATE notification.destinataires SET par_type = par_type - 'COMPLICATION'
        WHERE locataire_id = v_locataire AND par_type -> 'COMPLICATION' IS NOT NULL;
        DELETE FROM notification.notification WHERE locataire_id = v_locataire AND type = 'COMPLICATION';
    END LOOP;
    PERFORM set_config('app.locataire_id', '', true);
    PERFORM set_config('app.portee', '', true);
END;
$$;
--rollback SELECT 1;
