--liquibase formatted sql

--changeset vinafood:referentiel:demo-vf07-designation-journees-thematiques context:demo
-- Démonstration VF-07b (données FICTIVES) : le tenant fictif désigne son catalogue « Journées thématiques » (gabarit VF-00b)
-- pour le rôle menu.journees-thematiques.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'menu.journees-thematiques',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'journee-thematique')::uuid);
--rollback DELETE FROM referentiel.designation_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND role = 'menu.journees-thematiques';

--changeset vinafood:referentiel:demo-vf16-designation-types-prevision context:demo
-- Démonstration VF-16 (données FICTIVES) : le tenant fictif désigne ses catalogues « Types de repas », « Types de travaux » et
-- « Types d'événements » (gabarit VF-00b) pour les rôles de la prévision.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, d.role, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || d.catalogue)::uuid
FROM (VALUES ('prevision.types-repas', 'type-repas'), ('prevision.types-travaux', 'type-travaux'),
             ('prevision.types-evenement', 'type-evenement')) AS d(role, catalogue);
--rollback DELETE FROM referentiel.designation_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND role IN ('prevision.types-repas', 'prevision.types-travaux', 'prevision.types-evenement');

--changeset vinafood:referentiel:volume-vf16-types-prevision context:volume
-- Jeu « volume » (VF-16, données FICTIVES) : les trois tenants de mesure n'ont pas le gabarit alimentaire ; chacun reçoit trois
-- catalogues (types de repas, de travaux, d'événements) désignés pour les rôles de la prévision. Identifiants : catalogue =
-- md5(tenant || 'VF16-K' || rôle), valeur = md5(tenant || 'VF16-T' || code).
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT l.locataire::uuid, md5(l.locataire || 'VF16-K' || k.role)::uuid, k.code, jsonb_build_object('fr-CA', k.libelle)
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN (VALUES ('prevision.types-repas', 'vf16-type-repas', 'Types de repas'),
                   ('prevision.types-travaux', 'vf16-type-travaux', 'Types de travaux'),
                   ('prevision.types-evenement', 'vf16-type-evenement', 'Types d''événements')) AS k(role, code, libelle);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT l.locataire::uuid, md5(l.locataire || 'VF16-T' || v.code)::uuid, md5(l.locataire || 'VF16-K' || v.role)::uuid, v.code,
       jsonb_build_object('fr-CA', v.libelle), v.ordre, DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN (VALUES ('prevision.types-repas', 'DEJEUNER', 'Déjeuner', 1), ('prevision.types-repas', 'DINER', 'Dîner', 2),
                   ('prevision.types-repas', 'SOUPER', 'Souper', 3),
                   ('prevision.types-travaux', 'ARRET_PLANIFIE', 'Arrêt planifié', 1),
                   ('prevision.types-evenement', 'VISITE', 'Visite', 1)) AS v(role, code, libelle, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT l.locataire::uuid, r.role, md5(l.locataire || 'VF16-K' || r.role)::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN (VALUES ('prevision.types-repas'), ('prevision.types-travaux'), ('prevision.types-evenement')) AS r(role);
--rollback DELETE FROM referentiel.designation_catalogue WHERE role LIKE 'prevision.types-%' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND catalogue_id IN (SELECT id FROM referentiel.catalogue WHERE code LIKE 'vf16-type-%');
--rollback DELETE FROM referentiel.catalogue WHERE code LIKE 'vf16-type-%' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';

--changeset vinafood:referentiel:demo-vf08-designation-menu context:demo
-- Démonstration VF-08 (données FICTIVES) : le tenant fictif désigne ses catalogues « Types de repas » et « Familles d'aliments »
-- (gabarit VF-00b) pour les rôles du menu.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, d.role, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || d.catalogue)::uuid
FROM (VALUES ('menu.types-repas', 'type-repas'), ('menu.familles-aliments', 'famille-aliment')) AS d(role, catalogue);
--rollback DELETE FROM referentiel.designation_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND role IN ('menu.types-repas', 'menu.familles-aliments');
