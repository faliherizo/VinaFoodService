--liquibase formatted sql

--changeset vinafood:referentiel:demo-vf02-designation-catalogue context:demo
-- Démonstration VF-02 (données FICTIVES) : le tenant fictif désigne ses catalogues « Catégories de denrées », « Unités de
-- mesure » et « Allergènes » (gabarit VF-00b) pour les rôles du module catalogue.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, d.role, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || d.code)::uuid
FROM (VALUES ('catalogue.categories', 'categorie-denree'), ('catalogue.unites', 'unite-mesure'),
             ('catalogue.allergenes', 'allergene')) AS d(role, code);
--rollback DELETE FROM referentiel.designation_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND role IN ('catalogue.categories', 'catalogue.unites', 'catalogue.allergenes');
