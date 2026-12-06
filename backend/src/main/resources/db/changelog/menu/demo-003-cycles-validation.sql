--liquibase formatted sql

--changeset vinafood:menu:demo-003-cycles-validation context:demo
-- Démonstration VF-08, revue d'architecture B2 (données FICTIVES) : trois cycles du camp, chacun dans un état de la validation par
-- la gestion de contrats (ADR 0120), pour que l'écran et les essais de bout en bout les contrôlent sans rien écrire. Tous sont soumis
-- par « cheffe-boreale » (utilisateur fictif de identite/appartenance-organisation.sql), jamais par « developpeur-local », sujet des
-- jetons de démonstration et des e2e : l'approbation et le retour du cycle en validation sont donc offerts à ce dernier.
--   ...07c2 « Cycle de printemps du camp » : EN_VALIDATION (soumis le 2026-12-02), version 3 ;
--   ...07c3 « Cycle d'été du camp »       : APPROUVE (soumis le 2026-11-20, approuvé par developpeur-local le 2026-11-21), version 4 ;
--   ...07c4 « Cycle d'automne du camp »   : RETOURNE (soumis le 2026-11-25, retourné par developpeur-local le 2026-11-26 avec un
--                                           commentaire), version 4.
-- Chacun a le dîner et le souper du jour 1 composés de mets actifs du bottin de démonstration.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat, version, modifie_par, modifie_le, soumis_par,
                              soumis_le, decide_par, decide_le, commentaire_retour)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007c2', '6b2e0d7c-0000-4000-8000-0000000000b1',
        'Cycle de printemps du camp', 14, '2027-03-01', 'EN_VALIDATION', 3, 'cheffe-boreale', TIMESTAMPTZ '2026-12-02 10:00:00-05',
        'cheffe-boreale', TIMESTAMPTZ '2026-12-02 10:00:00-05', NULL, NULL, NULL),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007c3', '6b2e0d7c-0000-4000-8000-0000000000b1',
        'Cycle d''été du camp', 14, '2027-06-07', 'APPROUVE', 4, 'developpeur-local', TIMESTAMPTZ '2026-11-21 14:30:00-05',
        'cheffe-boreale', TIMESTAMPTZ '2026-11-20 16:00:00-05', 'developpeur-local', TIMESTAMPTZ '2026-11-21 14:30:00-05', NULL),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007c4', '6b2e0d7c-0000-4000-8000-0000000000b1',
        'Cycle d''automne du camp', 14, '2027-09-06', 'RETOURNE', 4, 'developpeur-local', TIMESTAMPTZ '2026-11-26 11:15:00-05',
        'cheffe-boreale', TIMESTAMPTZ '2026-11-25 15:45:00-05', 'developpeur-local', TIMESTAMPTZ '2026-11-26 11:15:00-05',
        'Le dîner du jour 1 sert deux mets de la famille Poulet : remplacez le pâté au poulet par un plat végétarien.');
INSERT INTO menu.repas_cycle (locataire_id, cycle_id, jour, type_repas_id, choix)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, c.cycle::uuid, 1,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas' || '/' || r.type_repas)::uuid, r.choix::uuid[]
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000007c2'), ('6b2e0d7c-0000-4000-8000-0000000007c3'),
             ('6b2e0d7c-0000-4000-8000-0000000007c4')) AS c(cycle)
CROSS JOIN (VALUES ('DINER', '{7c3f1e2a-0000-4000-8000-0000000004a1,7c3f1e2a-0000-4000-8000-0000000004a2}'),
                   ('SOUPER', '{7c3f1e2a-0000-4000-8000-0000000004a4,7c3f1e2a-0000-4000-8000-0000000004a2}')) AS r(type_repas, choix);
--rollback DELETE FROM menu.repas_cycle WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND cycle_id IN ('6b2e0d7c-0000-4000-8000-0000000007c2', '6b2e0d7c-0000-4000-8000-0000000007c3', '6b2e0d7c-0000-4000-8000-0000000007c4');
--rollback DELETE FROM menu.cycle_menus WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id IN ('6b2e0d7c-0000-4000-8000-0000000007c2', '6b2e0d7c-0000-4000-8000-0000000007c3', '6b2e0d7c-0000-4000-8000-0000000007c4');
