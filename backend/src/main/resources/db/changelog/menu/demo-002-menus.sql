--liquibase formatted sql

--changeset vinafood:menu:demo-002-menus-regles context:demo
-- Démonstration VF-08 (données FICTIVES) : trois règles de composition (non-redondance « Poulet » en avertissement, équilibre de
-- coût bloquant, couverture du dîner par un plat végétarien en avertissement), les familles de deux mets du bottin et le dîner et
-- le souper des jours 1 et 2 du cycle d'hiver du camp. Le dîner du jour 1 offre deux mets de la famille « Poulet » : le contrôle
-- le signale sans bloquer la soumission.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO menu.regle_composition (locataire_id, id, strategie, familles, accords_premiere, accords_seconde, seuil, types_repas,
                                    types_plat, severite, est_active, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000008a1', 'non-redondance',
        ARRAY[md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'famille-aliment' || '/' || 'POULET')::uuid],
        '{}', '{}', NULL, '{}', '{}', 'AVERTISSEMENT', TRUE, 0, 'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000008a2', 'equilibre-cout', '{}', '{}', '{}', 1,
        '{}', '{}', 'BLOQUANTE', TRUE, 0, 'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000008a3', 'couverture-types', '{}', '{}', '{}', NULL,
        ARRAY[md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas' || '/' || 'DINER')::uuid],
        ARRAY[md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-plat' || '/' || 'VEGETARIEN')::uuid],
        'AVERTISSEMENT', TRUE, 0, 'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05');
INSERT INTO menu.classement_mets (locataire_id, recette_id, familles, version, modifie_par, modifie_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, m.recette::uuid,
       ARRAY[md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'famille-aliment' || '/' || 'POULET')::uuid], 1,
       'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05'
FROM (VALUES ('7c3f1e2a-0000-4000-8000-0000000004a1'), ('7c3f1e2a-0000-4000-8000-0000000004a4')) AS m(recette);
INSERT INTO menu.repas_cycle (locataire_id, cycle_id, jour, type_repas_id, choix)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, '6b2e0d7c-0000-4000-8000-0000000007c1'::uuid, r.jour,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas' || '/' || r.type_repas)::uuid, r.choix::uuid[]
FROM (VALUES (1, 'DINER', '{7c3f1e2a-0000-4000-8000-0000000004a1,7c3f1e2a-0000-4000-8000-0000000004a4,7c3f1e2a-0000-4000-8000-0000000004a2}'),
             (1, 'SOUPER', '{7c3f1e2a-0000-4000-8000-0000000004a4,7c3f1e2a-0000-4000-8000-0000000004a2}'),
             (2, 'DINER', '{7c3f1e2a-0000-4000-8000-0000000004a4,7c3f1e2a-0000-4000-8000-0000000004a2}'),
             (2, 'SOUPER', '{7c3f1e2a-0000-4000-8000-0000000004a1,7c3f1e2a-0000-4000-8000-0000000004a2}')) AS r(jour, type_repas, choix);
UPDATE menu.cycle_menus SET version = 4, modifie_par = 'demonstration', modifie_le = TIMESTAMPTZ '2026-12-01 09:00:00-05'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-0000000007c1';
--rollback DELETE FROM menu.repas_cycle WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM menu.classement_mets WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM menu.regle_composition WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
