--liquibase formatted sql

--changeset vinafood:identite:demo-vm09-listes-de-travail context:demo
-- VM-09 : le rôle d'administration fictif gère les listes de travail et transfère le suivi des usagers.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('suivi.listes-travail.gerer'), ('suivi.suivis.transferer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('suivi.listes-travail.gerer', 'suivi.suivis.transferer') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:identite:volume-vm09-listes-de-travail context:volume
-- VM-09 : le rôle d'administration fictif des tenants de mesure consulte les listes de travail (tir JMeter vm09).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('suivi.listes-travail.gerer'), ('suivi.suivis.transferer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('suivi.listes-travail.gerer', 'suivi.suivis.transferer') AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
