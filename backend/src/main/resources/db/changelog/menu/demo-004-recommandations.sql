--liquibase formatted sql

--changeset vinafood:menu:demo-004-decisions-recommandation context:demo
-- Démonstration VF-19 (données FICTIVES) : une décision déjà prise sur le cycle d'hiver du camp, pour que le tableau « Décisions
-- enregistrées » de l'écran des recommandations ait une ligne sans rien écrire : la proposition « mets appréciés » de servir le
-- sauté de protéines au lieu du poulet à la crème au souper du jour 2, refusée avec un motif par « cheffe-boreale » (utilisateur
-- fictif). La clé suit le format de Proposition.cle() ; la version du cycle est inchangée (un refus n'écrit pas le cycle).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO menu.decision_recommandation (locataire_id, id, cycle_id, cle, strategie, decision, jour, type_repas_id, date_service,
                                          remplace_id, remplace_nom, propose_id, propose_nom, surplus_id, gain, facteurs_codes,
                                          facteurs_valeurs, motif, version_cycle, decide_par, decide_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, '6b2e0d7c-0000-4000-8000-0000000019d1'::uuid,
       '6b2e0d7c-0000-4000-8000-0000000007c1'::uuid,
       'mets-apprecies|2|' || s.souper || '|7c3f1e2a-0000-4000-8000-0000000004a1|7c3f1e2a-0000-4000-8000-0000000004a4|-|-',
       'mets-apprecies', 'REFUSEE', 2, s.souper, DATE '2026-12-03', '7c3f1e2a-0000-4000-8000-0000000004a1', 'Poulet à la crème',
       '7c3f1e2a-0000-4000-8000-0000000004a4', 'Sauté de protéines', NULL, 0.2400,
       ARRAY['saisonJours', 'indiceRemplace', 'indicePropose', 'servicesRemplace', 'servicesPropose', 'reglesRespectees'],
       ARRAY['28', '0.98', '1.22', '4', '28', 'true'], 'Le sauté est déjà servi au dîner du jour 2.', 4, 'cheffe-boreale',
       TIMESTAMPTZ '2026-12-03 10:30:00-05'
FROM (SELECT md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas' || '/' || 'SOUPER')::uuid AS souper) AS s;
--rollback DELETE FROM menu.decision_recommandation WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
