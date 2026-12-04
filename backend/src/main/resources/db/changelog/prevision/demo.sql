--liquibase formatted sql

--changeset vinafood:prevision:demo-001-contingents-cedules context:demo
-- Démonstration VF-07a (données FICTIVES) : deux contingents cédulés sur le camp du tenant fictif (14-7 et 7-7). Le rôle
-- d'administration fictif des deux tenants de démonstration reçoit aussi les permissions du module (ajout dans identite, contexte
-- demo seulement : les changesets publiés d'identite ne sont jamais modifiés).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO prevision.contingent (locataire_id, id, nom, effectif)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007a1', 'Équipe de construction A', 120),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007a2', 'Équipe d''entretien', 40);
INSERT INTO prevision.cedule (locataire_id, id, contingent_id, site_id, jours_presents, jours_absents, premiere_arrivee)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007b1', '6b2e0d7c-0000-4000-8000-0000000007a1',
        '6b2e0d7c-0000-4000-8000-0000000000b1', 14, 7, '2026-11-02'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007b2', '6b2e0d7c-0000-4000-8000-0000000007a2',
        '6b2e0d7c-0000-4000-8000-0000000000b1', 7, 7, '2026-11-09');
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('prevision.lire'), ('prevision.ecrire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('prevision.lire', 'prevision.ecrire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));
--rollback DELETE FROM prevision.cedule WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM prevision.contingent WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
