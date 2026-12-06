--liquibase formatted sql

--changeset vinafood:prevision:demo-001-contingents-cedules context:demo
-- Démonstration VF-07a (données FICTIVES) : deux contingents cédulés sur le camp du tenant fictif (14-7 et 7-7). Les
-- permissions du module sont accordées dans identite/permissions-planification.sql.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO prevision.contingent (locataire_id, id, nom, effectif)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007a1', 'Équipe de construction A', 120),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007a2', 'Équipe d''entretien', 40);
INSERT INTO prevision.cedule (locataire_id, id, contingent_id, site_id, jours_presents, jours_absents, premiere_arrivee)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007b1', '6b2e0d7c-0000-4000-8000-0000000007a1',
        '6b2e0d7c-0000-4000-8000-0000000000b1', 14, 7, '2026-11-02'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000007b2', '6b2e0d7c-0000-4000-8000-0000000007a2',
        '6b2e0d7c-0000-4000-8000-0000000000b1', 7, 7, '2026-11-09');
--rollback DELETE FROM prevision.cedule WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM prevision.contingent WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:prevision:demo-002-quantites-recommandees context:demo
-- Démonstration VF-18 (données FICTIVES) : présences réelles des dîners et des soupers des 28 jours qui précèdent la migration au
-- camp fictif (environ 50 convives), en regard des portions servies de production demo-003 : la consommation observée (portions
-- servies par convive) corrige les quantités recommandées. Paramètres du tenant : consommation observée sur 56 jours, surplus
-- utilisables déduits.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO prevision.presence_reelle (locataire_id, id, site_id, jour, type_repas_id, nombre, saisie_par, saisie_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('demo-vf18-presence' || r.code || d)::uuid,
       '6b2e0d7c-0000-4000-8000-0000000000b1'::uuid, current_date - d,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas/' || r.code)::uuid, 48 + d % 5, 'demonstration',
       now() - make_interval(days => d)
FROM generate_series(1, 28) AS d
CROSS JOIN (VALUES ('DINER'), ('SOUPER')) AS r(code)
ON CONFLICT (locataire_id, site_id, jour, type_repas_id) DO NOTHING;
INSERT INTO prevision.parametres_quantites (locataire_id, strategie, fenetre_jours, minimum_observations, deduire_surplus, version,
                                            modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'consommation-observee', 56, 5, TRUE, 1, 'demonstration', now())
ON CONFLICT (locataire_id) DO NOTHING;
--rollback DELETE FROM prevision.parametres_quantites WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM prevision.presence_reelle WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND saisie_par = 'demonstration';
