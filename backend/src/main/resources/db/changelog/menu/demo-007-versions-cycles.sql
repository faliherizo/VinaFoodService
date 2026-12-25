--liquibase formatted sql

--changeset vinafood:menu:demo-007-versions-cycles context:demo
-- Démonstration VF-90 (données FICTIVES) : la lignée d'un cycle du camp, pour que l'écran et les essais de bout en bout contrôlent
-- le bandeau des versions et l'état « Remplacé » sans rien écrire (ADR 0205).
--   ...07c5 « Cycle d'hiver 2028 du camp », version 1 : REMPLACE (approuvé le 2026-12-10, remplacé le 2026-12-16), version 5 ;
--   ...07c6 « Cycle d'hiver 2028 du camp », version 2 : BROUILLON créé par « cheffe-boreale » le 2026-12-15 à partir de la version 1.
-- Les deux ont le dîner du jour 1 composé de mets actifs du bottin de démonstration. La version 1, approuvée comme avant VF-90,
-- n'a pas d'instantané de règles : ses contrôles lisent les règles actives (hypothèse de VF-90).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat, version, modifie_par, modifie_le, soumis_par,
                              soumis_le, decide_par, decide_le, commentaire_retour, numero_version, precedente_id,
                              version_creee_par, version_creee_le, regles_figees_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007c5', '6b2e0d7c-0000-4000-8000-0000000000b1',
        'Cycle d''hiver 2028 du camp', 14, '2028-01-03', 'REMPLACE', 5, 'developpeur-local', TIMESTAMPTZ '2026-12-16 09:00:00-05',
        'cheffe-boreale', TIMESTAMPTZ '2026-12-09 16:00:00-05', 'developpeur-local', TIMESTAMPTZ '2026-12-10 10:00:00-05', NULL,
        1, NULL, NULL, NULL, NULL);
INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat, version, modifie_par, modifie_le,
                              numero_version, precedente_id, version_creee_par, version_creee_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007c6', '6b2e0d7c-0000-4000-8000-0000000000b1',
        'Cycle d''hiver 2028 du camp', 14, '2028-01-03', 'BROUILLON', 0, 'cheffe-boreale', TIMESTAMPTZ '2026-12-15 11:00:00-05',
        2, '6b2e0d7c-0000-4000-8000-0000000007c5', 'cheffe-boreale', TIMESTAMPTZ '2026-12-15 11:00:00-05');
INSERT INTO menu.repas_cycle (locataire_id, cycle_id, jour, type_repas_id, choix)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, c.cycle::uuid, 1,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas' || '/' || 'DINER')::uuid,
       '{7c3f1e2a-0000-4000-8000-0000000004a1,7c3f1e2a-0000-4000-8000-0000000004a2}'::uuid[]
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000007c5'), ('6b2e0d7c-0000-4000-8000-0000000007c6')) AS c(cycle);
--rollback DELETE FROM menu.repas_cycle WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND cycle_id IN ('6b2e0d7c-0000-4000-8000-0000000007c5', '6b2e0d7c-0000-4000-8000-0000000007c6');
--rollback DELETE FROM menu.cycle_menus WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-0000000007c6';
--rollback DELETE FROM menu.cycle_menus WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-0000000007c5';
