--liquibase formatted sql

--changeset vinafood:production:demo-001-designations-permissions context:demo
-- Démonstration VF-13 (données FICTIVES) : le tenant fictif désigne ses catalogues « Types de repas », « Catégories de pertes »
-- et « Causes de pertes » (gabarit VF-00b) pour les rôles de la production ; le rôle d'administration fictif des deux tenants de
-- démonstration reçoit les trois permissions du module, le rôle « chef de cuisine » fictif la lecture et l'enregistrement.
-- Déclarées ici plutôt que dans les modules referentiel et identite pour ne pas toucher leur journal.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, d.role, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || d.catalogue)::uuid
FROM (VALUES ('production.types-repas', 'type-repas'), ('production.categories-perte', 'categorie-perte'),
             ('production.causes-perte', 'cause-perte')) AS d(role, catalogue);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('production.lire'), ('production.enregistrer'), ('production.parametrer')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid, p.permission
FROM (VALUES ('production.lire'), ('production.enregistrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'production.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM referentiel.designation_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND role LIKE 'production.%';

--changeset vinafood:production:demo-002-journee-registres context:demo
-- Démonstration VF-13 (données FICTIVES) : au dîner du jour de la migration sur le camp fictif, deux mets produits et servis ; un
-- surplus de poulet à la crème rangé dans la chambre froide ; deux pertes du jour (un mets refusé, une denrée périmée) et des
-- paramètres de production (seuil d'écart 10 %, conservation des surplus 2 jours).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO production.parametres (locataire_id, seuil_ecart, duree_conservation, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 10, 2, 1, 'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05');
INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee, produite, servie,
                                   motif_ecart, saisie_par, saisie_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, p.id::uuid, '6b2e0d7c-0000-4000-8000-0000000000b1'::uuid, current_date,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas/DINER')::uuid, p.recette::uuid, p.nom, p.planifiee,
       p.produite, p.servie, NULL, 'demonstration', now()
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000013a1', '7c3f1e2a-0000-4000-8000-0000000004a1', 'Poulet à la crème', 60, 62, 50),
             ('6b2e0d7c-0000-4000-8000-0000000013a2', '7c3f1e2a-0000-4000-8000-0000000004a2', 'Pouding aux biscuits', 40, 40, 35))
         AS p(id, recette, nom, planifiee, produite, servie);
INSERT INTO production.surplus (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, portions, utiliser_au_plus_tard,
                                lieu_id, nom_lieu, production_id, saisie_par, saisie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000013b1', '6b2e0d7c-0000-4000-8000-0000000000b1',
        current_date, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas/DINER')::uuid,
        '7c3f1e2a-0000-4000-8000-0000000004a1', 'Poulet à la crème', 12, current_date + 2, '6b2e0d7c-0000-4000-8000-0000000000c2',
        'Chambre froide', '6b2e0d7c-0000-4000-8000-0000000013a1', 'demonstration', now());
INSERT INTO production.perte (locataire_id, id, site_id, jour, type_repas_id, objet_nature, objet_id, objet_nom, quantite, unite_id,
                              categorie_id, cause_id, lieu_id, commentaire, valeur, valeur_partielle, depassement_confirme,
                              corrige_id, motif_correction, saisie_par, saisie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000013c1', '6b2e0d7c-0000-4000-8000-0000000000b1',
        current_date, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas/DINER')::uuid, 'METS',
        '7c3f1e2a-0000-4000-8000-0000000004a2', 'Pouding aux biscuits', 3, NULL,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'categorie-perte/RETOURS_CABARETS')::uuid,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'cause-perte/REFUS_USAGERS')::uuid, NULL,
        'Retours de cabarets du dîner', NULL, false, false, NULL, NULL, 'demonstration', now()),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000013c2', '6b2e0d7c-0000-4000-8000-0000000000b1',
        current_date, NULL, 'DENREE', '6b2e0d7c-0000-4000-8000-0000000002a5', 'Tofu ferme', 1.5,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure/KG')::uuid,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'categorie-perte/PEREMPTION')::uuid,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'cause-perte/MAUVAISE_ROTATION')::uuid,
        '6b2e0d7c-0000-4000-8000-0000000000c2', NULL, NULL, false, false, NULL, NULL, 'demonstration', now());
--rollback DELETE FROM production.perte WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM production.surplus WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM production.production WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM production.parametres WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:production:demo-003-historique-servi context:demo
-- Démonstration VF-17 (données FICTIVES) : quatre semaines de services observés sur le camp fictif, au dîner et au souper des 28
-- jours qui précèdent la migration. Deux mets offerts ensemble : « Sauté de protéines » (casserole, environ 62 % des portions
-- servies) et « Pouding aux biscuits » (végétarien, environ 38 %) — la configuration que le cycle d'hiver sert au dîner du jour 2
-- et au souper du jour 1. La popularité relative (VF-17) se calcule à la lecture sur ces portions servies.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO production.production (locataire_id, id, site_id, jour, type_repas_id, recette_id, nom_mets, planifiee, produite, servie,
                                   motif_ecart, saisie_par, saisie_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('demo-vf17-servi' || r.code || m.recette || d)::uuid,
       '6b2e0d7c-0000-4000-8000-0000000000b1'::uuid, current_date - d,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas/' || r.code)::uuid, m.recette::uuid, m.nom,
       m.planifiee, m.planifiee, m.base + d % m.variation, NULL, 'demonstration', now() - make_interval(days => d)
FROM generate_series(1, 28) AS d
CROSS JOIN (VALUES ('DINER'), ('SOUPER')) AS r(code)
CROSS JOIN (VALUES ('7c3f1e2a-0000-4000-8000-0000000004a4', 'Sauté de protéines', 36, 31, 3),
                   ('7c3f1e2a-0000-4000-8000-0000000004a2', 'Pouding aux biscuits', 24, 19, 2)) AS m(recette, nom, planifiee, base, variation);
--rollback DELETE FROM production.production WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND saisie_par = 'demonstration' AND jour < current_date;
