--liquibase formatted sql

--changeset vinafood:traiteur:demo-001-designation-permissions context:demo
-- Démonstration VF-30 (données FICTIVES) : le tenant fictif désigne son catalogue « Types de demandes de traiteur » (gabarit VF-00b)
-- pour traiteur.types ; le rôle d'administration fictif des deux tenants de démonstration reçoit les quatre permissions du module,
-- le rôle « chef de cuisine » fictif la lecture et l'examen ; un rôle « résident » fictif (demander) est attribué à un résident
-- fictif (sujet « resident-demo », outils/jeton-dev.sh). Déclarés ici pour ne pas toucher le journal des modules referentiel et
-- identite.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'traiteur.types',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-demande-traiteur')::uuid);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('traiteur.demander'), ('traiteur.lire'), ('traiteur.examiner'), ('traiteur.parametrer')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid, p.permission
FROM (VALUES ('traiteur.lire'), ('traiteur.examiner')) AS p(permission);
INSERT INTO identite.role (locataire_id, id, code, nom)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-resident')::uuid, 'resident',
        'Résident (fictif)');
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-resident')::uuid,
        'traiteur.demander');
INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'resident-demo')::uuid,
        'resident-demo', 'Résidente fictive', true);
INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'attribution-resident')::uuid,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'resident-demo')::uuid,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-resident')::uuid);
--rollback DELETE FROM identite.attribution WHERE id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'attribution-resident')::uuid;
--rollback DELETE FROM identite.utilisateur WHERE id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'resident-demo')::uuid;
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'traiteur.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM identite.role WHERE id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-resident')::uuid;
--rollback DELETE FROM referentiel.designation_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND role = 'traiteur.types';

--changeset vinafood:traiteur:demo-002-demandes context:demo
-- Démonstration VF-30 (données FICTIVES) : sur le camp fictif, trois demandes de la résidente fictive — une pause-café en examen
-- dans 10 jours, un gâteau accepté dans 5 jours (18 portions de pouding aux biscuits, coût estimé figé) et un BBQ refusé faute de
-- délai. Le chef fictif est « cheffe-boreale ».
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO traiteur.demande (locataire_id, id, site_id, demandeur, type_traiteur_id, jour, heure, personnes, lieu, restrictions, remarques,
                              etat, message, cout_estime, cout_partiel, version, demandee_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, d.id::uuid, '6b2e0d7c-0000-4000-8000-0000000000b1'::uuid, 'resident-demo',
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-demande-traiteur/' || d.type)::uuid, current_date + d.dans,
       d.heure::time, d.personnes, d.lieu, d.restrictions, NULL, d.etat, d.message, d.cout, d.partiel, d.version,
       now() - interval '2 days'
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000030a1', 'PAUSE_CAFE', 10, '10:00', 18, 'Salle de réunion B', '2 sans gluten', 'SOUMISE',
              NULL, NULL::numeric, NULL::boolean, 0),
             ('6b2e0d7c-0000-4000-8000-0000000030a2', 'GATEAU', 5, '19:00', 30, 'Cafétéria', NULL, 'ACCEPTEE',
              'Confirmé ; livraison à 18 h 45.', 21.60, true, 1),
             ('6b2e0d7c-0000-4000-8000-0000000030a3', 'BBQ', 1, '17:00', 60, 'Terrain du camp', NULL, 'REFUSEE',
              'Délai trop court (72 h).', NULL, NULL, 1))
         AS d(id, type, dans, heure, personnes, lieu, restrictions, etat, message, cout, partiel, version);
INSERT INTO traiteur.etape (locataire_id, id, demande_id, rang, etat, par, le, message)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5(e.demande || ':' || e.rang)::uuid, e.demande::uuid, e.rang, e.etat, e.par,
       now() - make_interval(days => 2 - e.rang), e.message
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000030a1', 0, 'SOUMISE', 'resident-demo', NULL),
             ('6b2e0d7c-0000-4000-8000-0000000030a2', 0, 'SOUMISE', 'resident-demo', NULL),
             ('6b2e0d7c-0000-4000-8000-0000000030a2', 1, 'ACCEPTEE', 'cheffe-boreale', 'Confirmé ; livraison à 18 h 45.'),
             ('6b2e0d7c-0000-4000-8000-0000000030a3', 0, 'SOUMISE', 'resident-demo', NULL),
             ('6b2e0d7c-0000-4000-8000-0000000030a3', 1, 'REFUSEE', 'cheffe-boreale', 'Délai trop court (72 h).'))
         AS e(demande, rang, etat, par, message);
INSERT INTO traiteur.article_propose (locataire_id, id, demande_id, rang, nature, objet_id, nom, quantite, unite_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('6b2e0d7c-0000-4000-8000-0000000030a2' || ':article:0')::uuid,
        '6b2e0d7c-0000-4000-8000-0000000030a2', 0, 'METS', '7c3f1e2a-0000-4000-8000-0000000004a2', 'Pouding aux biscuits', 18, NULL);
--rollback DELETE FROM traiteur.article_propose WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM traiteur.etape WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM traiteur.demande WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:traiteur:demo-003-menu-du-jour context:demo
-- Démonstration VF-42 (données FICTIVES, ADR 0170) : le rôle « résident » fictif lit le menu du jour (menu.consulter-jour) ; le rôle
-- d'administration fictif des deux tenants de démonstration aussi. Déclaré ici, après la création du rôle « résident » (VF-30).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-resident')::uuid,
        'menu.consulter-jour')
ON CONFLICT DO NOTHING;
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'menu.consulter-jour'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
ON CONFLICT DO NOTHING;
--rollback DELETE FROM identite.permission_role WHERE permission = 'menu.consulter-jour' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
