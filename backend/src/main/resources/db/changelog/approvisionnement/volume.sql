--liquibase formatted sql

--changeset vinafood:approvisionnement:volume-001-permissions context:volume
-- Jeu « volume » (VF-09) : permissions du module approvisionnement au rôle d'administration fictif des trois tenants de mesure (plan
-- JMeter vf09-commandes : besoins et préparation au site de mesure) ; l'approbatrice fictive « perf-approbateur » (rôle
-- validation-menus, VF-08) valide les commandes soumises par une autre personne.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('approvisionnement.lire'), ('approvisionnement.ecrire'), ('approvisionnement.configurer')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-validation-menus')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('approvisionnement.lire'), ('approvisionnement.valider')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'approvisionnement.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');

--changeset vinafood:approvisionnement:volume-002-receptions context:volume
-- Jeu « volume » (VF-10) : permission approvisionnement.recevoir au rôle d'administration fictif des trois tenants de mesure (plan
-- JMeter vf10-receptions : liste et lecture des réceptions, commencement et constats sur une commande envoyée).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'approvisionnement.recevoir'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'approvisionnement.recevoir' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
