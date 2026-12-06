--liquibase formatted sql

--changeset vinafood:inventaire:demo-001-permissions-references context:demo
-- Démonstration VF-11 (données FICTIVES) : permissions du module inventaire au rôle d'administration fictif des deux tenants de
-- démonstration (le rôle « chef de cuisine » fictif lit et saisit l'inventaire de ses sites) ; catalogue « Motifs d'ajustement »
-- propre à chaque tenant et désignations des rôles inventaire.motifs-ajustement et inventaire.periodicites (gabarit VF-00b).
-- Identifiants : catalogue = md5(tenant || 'VF11-K'), valeur = md5(tenant || 'VF11-M' || code).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('inventaire.lire'), ('inventaire.ecrire'), ('inventaire.configurer')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid, p.permission
FROM (VALUES ('inventaire.lire'), ('inventaire.ecrire')) AS p(permission);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT t.id::uuid, md5(t.id || 'VF11-K')::uuid, 'motif-ajustement-inventaire',
       '{"fr-CA": "Motifs d''ajustement d''inventaire", "en-CA": "Inventory adjustment reasons"}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT t.id::uuid, md5(t.id || 'VF11-M' || v.code)::uuid, md5(t.id || 'VF11-K')::uuid, v.code, v.libelles::jsonb, v.ordre,
       DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('BRIS', '{"fr-CA": "Bris", "en-CA": "Breakage"}', 10),
                   ('ERREUR_SAISIE', '{"fr-CA": "Erreur de saisie", "en-CA": "Entry error"}', 20),
                   ('DON', '{"fr-CA": "Don", "en-CA": "Donation"}', 30),
                   ('CONSOMMATION_NON_SAISIE', '{"fr-CA": "Consommation non saisie", "en-CA": "Unrecorded use"}', 40))
         AS v(code, libelles, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, d.role, CASE d.role WHEN 'inventaire.motifs-ajustement' THEN md5(t.id || 'VF11-K')::uuid
                                       ELSE md5(t.id || 'gabarit' || 'periodicite')::uuid END
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('inventaire.motifs-ajustement'), ('inventaire.periodicites')) AS d(role);
--rollback DELETE FROM referentiel.designation_catalogue WHERE role LIKE 'inventaire.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN (SELECT id FROM referentiel.catalogue WHERE code = 'motif-ajustement-inventaire');
--rollback DELETE FROM referentiel.catalogue WHERE code = 'motif-ajustement-inventaire' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'inventaire.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:inventaire:demo-002-journal-camp context:demo
-- Démonstration VF-11 (données FICTIVES) : au camp de démonstration, trois entrées, une sortie de production et une prise
-- hebdomadaire terminée dont l'écart sur la farine (−0,5 kg) est devenu un ajustement du journal. Valeurs au coût moyen pondéré
-- (ADR 0124) : farine 25 kg à 1,80 $ = 45,0000 ; sortie de 5 kg = −9,0000 ; ajustement de 0,5 kg = −0,9000. Aucune prise en cours.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur, motif_id,
                                  origine_type, origine_id, auteur, survenu_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, m.id::uuid, '6b2e0d7c-0000-4000-8000-0000000000b1'::uuid, m.denree::uuid,
       m.nature, m.quantite, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || m.unite)::uuid,
       m.cout, m.valeur, NULL, m.origine_type, m.origine::uuid, 'demonstration', m.le::timestamptz
FROM (VALUES ('6b2e0d7c-0000-4000-8000-000000001101', '6b2e0d7c-0000-4000-8000-0000000002a3', 'ENTREE', 25.000, 'KG', 1.800000,
              45.0000, NULL, NULL, '2026-11-23 08:00:00-05'),
             ('6b2e0d7c-0000-4000-8000-000000001102', '6b2e0d7c-0000-4000-8000-0000000002a2', 'ENTREE', 40.000, 'L', 1.500000,
              60.0000, NULL, NULL, '2026-11-23 08:05:00-05'),
             ('6b2e0d7c-0000-4000-8000-000000001103', '6b2e0d7c-0000-4000-8000-0000000002a1', 'ENTREE', 20.000, 'KG', 12.000000,
              240.0000, NULL, NULL, '2026-11-23 08:10:00-05'),
             ('6b2e0d7c-0000-4000-8000-000000001104', '6b2e0d7c-0000-4000-8000-0000000002a3', 'SORTIE_PRODUCTION', -5.000, 'KG',
              1.800000, -9.0000, NULL, NULL, '2026-11-25 10:00:00-05'),
             ('6b2e0d7c-0000-4000-8000-000000001105', '6b2e0d7c-0000-4000-8000-0000000002a3', 'AJUSTEMENT', -0.500, 'KG',
              1.800000, -0.9000, 'PRISE', '6b2e0d7c-0000-4000-8000-000000001201', '2026-11-29 16:00:00-05'))
         AS m(id, denree, nature, quantite, unite, cout, valeur, origine_type, origine, le);
INSERT INTO inventaire.prise (locataire_id, id, site_id, periodicite_id, etat, commencee_par, commencee_le, terminee_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000001201', '6b2e0d7c-0000-4000-8000-0000000000b1',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'periodicite' || '/' || 'HEBDOMADAIRE')::uuid, 'EN_COURS',
        'demonstration', TIMESTAMPTZ '2026-11-29 14:00:00-05', NULL);
INSERT INTO inventaire.ligne_comptage (locataire_id, prise_id, denree_id, quantite, est_confirmee, comptee_par, comptee_le, theorique,
                                       ecart)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, '6b2e0d7c-0000-4000-8000-000000001201'::uuid, l.denree::uuid, l.quantite, FALSE,
       'demonstration', TIMESTAMPTZ '2026-11-29 15:00:00-05', l.theorique, l.ecart
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000002a1', 20.000, 20.000, 0.000),
             ('6b2e0d7c-0000-4000-8000-0000000002a2', 40.000, 40.000, 0.000),
             ('6b2e0d7c-0000-4000-8000-0000000002a3', 19.500, 20.000, -0.500)) AS l(denree, quantite, theorique, ecart);
UPDATE inventaire.prise SET etat = 'TERMINEE', terminee_le = TIMESTAMPTZ '2026-11-29 16:00:00-05'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-000000001201';
--rollback SET LOCAL app.portee = 'plateforme';
--rollback DELETE FROM inventaire.ligne_comptage WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM inventaire.prise WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM inventaire.mouvement WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
