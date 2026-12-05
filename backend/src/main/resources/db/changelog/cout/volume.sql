--liquibase formatted sql

--changeset vinafood:cout:volume-001-bornes-permissions context:volume
-- Jeu « volume » (VF-06) : permissions du module coût au rôle d'administration fictif des trois tenants de mesure, pour le plan
-- JMeter vf06 (coûts des recettes et des gabarits de volume au site de mesure).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('cout.lire'), ('cout.ecrire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'cout.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
