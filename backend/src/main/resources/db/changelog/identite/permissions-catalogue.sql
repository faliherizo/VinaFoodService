--liquibase formatted sql

--changeset vinafood:identite:demo-vf02-permissions-catalogue context:demo
-- Démonstration VF-02 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration reçoit les
-- permissions du module catalogue.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('catalogue.lire'), ('catalogue.ecrire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('catalogue.lire', 'catalogue.ecrire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:identite:volume-vf02-permissions-catalogue context:volume
-- Jeu « volume » (VF-02) : le rôle d'administration fictif des trois tenants de mesure reçoit les permissions du module
-- catalogue, pour le plan JMeter vf02.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('catalogue.lire'), ('catalogue.ecrire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('catalogue.lire', 'catalogue.ecrire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
