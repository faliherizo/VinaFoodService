--liquibase formatted sql

--changeset vinafood:finance:volume-001-permissions-designation context:volume
-- Jeu « volume » (VF-23, données FICTIVES) : le rôle d'administration fictif des trois tenants de mesure reçoit les quatre
-- permissions du module finance ; chaque tenant désigne son catalogue « Types de charges internes » (gabarit VF-00b). Les
-- transferts du tir JMeter vf23 sont créés par le tir lui-même, sur le stock du jeu VF-11.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('finance.lire'), ('finance.transferer'), ('finance.approuver'), ('finance.parametrer')) AS p(permission);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, 'finance.types-charge-interne', md5(t.id || 'gabarit' || 'type-charge-interne')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
WHERE EXISTS (SELECT 1 FROM referentiel.catalogue c WHERE c.locataire_id = t.id::uuid AND c.id = md5(t.id || 'gabarit' || 'type-charge-interne')::uuid);
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'finance.types-charge-interne' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'finance.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');

--changeset vinafood:finance:volume-002-permissions-controle-prix context:volume
-- Jeu « volume » (VF-21, données FICTIVES) : le rôle d'administration fictif des trois tenants de mesure reçoit les trois permissions
-- du contrôle des prix facturés. Le tir JMeter vf21 lit le contrôle d'une semaine, les demandes et les paramètres.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('finance.controle.lire'), ('finance.controle.saisir'), ('finance.controle.emettre')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'finance.controle.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
