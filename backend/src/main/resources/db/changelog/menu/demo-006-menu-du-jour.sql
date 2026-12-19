--liquibase formatted sql

--changeset vinafood:menu:demo-006-menu-du-jour context:demo
-- Démonstration VF-42 (données FICTIVES, ADR 0170) : un cycle APPROUVÉ de 7 jours à la cafétéria fictive, commencé 3 jours avant la
-- migration (un cycle recommence après son dernier jour : il sert donc chaque jour suivant), pour que le menu du jour du résident
-- soit publié aujourd'hui. Déjeuner : crêpes ; dîner : poulet à la crème et pouding aux biscuits ; souper : poulet à la crème.
-- Placé à la cafétéria pour ne rien changer aux menus du camp, sur lesquels reposent les autres démonstrations.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat, version, modifie_par, modifie_le, soumis_par,
                              soumis_le, decide_par, decide_le, commentaire_retour)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007c6', '6b2e0d7c-0000-4000-8000-0000000000b2',
        'Cycle de la cafétéria', 7, current_date - 3, 'APPROUVE', 2, 'cheffe-boreale', now(), 'cheffe-boreale', now(),
        'developpeur-local', now(), NULL)
ON CONFLICT DO NOTHING;
INSERT INTO menu.repas_cycle (locataire_id, cycle_id, jour, type_repas_id, choix)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, '6b2e0d7c-0000-4000-8000-0000000007c6'::uuid, j.jour,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas' || '/' || r.type_repas)::uuid, r.choix::uuid[]
FROM generate_series(1, 7) AS j(jour)
CROSS JOIN (VALUES ('DEJEUNER', '{7c3f1e2a-0000-4000-8000-0000000004a3}'),
                   ('DINER', '{7c3f1e2a-0000-4000-8000-0000000004a1,7c3f1e2a-0000-4000-8000-0000000004a2}'),
                   ('SOUPER', '{7c3f1e2a-0000-4000-8000-0000000004a1}')) AS r(type_repas, choix)
ON CONFLICT DO NOTHING;
--rollback DELETE FROM menu.repas_cycle WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND cycle_id = '6b2e0d7c-0000-4000-8000-0000000007c6';
--rollback DELETE FROM menu.cycle_menus WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-0000000007c6';
