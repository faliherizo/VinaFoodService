--liquibase formatted sql

--changeset vinafood:identite:demo-vm01r-reprise context:demo
-- VM-01-R : le rôle d'administration fictif reprend le référentiel des antimicrobiens (annulation, correction motivées).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'pharmacie.reprendre'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'pharmacie.reprendre' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
