--liquibase formatted sql

--changeset vinafood:menu:demo-001-cycle-camp context:demo
-- Démonstration VF-07b (données FICTIVES) : le camp a un cycle de 14 jours calé sur la cédule 14-7, avec un bar à pâtes au
-- jour 5 (journée tirée du catalogue désigné dans referentiel/designation-planification.sql).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007c1', '6b2e0d7c-0000-4000-8000-0000000000b1',
        'Cycle d''hiver du camp', 14, '2026-11-02', 'BROUILLON');
INSERT INTO menu.journee_exception (locataire_id, cycle_id, jour, journee_thematique_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007c1', 5,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'journee-thematique' || '/' || 'BAR_A_PATES')::uuid);
--rollback DELETE FROM menu.journee_exception WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM menu.cycle_menus WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
