--liquibase formatted sql

--changeset vinafood:prevision:volume-001-permissions context:volume
-- Jeu « volume » (VF-07a) : le rôle d'administration fictif des trois tenants de mesure reçoit les permissions du module, pour le
-- plan JMeter vf07 (ajout dans identite, contexte volume seulement : les changesets publiés d'identite ne sont jamais modifiés).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('prevision.lire'), ('prevision.ecrire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('prevision.lire', 'prevision.ecrire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:prevision:volume-002-contingents-cedules context:volume
-- Jeu « volume » (VF-07a) : sur chacune des 22 installations des trois tenants de mesure, 4 contingents (88 par tenant, plafond
-- 200) et 2 cédules chacun (176 par tenant, plafond 1 000) : 14-7 dès le 2026-11-02, puis 21-7 dès le 2027-01-04.
INSERT INTO prevision.contingent (locataire_id, id, nom, effectif)
SELECT l.locataire::uuid, md5(l.locataire || 'VF07-K' || i || '-' || k)::uuid, 'Contingent ' || lpad(i::text, 2, '0') || '-' || k,
       20 + 10 * k
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 4) AS k;
INSERT INTO prevision.cedule (locataire_id, id, contingent_id, site_id, jours_presents, jours_absents, premiere_arrivee)
SELECT l.locataire::uuid, md5(l.locataire || 'VF07-C' || i || '-' || k || '-' || r)::uuid,
       md5(l.locataire || 'VF07-K' || i || '-' || k)::uuid, md5(l.locataire || 'I' || i)::uuid,
       CASE r WHEN 1 THEN 14 ELSE 21 END, 7, CASE r WHEN 1 THEN DATE '2026-11-02' ELSE DATE '2027-01-04' END
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 4) AS k
CROSS JOIN generate_series(1, 2) AS r;
--rollback DELETE FROM prevision.cedule WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM prevision.contingent WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
