--liquibase formatted sql

--changeset vinafood:traiteur:volume-001-demandes context:volume
-- Jeu « volume » (VF-30, données FICTIVES) : chaque tenant de mesure désigne un catalogue de types de traiteur (3 valeurs) ; sur
-- ses 22 sites, 40 demandes par site (880 par tenant) de 40 résidents fictifs, réparties entre les états, avec leur étape de dépôt.
-- Le rôle d'administration fictif reçoit les permissions du module. Identifiants : catalogue = md5(tenant || 'VF30-K'), valeur =
-- md5(tenant || 'VF30-T' || code), demande = md5(tenant || 'VF30-D' || site || '-' || n).
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT l.locataire::uuid, md5(l.locataire || 'VF30-K')::uuid, 'vf30-type-traiteur', jsonb_build_object('fr-CA', 'Types de traiteur')
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT l.locataire::uuid, md5(l.locataire || 'VF30-T' || v.code)::uuid, md5(l.locataire || 'VF30-K')::uuid, v.code,
       jsonb_build_object('fr-CA', v.libelle), v.ordre, DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN (VALUES ('PAUSE_CAFE', 'Pause-café', 1), ('GATEAU', 'Gâteau', 2), ('BBQ', 'BBQ', 3)) AS v(code, libelle, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT l.locataire::uuid, 'traiteur.types', md5(l.locataire || 'VF30-K')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('traiteur.demander'), ('traiteur.lire'), ('traiteur.examiner'), ('traiteur.parametrer')) AS p(permission);
INSERT INTO traiteur.demande (locataire_id, id, site_id, demandeur, type_traiteur_id, jour, heure, personnes, lieu, restrictions, remarques,
                              etat, message, cout_estime, cout_partiel, version, demandee_le)
SELECT l.locataire::uuid, md5(l.locataire || 'VF30-D' || i || '-' || n)::uuid, md5(l.locataire || 'I' || i)::uuid,
       'resident-volume-' || n, md5(l.locataire || 'VF30-T' || (ARRAY['PAUSE_CAFE', 'GATEAU', 'BBQ'])[1 + n % 3])::uuid,
       current_date + (n % 30), TIME '10:00' + make_interval(hours => n % 8), 5 + n % 40, 'Salle ' || (1 + n % 4), NULL, NULL,
       (ARRAY['SOUMISE', 'SOUMISE', 'ACCEPTEE', 'REFUSEE'])[1 + n % 4], NULL, NULL, NULL, 0, now() - make_interval(days => n % 10)
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 40) AS n;
INSERT INTO traiteur.etape (locataire_id, id, demande_id, rang, etat, par, le, message)
SELECT d.locataire_id, md5(d.id::text || ':0')::uuid, d.id, 0, d.etat, d.demandeur, d.demandee_le, NULL
FROM traiteur.demande d
WHERE d.locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM traiteur.etape WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM traiteur.demande WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'traiteur.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'traiteur.types' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN (SELECT md5(l || 'VF30-K')::uuid FROM unnest(ARRAY['0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2']) AS l);
--rollback DELETE FROM referentiel.catalogue WHERE id IN (SELECT md5(l || 'VF30-K')::uuid FROM unnest(ARRAY['0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2']) AS l);

--changeset vinafood:traiteur:volume-002-menu-du-jour context:volume
-- Jeu « volume » (VF-42, données FICTIVES) : le rôle d'administration fictif des tenants de mesure lit le menu du jour (plan vf42).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'menu.consulter-jour'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
ON CONFLICT DO NOTHING;
--rollback DELETE FROM identite.permission_role WHERE permission = 'menu.consulter-jour' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
