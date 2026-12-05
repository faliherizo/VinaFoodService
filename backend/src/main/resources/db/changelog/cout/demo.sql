--liquibase formatted sql

--changeset vinafood:cout:demo-001-bornes-permissions context:demo
-- Démonstration VF-06 (données FICTIVES) : bornes du coût par portion du type de plat « Casserole » (0,70 $ et 1,20 $) et
-- permissions du module coût au rôle d'administration fictif des deux tenants de démonstration ; le rôle « chef de cuisine »
-- fictif lit les coûts de ses sites. Déclarées ici plutôt que dans le module identite pour ne pas toucher son journal.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO cout.bornes_intervalle (locataire_id, type_plat_id, borne_basse, borne_haute, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-plat' || '/' || 'CASSEROLE')::uuid, 0.70, 1.20, 1,
        'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05');
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('cout.lire'), ('cout.ecrire')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid, 'cout.lire');
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'cout.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM cout.bornes_intervalle WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
