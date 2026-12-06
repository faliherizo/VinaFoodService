--liquibase formatted sql

--changeset vinafood:production:volume-001-designations-registres context:volume
-- Jeu « volume » (VF-13, données FICTIVES) : sur les 22 sites de chacun des trois tenants de mesure, 90 jours de production
-- (3 repas × 3 mets : 17 820 lignes par tenant, l'ordre de grandeur annuel du MCD ramené à un trimestre), un surplus par site et
-- par jour (1 980) et deux pertes par site et par jour (3 960). Les types de repas sont ceux du jeu VF-16, désignés aussi pour
-- production.types-repas ; catégories et causes de pertes : deux catalogues par tenant. Le rôle d'administration fictif reçoit
-- les permissions du module. Identifiants : catalogue = md5(tenant || 'VF13-K' || rôle), valeur = md5(tenant || 'VF13-T' || code).
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT l.locataire::uuid, md5(l.locataire || 'VF13-K' || k.role)::uuid, k.code, jsonb_build_object('fr-CA', k.libelle)
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN (VALUES ('production.categories-perte', 'vf13-categorie-perte', 'Catégories de pertes'),
                   ('production.causes-perte', 'vf13-cause-perte', 'Causes de pertes')) AS k(role, code, libelle);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT l.locataire::uuid, md5(l.locataire || 'VF13-T' || v.code)::uuid, md5(l.locataire || 'VF13-K' || v.role)::uuid, v.code,
       jsonb_build_object('fr-CA', v.libelle), v.ordre, DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN (VALUES ('production.categories-perte', 'PRODUCTION', 'Production', 1),
                   ('production.categories-perte', 'SERVICE', 'Service', 2),
                   ('production.causes-perte', 'SURPRODUCTION', 'Surproduction', 1),
                   ('production.causes-perte', 'REFUS_USAGERS', 'Refus des usagers', 2)) AS v(role, code, libelle, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT l.locataire::uuid, r.role, r.catalogue::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN LATERAL (VALUES ('production.types-repas', md5(l.locataire || 'VF16-K' || 'prevision.types-repas')),
                           ('production.categories-perte', md5(l.locataire || 'VF13-K' || 'production.categories-perte')),
                           ('production.causes-perte', md5(l.locataire || 'VF13-K' || 'production.causes-perte'))) AS r(role, catalogue);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('production.lire'), ('production.enregistrer'), ('production.parametrer')) AS p(permission);
INSERT INTO production.parametres (locataire_id, seuil_ecart, duree_conservation, version, modifie_par, modifie_le)
SELECT l.locataire::uuid, 10, 2, 1, 'volume', now()
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire);
INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee, produite, servie,
                                   motif_ecart, saisie_par, saisie_le)
SELECT l.locataire::uuid, md5(l.locataire || 'VF13-P' || i || '-' || r.code || '-' || m || '-' || d)::uuid,
       md5(l.locataire || 'I' || i)::uuid, current_date - d, md5(l.locataire || 'VF16-T' || r.code)::uuid,
       md5(l.locataire || 'VF13-R' || m)::uuid, 'Mets de mesure ' || m, 50, 50 + (d + i) % 5, 45, NULL, 'volume', now()
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(0, 89) AS d
CROSS JOIN generate_series(1, 3) AS m
CROSS JOIN (VALUES ('DEJEUNER'), ('DINER'), ('SOUPER')) AS r(code);
INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, portions, utiliser_au_plus_tard,
                                lieu_id, nom_lieu, production_id, saisie_par, saisie_le)
SELECT l.locataire::uuid, md5(l.locataire || 'VF13-S' || i || '-' || d)::uuid, md5(l.locataire || 'I' || i)::uuid, current_date - d,
       md5(l.locataire || 'VF16-T' || 'DINER')::uuid, md5(l.locataire || 'VF13-R' || 1)::uuid, 'Mets de mesure 1', 4,
       current_date - d + 2, md5(l.locataire || 'VF13-L' || i)::uuid, 'Chambre froide de mesure', NULL, 'volume', now()
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(0, 89) AS d;
INSERT INTO production.perte (locataire_id, id, site_id, jour, type_repas_id, objet_nature, objet_id, objet_nom, quantite, unite_id,
                              categorie_id, cause_id, lieu_id, commentaire, valeur, valeur_partielle, depassement_confirme,
                              corrige_id, motif_correction, saisie_par, saisie_le)
SELECT l.locataire::uuid, md5(l.locataire || 'VF13-X' || i || '-' || d || '-' || k)::uuid, md5(l.locataire || 'I' || i)::uuid,
       current_date - d, md5(l.locataire || 'VF16-T' || 'DINER')::uuid, 'METS', md5(l.locataire || 'VF13-R' || k)::uuid,
       'Mets de mesure ' || k, 2, NULL, md5(l.locataire || 'VF13-T' || 'PRODUCTION')::uuid,
       md5(l.locataire || 'VF13-T' || 'SURPRODUCTION')::uuid, NULL, NULL, 7.50, false, false, NULL, NULL, 'volume', now()
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(0, 89) AS d
CROSS JOIN generate_series(1, 2) AS k;
--rollback DELETE FROM production.perte WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM production.surplus WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM production.production WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM production.parametres WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'production.%' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.designation_catalogue WHERE role LIKE 'production.%' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND catalogue_id IN (SELECT id FROM referentiel.catalogue WHERE code LIKE 'vf13-%');
--rollback DELETE FROM referentiel.catalogue WHERE code LIKE 'vf13-%' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
