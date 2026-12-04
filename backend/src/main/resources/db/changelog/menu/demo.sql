--liquibase formatted sql

--changeset vinafood:menu:demo-001-cycle-camp context:demo
-- Démonstration VF-07b (données FICTIVES) : le tenant fictif désigne son catalogue « Journées thématiques » (gabarit VF-00b)
-- pour le rôle menu.journees-thematiques ; le camp a un cycle de 14 jours calé sur la cédule 14-7, avec un bar à pâtes au
-- jour 5. Le rôle d'administration fictif des deux tenants de démonstration reçoit les permissions du module.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'menu.journees-thematiques',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'journee-thematique')::uuid);
INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007c1', '6b2e0d7c-0000-4000-8000-0000000000b1',
        'Cycle d''hiver du camp', 14, '2026-11-02', 'BROUILLON');
INSERT INTO menu.journee_exception (locataire_id, cycle_id, jour, journee_thematique_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007c1', 5,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'journee-thematique' || '/' || 'BAR_A_PATES')::uuid);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('menu.lire'), ('menu.ecrire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('menu.lire', 'menu.ecrire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));
--rollback DELETE FROM menu.journee_exception WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM menu.cycle_menus WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM referentiel.designation_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND role = 'menu.journees-thematiques';
