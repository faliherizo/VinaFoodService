--liquibase formatted sql

--changeset vinafood:menu:demo-005-scenarios-simulation context:demo
-- Démonstration VF-20 (données FICTIVES) : deux scénarios enregistrés sur la semaine du 14 décembre 2026 du cycle d'hiver du camp
-- (jours 1 à 7), pour que la liste et la comparaison de l'écran « Recommandations » aient des lignes sans rien écrire : l'arrivée
-- de 40 travailleurs (présences + 40 par repas) et le sauté de protéines au lieu du poulet à la crème, enregistrés par
-- « conseillere-demo » (utilisateur fictif). Les variations suivent la forme lue par SimulationPersistanceMappeur.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO menu.scenario_simulation (locataire_id, id, cycle_id, nom, date_debut, jours, variations, cree_par, cree_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000020a1', '6b2e0d7c-0000-4000-8000-0000000007c1',
        'Arrivée de 40 travailleurs', DATE '2026-12-14', 7,
        '[{"nature": "presences", "mode": "ABSOLU", "valeur": 40}]'::jsonb, 'conseillere-demo',
        TIMESTAMPTZ '2026-12-04 14:00:00-05'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000020a2', '6b2e0d7c-0000-4000-8000-0000000007c1',
        'Sauté au lieu du poulet à la crème', DATE '2026-12-14', 7,
        '[{"nature": "remplacement", "remplaceId": "7c3f1e2a-0000-4000-8000-0000000004a1", "proposeId": "7c3f1e2a-0000-4000-8000-0000000004a4"}]'::jsonb,
        'conseillere-demo', TIMESTAMPTZ '2026-12-04 14:30:00-05');
--rollback DELETE FROM menu.scenario_simulation WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
