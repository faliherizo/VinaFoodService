--liquibase formatted sql

--changeset vinafood:pilotage:volume-001-permissions context:volume
-- Jeu « volume » (VF-24, données FICTIVES) : le rôle d'administration fictif des trois tenants de mesure lit les rapports de
-- coûts ; les faits sont ceux du jeu VF-13 (90 jours de production sur 22 sites).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'pilotage.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'pilotage.lire' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
