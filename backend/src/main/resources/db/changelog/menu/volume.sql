--liquibase formatted sql

--changeset vinafood:menu:volume-001-permissions context:volume
-- Jeu « volume » (VF-07b) : le rôle d'administration fictif des trois tenants de mesure reçoit les permissions du module, pour le
-- plan JMeter vf07 (ajout dans identite, contexte volume seulement : les changesets publiés d'identite ne sont jamais modifiés).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('menu.lire'), ('menu.ecrire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('menu.lire', 'menu.ecrire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:menu:volume-002-cycles-journees-exception context:volume
-- Jeu « volume » (VF-07b) : sur chacune des 22 installations des trois tenants de mesure, 4 cycles de 21 jours (88 par tenant,
-- calés sur les cédules 21-7 de prevision volume-002) débutant tous les 28 jours dès le 2026-11-02, chacun avec 2 journées
-- d'exception (jours 5 et 12 ; journée thématique fictive, sa validité n'étant contrôlée qu'à l'écriture par l'API).
INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat)
SELECT l.locataire::uuid, md5(l.locataire || 'VF07-Y' || i || '-' || c)::uuid, md5(l.locataire || 'I' || i)::uuid,
       'Cycle ' || lpad(i::text, 2, '0') || '-' || c, 21, DATE '2026-11-02' + 28 * (c - 1), 'BROUILLON'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 4) AS c;
INSERT INTO menu.journee_exception (locataire_id, cycle_id, jour, journee_thematique_id)
SELECT l.locataire::uuid, md5(l.locataire || 'VF07-Y' || i || '-' || c)::uuid, e.jour, md5(l.locataire || 'VF07-J')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 4) AS c
CROSS JOIN (VALUES (5), (12)) AS e(jour);
--rollback DELETE FROM menu.journee_exception WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM menu.cycle_menus WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
