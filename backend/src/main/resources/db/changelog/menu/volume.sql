--liquibase formatted sql

--changeset vinafood:menu:volume-002-cycles-journees-exception context:volume
-- Jeu « volume » (VF-07b) : sur chacune des 22 installations des trois tenants de mesure, 4 cycles de 21 jours (88 par tenant,
-- calés sur les cédules 21-7 de prevision volume-002) débutant tous les 28 jours dès le 2026-11-02, chacun avec 2 journées
-- d'exception (jours 5 et 12 ; journée thématique fictive, sa validité n'étant contrôlée qu'à l'écriture par l'API).
INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat)
SELECT l.locataire::uuid, md5(l.locataire || 'VF07-Y' || i || '-' || c)::uuid, md5(l.locataire || 'I' || i)::uuid,
       'Cycle ' || lpad(i::text, 2, '0') || '-' || c, 21, DATE '2026-11-02' + 28 * (c - 1), 'BROUILLON'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 4) AS c;
INSERT INTO menu.journee_exception (locataire_id, cycle_id, jour, journee_thematique_id)
SELECT l.locataire::uuid, md5(l.locataire || 'VF07-Y' || i || '-' || c)::uuid, e.jour, md5(l.locataire || 'VF07-J')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 4) AS c
CROSS JOIN (VALUES (5), (12)) AS e(jour);
--rollback DELETE FROM menu.journee_exception WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM menu.cycle_menus WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');


--changeset vinafood:menu:volume-003-menus-regles-classements context:volume
-- Jeu « volume » (VF-08) : chaque cycle du volume-002 (88 par tenant de mesure) reçoit ses menus — 21 jours × 3 types de repas
-- fictifs (md5(tenant || 'VF08-repas' || t), non désignés : seule l'écriture les contrôle), 2 mets chacun tirés des 1 500
-- recettes actives de recette volume-001 —, soit 5 544 repas et ≈ 126 mets distincts lus par contrôle. Chaque recette est
-- classée dans une ou deux des 12 familles fictives (md5(tenant || 'VF08-famille' || f)) ; 5 règles actives en avertissement,
-- une par stratégie, pour que /controles et /cout-previsionnel évaluent toutes les stratégies sans bloquer la soumission
-- mesurée. Le plafond de 30 règles laisse 25 tirs du plan vf08 (une règle créée par tir) sur un même jeu.
INSERT INTO menu.repas_cycle (locataire_id, cycle_id, jour, type_repas_id, choix)
SELECT l.locataire::uuid, md5(l.locataire || 'VF07-Y' || i || '-' || c)::uuid, d, md5(l.locataire || 'VF08-repas' || t)::uuid,
       ARRAY[md5(l.locataire || 'recette' || (1 + (i * 97 + c * 31 + d * 7 + t * 3) % 1500))::uuid,
             md5(l.locataire || 'recette' || (1 + (i * 53 + c * 17 + d * 11 + t * 5 + 750) % 1500))::uuid]
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 4) AS c
CROSS JOIN generate_series(1, 21) AS d
CROSS JOIN generate_series(1, 3) AS t;
INSERT INTO menu.classement_mets (locataire_id, recette_id, familles, version, modifie_par, modifie_le)
SELECT l.locataire::uuid, md5(l.locataire || 'recette' || n)::uuid,
       CASE WHEN n % 3 = 0
            THEN ARRAY[md5(l.locataire || 'VF08-famille' || (n % 12))::uuid, md5(l.locataire || 'VF08-famille' || ((n + 5) % 12))::uuid]
            ELSE ARRAY[md5(l.locataire || 'VF08-famille' || (n % 12))::uuid] END,
       1, 'volume', TIMESTAMPTZ '2026-12-01 09:00:00-05'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 1500) AS n;
INSERT INTO menu.regle_composition (locataire_id, id, strategie, familles, accords_premiere, accords_seconde, seuil, types_repas,
                                    types_plat, severite, est_active, version, modifie_par, modifie_le)
SELECT l.locataire::uuid, md5(l.locataire || 'VF08-regle' || r.strategie)::uuid, r.strategie,
       CASE WHEN r.strategie = 'non-redondance'
            THEN ARRAY[md5(l.locataire || 'VF08-famille' || 0)::uuid, md5(l.locataire || 'VF08-famille' || 1)::uuid]
            ELSE '{}'::uuid[] END,
       CASE WHEN r.strategie = 'harmonie' THEN ARRAY[md5(l.locataire || 'VF08-famille' || 2)::uuid] ELSE '{}'::uuid[] END,
       CASE WHEN r.strategie = 'harmonie' THEN ARRAY[md5(l.locataire || 'VF08-famille' || 3)::uuid] ELSE '{}'::uuid[] END,
       r.seuil,
       CASE WHEN r.strategie = 'couverture-types' THEN ARRAY[md5(l.locataire || 'VF08-repas' || 1)::uuid] ELSE '{}'::uuid[] END,
       CASE WHEN r.strategie = 'couverture-types' THEN ARRAY[md5(l.locataire || 'type-plat' || 0)::uuid] ELSE '{}'::uuid[] END,
       'AVERTISSEMENT', TRUE, 0, 'volume', TIMESTAMPTZ '2026-12-01 09:00:00-05'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN (VALUES ('non-redondance', NULL::integer), ('harmonie', NULL), ('repetition', 7), ('equilibre-cout', 1),
                   ('couverture-types', NULL)) AS r(strategie, seuil);
--rollback DELETE FROM menu.regle_composition WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM menu.classement_mets WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM menu.repas_cycle WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');


--changeset vinafood:menu:volume-004-decisions-recommandation context:volume
-- Jeu « volume » (VF-19) : sur chaque cycle du volume-002 (88 par tenant de mesure), 5 décisions refusées de la stratégie
-- « ingrédients communs » (jours 1 à 5, premier type de repas fictif du volume-003), soit 1 320 décisions : la page des décisions
-- et les clés exclues des propositions se lisent sur un historique non vide. Mets fictifs (md5), motif fictif.
INSERT INTO menu.decision_recommandation (locataire_id, id, cycle_id, cle, strategie, decision, jour, type_repas_id, date_service,
                                          remplace_id, remplace_nom, propose_id, propose_nom, surplus_id, gain, facteurs_codes,
                                          facteurs_valeurs, motif, version_cycle, decide_par, decide_le)
SELECT l.locataire::uuid, md5(l.locataire || 'VF19-D' || i || '-' || c || '-' || d)::uuid, md5(l.locataire || 'VF07-Y' || i || '-' || c)::uuid,
       'ingredients-communs|' || d || '|' || md5(l.locataire || 'VF08-repas' || 1)::uuid || '|' || md5(l.locataire || 'VF19-R' || d)::uuid
           || '|' || md5(l.locataire || 'VF19-P' || d)::uuid || '|-|-',
       'ingredients-communs', 'REFUSEE', d, md5(l.locataire || 'VF08-repas' || 1)::uuid, DATE '2026-11-02' + 28 * (c - 1) + d - 1,
       md5(l.locataire || 'VF19-R' || d)::uuid, 'Mets remplacé ' || d, md5(l.locataire || 'VF19-P' || d)::uuid, 'Mets proposé ' || d,
       NULL, 1, ARRAY['denreesAvant', 'denreesApres', 'denreesPartagees', 'reglesRespectees'], ARRAY['120', '119', '6', 'true'],
       'Refus de mesure', 0, 'volume', TIMESTAMPTZ '2026-12-01 09:00:00-05' + make_interval(mins => d)
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 4) AS c
CROSS JOIN generate_series(1, 5) AS d;
--rollback DELETE FROM menu.decision_recommandation WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');


--changeset vinafood:menu:volume-005-scenarios-simulation context:volume
-- Jeu « volume » (VF-20) : sur chaque cycle du volume-002 (88 par tenant de mesure), 3 scénarios enregistrés sur les 14 premiers
-- jours (présences + 10 %, prix d'une denrée fictive + 5 %, remplacement d'un mets fictif), soit 792 scénarios : la liste paginée
-- et le recalcul d'un scénario se mesurent sur un historique non vide. Mets et denrées fictifs (md5).
INSERT INTO menu.scenario_simulation (locataire_id, id, cycle_id, nom, date_debut, jours, variations, cree_par, cree_le)
SELECT l.locataire::uuid, md5(l.locataire || 'VF20-S' || i || '-' || c || '-' || s)::uuid, md5(l.locataire || 'VF07-Y' || i || '-' || c)::uuid,
       'Scénario de mesure ' || s, DATE '2026-11-02' + 28 * (c - 1), 14,
       CASE s
           WHEN 1 THEN '[{"nature": "presences", "mode": "POURCENTAGE", "valeur": 10}]'::jsonb
           WHEN 2 THEN jsonb_build_array(jsonb_build_object('nature', 'prix', 'denreeId', md5(l.locataire || 'VF20-D')::uuid, 'valeur', 5))
           ELSE jsonb_build_array(jsonb_build_object('nature', 'remplacement', 'remplaceId', md5(l.locataire || 'VF19-R' || 1)::uuid,
                                                     'proposeId', md5(l.locataire || 'VF19-P' || 1)::uuid))
       END,
       'volume', TIMESTAMPTZ '2026-12-01 09:00:00-05' + make_interval(mins => s)
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 4) AS c
CROSS JOIN generate_series(1, 3) AS s;
--rollback DELETE FROM menu.scenario_simulation WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');


--changeset vinafood:menu:volume-006-commentaires-regles-figees context:volume
-- Jeu « volume » (VF-90) : sur chaque cycle du volume-002 (88 par tenant de mesure), 10 commentaires par cellule (jours 1 à 10,
-- premier type de repas fictif du volume-003) et un instantané des 5 règles du volume-003, soit 880 commentaires et 440 règles
-- figées par tenant : les lectures du cycle et de ses contrôles se mesurent sur des tables non vides. Les cycles restent en
-- brouillon (sans date de figement) : les routes mesurées par les plans vf07 et vf08 gardent leur comportement.
INSERT INTO menu.commentaire_cellule (locataire_id, id, cycle_id, jour, type_repas_id, commentaire)
SELECT l.locataire::uuid, md5(l.locataire || 'VF90-C' || i || '-' || c || '-' || d)::uuid, md5(l.locataire || 'VF07-Y' || i || '-' || c)::uuid,
       d, md5(l.locataire || 'VF08-repas' || 1)::uuid, 'Commentaire de mesure du jour ' || d
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 4) AS c
CROSS JOIN generate_series(1, 10) AS d;
INSERT INTO menu.regle_figee (locataire_id, id, cycle_id, regle_id, regle_version, strategie, familles, accords_premiere,
                              accords_seconde, seuil, types_repas, types_plat, severite, type_site_id)
SELECT r.locataire_id, md5(r.locataire_id::text || 'VF90-F' || i || '-' || c || '-' || r.strategie)::uuid,
       md5(r.locataire_id::text || 'VF07-Y' || i || '-' || c)::uuid, r.id, r.version, r.strategie, r.familles, r.accords_premiere,
       r.accords_seconde, r.seuil, r.types_repas, r.types_plat, r.severite, NULL
FROM menu.regle_composition r
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 4) AS c
WHERE r.locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1',
                         '0f3c2b1a-0000-4000-8000-0000000001f2')
  AND r.id = md5(r.locataire_id::text || 'VF08-regle' || r.strategie)::uuid;
--rollback DELETE FROM menu.regle_figee WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM menu.commentaire_cellule WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
