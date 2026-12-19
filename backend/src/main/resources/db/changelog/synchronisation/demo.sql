--liquibase formatted sql

--changeset vinafood:synchronisation:demo-001-permissions-parametres context:demo
-- Démonstration VF-15 (données FICTIVES) : la synchronisation de la tablette au rôle d'administration fictif des deux tenants de
-- démonstration et au rôle « chef de cuisine » fictif (qui reçoit et compte déjà à ses sites) ; durée de vie hors ligne de
-- 48 heures au premier tenant (le second garde la valeur par défaut de 72 heures).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'synchronisation.synchroniser'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid,
        'synchronisation.synchroniser');
INSERT INTO synchronisation.parametres (locataire_id, duree_hors_ligne_heures)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 48);
--rollback DELETE FROM synchronisation.parametres WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM identite.permission_role WHERE permission = 'synchronisation.synchroniser' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:synchronisation:demo-002-parametrer context:demo
-- Démonstration VF-40 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration règle la durée de vie
-- hors ligne (écran d'administration).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'synchronisation.parametrer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'synchronisation.parametrer' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
