--liquibase formatted sql

--changeset vinafood:referentiel:demo-vf04-designation-recette context:demo
-- Démonstration VF-04 (données FICTIVES) : les deux tenants de démonstration reçoivent un catalogue « Modes de cuisson » (absent
-- du gabarit VF-00b) et désignent leurs catalogues « Types de plat », « Modes de cuisson » et « Ustensiles de service » pour les
-- rôles du module recette. Identifiants : même convention que le gabarit, md5(tenant || 'gabarit' || catalogue [|| '/' || code]).
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT t.id::uuid, md5(t.id || 'gabarit' || 'mode-cuisson')::uuid, 'mode-cuisson',
       '{"fr-CA": "Modes de cuisson", "en-CA": "Cooking methods"}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT t.id::uuid, md5(t.id || 'gabarit' || 'mode-cuisson' || '/' || v.code)::uuid, md5(t.id || 'gabarit' || 'mode-cuisson')::uuid,
       v.code, v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('FOUR', '{"fr-CA": "Four", "en-CA": "Oven"}', 10),
                   ('BRAISAGE', '{"fr-CA": "Braisage", "en-CA": "Braising"}', 20),
                   ('VAPEUR', '{"fr-CA": "Vapeur", "en-CA": "Steaming"}', 30),
                   ('GRIL', '{"fr-CA": "Gril", "en-CA": "Grilling"}', 40)) AS v(code, libelles, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, d.role, md5(t.id || 'gabarit' || d.catalogue)::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('recette.types-plat', 'type-plat'), ('recette.modes-cuisson', 'mode-cuisson'),
                   ('recette.ustensiles', 'ustensile-service')) AS d(role, catalogue);
--rollback DELETE FROM referentiel.designation_catalogue WHERE role LIKE 'recette.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN (SELECT id FROM referentiel.catalogue WHERE code = 'mode-cuisson' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9'));
--rollback DELETE FROM referentiel.catalogue WHERE code = 'mode-cuisson' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
