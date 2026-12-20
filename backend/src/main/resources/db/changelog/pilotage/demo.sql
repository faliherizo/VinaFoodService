--liquibase formatted sql

--changeset vinafood:pilotage:demo-001-permissions context:demo
-- Démonstration VF-24 (données FICTIVES) : le module pilotage n'a aucune table (rapports calculés à la lecture, ADR 0128). Le rôle
-- d'administration fictif des deux tenants de démonstration et le rôle « chef de cuisine » fictif reçoivent la lecture des
-- rapports ; un site n'entre dans un rapport que si la lecture des coûts y est aussi accordée (cout.lire, déjà accordée par VF-08).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'pilotage.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid, 'pilotage.lire');
--rollback DELETE FROM identite.permission_role WHERE permission = 'pilotage.lire' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:pilotage:demo-002-historique-production context:demo
--validCheckSum: ANY
-- Les jours déjà servis par la démonstration VF-17 (production/demo.sql, même site, même dîner, même mets) sont gardés tels
-- quels : la contrainte production_mets_uk interdit un second relevé, et ce changeset échouait sur une base vierge.
-- Démonstration VF-24 (données FICTIVES) : quatre mois de dîners servis avant le jour de la migration sur le camp et la
-- cafétéria fictifs (deux mets, portions variant d'un jour à l'autre), pour que les rapports comparent des sites et des périodes
-- et que l'évolution ait des points. Le jour de la migration reste celui du jeu VF-13.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee, produite, servie,
                                   motif_ecart, saisie_par, saisie_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('VF24-P' || s.site || p.recette || d)::uuid, s.site::uuid, current_date - d,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas/DINER')::uuid, p.recette::uuid, p.nom,
       s.base + p.ecart, s.base + p.ecart, s.base + p.ecart - (d % 7), NULL, 'demonstration', now()
FROM generate_series(1, 120) AS d
CROSS JOIN (VALUES ('6b2e0d7c-0000-4000-8000-0000000000b1', 50), ('6b2e0d7c-0000-4000-8000-0000000000b2', 30)) AS s(site, base)
CROSS JOIN (VALUES ('7c3f1e2a-0000-4000-8000-0000000004a1', 'Poulet à la crème', 10),
                   ('7c3f1e2a-0000-4000-8000-0000000004a2', 'Pouding aux biscuits', 0)) AS p(recette, nom, ecart)
ON CONFLICT ON CONSTRAINT production_mets_uk DO NOTHING;
--rollback DELETE FROM production.production WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND saisie_par = 'demonstration' AND jour < current_date;

--changeset vinafood:pilotage:demo-003-composition-tableau-de-bord context:demo
-- Démonstration VF-25 (données FICTIVES) : composition du tableau de bord du tenant de démonstration (ADR 0141) — le terrain
-- d'abord (présences, commandes, denrées), puis les coûts et l'inventaire. L'organisation la réordonne à l'écran
-- « Tableau de bord de l'organisation » ; sans composition enregistrée, les huit indicateurs s'affichent dans l'ordre du code.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO configuration.tableau_de_bord (locataire_id, indicateurs)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '["PRESENCES_PREVUES", "COMMANDES_A_VALIDER", "DENREES_A_SURVEILLER", "COUTS_SERVIS",
  "PERTES", "VALEUR_INVENTAIRE", "COMMANDES_ENVOYEES", "CYCLES_EN_VALIDATION"]'::jsonb)
ON CONFLICT (locataire_id) DO NOTHING;
--rollback DELETE FROM configuration.tableau_de_bord WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:pilotage:demo-004-alertes context:demo
-- Démonstration VF-14 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration configure les
-- alertes ; le tenant de démonstration règle ses alertes (date limite à 2 jours, écart à 5 %, les autres par défaut) et fixe un
-- niveau critique de 20 kg de farine pour tous ses sites. Les lots, le registre de congélation, les surplus et le compte de la
-- dernière prise viennent des jeux VF-11, VF-12 et VF-13 : les alertes se calculent à la lecture.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'pilotage.alertes.configurer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO pilotage.parametres_alertes (locataire_id, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 1, 'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05');
INSERT INTO pilotage.reglage_alerte (locataire_id, type, actif, seuil)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'UTILISER_EN_PRIORITE', true, 3),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'DATE_LIMITE', true, 2),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'SURPLUS', true, 1),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'INVENTAIRE_CRITIQUE', true, 20),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'ECART', true, 5);
INSERT INTO pilotage.niveau_critique (locataire_id, id, denree_id, site_id, quantite)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF14-NIVEAU-FARINE')::uuid, '6b2e0d7c-0000-4000-8000-0000000002a3', NULL, 20);
--rollback DELETE FROM pilotage.niveau_critique WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM pilotage.reglage_alerte WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM pilotage.parametres_alertes WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM identite.permission_role WHERE permission = 'pilotage.alertes.configurer' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:pilotage:demo-005-profils-tableau-de-bord context:demo
-- Démonstration VF-52 (données FICTIVES, ADR 0180) : quatre profils de composition du tenant de démonstration, à rattacher à ses
-- rôles fictifs. Ils ne sont que des données : le tenant les renomme, les retire ou en crée d'autres à l'écran « Tableau de bord de
-- l'organisation ». Seul « Terrain » est rattaché, au rôle de la cheffe fictive : l'administratrice de démonstration (et les
-- parcours e2e qui l'emploient) garde la composition du tenant ; les autres profils servent de modèles à rattacher.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO configuration.profil_tableau (locataire_id, id, nom, priorite, indicateurs, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF52-PROFIL-TERRAIN')::uuid, 'Terrain', 30,
        '["PRESENCES_PREVUES", "COMMANDES_A_VALIDER", "DENREES_A_SURVEILLER", "ALERTES", "BUDGET"]'::jsonb, 0, 'demonstration', now()),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF52-PROFIL-GESTIONNAIRES')::uuid, 'Gestionnaires', 20,
        '["CYCLES_EN_VALIDATION", "COMMANDES_A_VALIDER", "COUTS_SERVIS", "PERTES", "ALERTES"]'::jsonb, 0, 'demonstration', now()),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF52-PROFIL-DIRECTION')::uuid, 'Direction', 10,
        '["BUDGET", "COUTS_SERVIS", "PERTES", "VALEUR_INVENTAIRE", "COMMANDES_ENVOYEES"]'::jsonb, 0, 'demonstration', now()),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF52-PROFIL-ORGANISATION')::uuid, 'Organisation', 40,
        '["BUDGET", "COUTS_SERVIS", "PERTES", "VALEUR_INVENTAIRE"]'::jsonb, 0, 'demonstration', now())
ON CONFLICT DO NOTHING;
INSERT INTO configuration.profil_tableau_role (locataire_id, role_id, profil_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid,
        md5('VF52-PROFIL-TERRAIN')::uuid)
ON CONFLICT DO NOTHING;
--rollback DELETE FROM configuration.profil_tableau WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND modifie_par = 'demonstration';
