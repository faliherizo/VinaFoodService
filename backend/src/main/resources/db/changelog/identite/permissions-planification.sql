--liquibase formatted sql

--changeset vinafood:identite:demo-vf07-permissions-planification context:demo
-- Démonstration VF-07 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration reçoit les
-- permissions des modules prevision et menu.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('prevision.lire'), ('prevision.ecrire'), ('menu.lire'), ('menu.ecrire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('prevision.lire', 'prevision.ecrire', 'menu.lire', 'menu.ecrire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:identite:volume-vf07-permissions-planification context:volume
-- Jeu « volume » (VF-07) : le rôle d'administration fictif des trois tenants de mesure reçoit les permissions des modules
-- prevision et menu, pour le plan JMeter vf07.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('prevision.lire'), ('prevision.ecrire'), ('menu.lire'), ('menu.ecrire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('prevision.lire', 'prevision.ecrire', 'menu.lire', 'menu.ecrire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:demo-vf16-permissions-prevision context:demo
-- Démonstration VF-16 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration reçoit la saisie
-- des présences réelles et le paramétrage de la prévision.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('prevision.presences.saisir'), ('prevision.parametrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('prevision.presences.saisir', 'prevision.parametrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:identite:volume-vf16-permissions-prevision context:volume
-- Jeu « volume » (VF-16) : le rôle d'administration fictif des trois tenants de mesure reçoit la saisie des présences et le
-- paramétrage de la prévision.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('prevision.presences.saisir'), ('prevision.parametrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('prevision.presences.saisir', 'prevision.parametrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:demo-vf08-permissions-menu context:demo
-- Démonstration VF-08 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration reçoit la validation
-- des cycles et la configuration des règles de composition.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('menu.valider'), ('menu.configurer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('menu.valider', 'menu.configurer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));


--changeset vinafood:identite:volume-vf08-permissions-menu context:volume
-- Jeu « volume » (VF-08) : le rôle d'administration fictif des trois tenants de mesure configure les règles et soumet les cycles
-- (plan JMeter vf08) ; l'approbatrice fictive « perf-approbateur » (identite volume-031, jetonApprobateur) reçoit un rôle de
-- gestion de contrats qui lit les menus et décide de la validation : autre personne que la soumettrice (CA-12).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('menu.valider'), ('menu.configurer')) AS p(permission);
INSERT INTO identite.role (locataire_id, id, code, nom)
SELECT t.id::uuid, md5(t.id || 'role-validation-menus')::uuid, 'validation-menus', 'Validation des menus (fictif)'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-validation-menus')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('menu.lire'), ('menu.valider')) AS p(permission);
INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id)
SELECT t.id::uuid, md5(t.id || 'attribution-validation-menus')::uuid, md5(t.id || 'perf-approbateur')::uuid,
       md5(t.id || 'role-validation-menus')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.attribution WHERE id IN (SELECT md5(t.id || 'attribution-validation-menus')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
--rollback DELETE FROM identite.permission_role WHERE role_id IN (SELECT md5(t.id || 'role-validation-menus')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
--rollback DELETE FROM identite.role WHERE id IN (SELECT md5(t.id || 'role-validation-menus')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
--rollback DELETE FROM identite.permission_role WHERE permission IN ('menu.valider', 'menu.configurer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
