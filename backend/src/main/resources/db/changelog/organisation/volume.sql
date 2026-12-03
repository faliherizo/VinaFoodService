--liquibase formatted sql

--changeset vinafood:organisation:volume-001-structure context:volume
-- Jeu « volume » : 22 installations (ordre de grandeur du Devis) et 20 unités chacune, pour les trois tenants de mesure.
INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du)
SELECT l.locataire::uuid, md5(l.locataire || 'I' || n)::uuid, 'INST-' || lpad(n::text, 2, '0'), 'Installation ' || n, DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS n;
INSERT INTO organisation.unite (locataire_id, id, installation_id, code, nom)
SELECT i.locataire_id, gen_random_uuid(), i.id, 'U-' || lpad(n::text, 2, '0'), 'Unité ' || n
FROM organisation.installation i CROSS JOIN generate_series(1, 20) AS n
WHERE i.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM organisation.unite WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM organisation.installation WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';

--changeset vinafood:organisation:volume-002-parametres context:volume
-- Chaque tenant de mesure désigne son catalogue des types d'installation (referentiel/volume.sql : md5(tenant || 'K' || code)).
INSERT INTO organisation.parametre_organisation (locataire_id, catalogue_types_installation_id)
SELECT l.locataire::uuid, md5(l.locataire || 'K' || 'type-installation')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire);
--rollback DELETE FROM organisation.parametre_organisation WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
