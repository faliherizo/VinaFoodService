--liquibase formatted sql

--changeset vinafood:referentiel:volume-001-types context:volume
-- Jeu « volume » (mesure de performance seulement) : tenant fictif principal et deux tenants « voisins » qui partagent les
-- tables, pour mesurer avec la RLS et des index réellement partagés. Identifiant des types = md5(tenant || code), que le jeu
-- « volume » du module patient recalcule sans lire ce module.
INSERT INTO referentiel.type_identifiant (locataire_id, id, code, libelles, portee, algorithme_validation,
                                         parametre_validation, sensibilite, caracteres_visibles, est_unique,
                                         exige_motif_demasquage, est_actif, justification_activation)
SELECT locataire::uuid, md5(locataire || code)::uuid, code, libelles::jsonb, portee, algorithme, parametre, sensibilite, 3, true,
       motif, true, NULL
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN (VALUES ('NAM', '{"fr-CA": "Numéro d''assurance maladie"}', 'LOCATAIRE', 'MOTIF', '[A-Z]{4}[0-9]{8}', 'MODEREE', false),
                   ('DOSSIER', '{"fr-CA": "Numéro de dossier"}', 'INSTALLATION', 'AUCUNE', NULL, 'MODEREE', false))
     AS t(code, libelles, portee, algorithme, parametre, sensibilite, motif);
--rollback DELETE FROM referentiel.type_identifiant WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';

--changeset vinafood:referentiel:volume-002-catalogues context:volume
-- Jeu « volume » des catalogues (MT-04) : par tenant de mesure, un catalogue « pathogene » de 300 valeurs et 5 000
-- correspondances SIL-P (ordre de grandeur d'une table de codes de laboratoire), et un catalogue « type-installation ».
-- Identifiants : catalogue = md5(tenant || 'K' || code), valeur = md5(tenant || 'V' || n) ; perf/outils/generer-donnees
-- les recalcule sans lire la base.
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT l.locataire::uuid, md5(l.locataire || 'K' || k.code)::uuid, k.code, k.libelles::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN (VALUES ('pathogene', '{"fr-CA": "Pathogènes"}'), ('type-installation', '{"fr-CA": "Types d''installation"}'))
     AS k(code, libelles);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT k.locataire_id, md5(k.locataire_id::text || 'V' || n)::uuid, k.id, 'P' || lpad(n::text, 3, '0'),
       jsonb_build_object('fr-CA', 'Pathogène ' || n), n, DATE '2020-01-01'
FROM referentiel.catalogue k CROSS JOIN generate_series(1, 300) AS n
WHERE k.code = 'pathogene' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT k.locataire_id, md5(k.locataire_id::text || 'T' || n)::uuid, k.id, 'TYPE-' || n,
       jsonb_build_object('fr-CA', 'Type ' || n), n, DATE '2020-01-01'
FROM referentiel.catalogue k CROSS JOIN generate_series(1, 5) AS n
WHERE k.code = 'type-installation' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id,
                                             effet_du)
SELECT k.locataire_id, md5(k.locataire_id::text || 'C' || n)::uuid, k.id, 'SIL-P', 'SRC-' || lpad(n::text, 5, '0'),
       md5(k.locataire_id::text || 'V' || (n % 300 + 1))::uuid, DATE '2020-01-01'
FROM referentiel.catalogue k CROSS JOIN generate_series(1, 5000) AS n
WHERE k.code = 'pathogene' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.correspondance_code WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.catalogue WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';

--changeset vinafood:referentiel:volume-003-voies-unites context:volume
-- Jeu « volume » de VM-01 : par tenant de mesure, un catalogue de 4 voies et un de 4 unités, désignés par les paramètres de la
-- pharmacie (pharmacie volume-001). Identifiants : catalogue = md5(tenant || 'K' || code), valeur = md5(tenant || 'W' || code).
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT l.locataire::uuid, md5(l.locataire || 'K' || k.code)::uuid, k.code, k.libelles::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN (VALUES ('voie-administration', '{"fr-CA": "Voies d''administration"}'), ('unite-dose', '{"fr-CA": "Unités de dose"}'))
     AS k(code, libelles);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT k.locataire_id, md5(k.locataire_id::text || 'W' || v.code)::uuid, k.id, v.code, jsonb_build_object('fr-CA', v.code),
       v.ordre, DATE '2020-01-01'
FROM referentiel.catalogue k
JOIN (VALUES ('voie-administration', 'IV', 1), ('voie-administration', 'PO', 2), ('voie-administration', 'IM', 3),
             ('voie-administration', 'SC', 4), ('unite-dose', 'G', 1), ('unite-dose', 'MG', 2), ('unite-dose', 'MU', 3),
             ('unite-dose', 'UI', 4)) AS v(catalogue, code, ordre) ON v.catalogue = k.code
WHERE k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN (SELECT id FROM referentiel.catalogue WHERE code IN ('voie-administration', 'unite-dose') AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%');
--rollback DELETE FROM referentiel.catalogue WHERE code IN ('voie-administration', 'unite-dose') AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';

--changeset vinafood:referentiel:volume-004-medicaments-gespharx context:volume
-- Jeu « volume » de VM-04 : par tenant de mesure, catalogue des médicaments (400 valeurs ATB-001… : codes des antimicrobiens de
-- pharmacie volume-001) désigné pour le rôle pharmacie.medicament, et correspondances fictives du système source GESPHARX
-- (GX-ATB-001… → ATB-001…, voies IV/PO/IM/SC, unités g/mg). Identifiants : catalogue md5(tenant || 'K' || code), valeur
-- md5(tenant || 'W' || code), correspondance md5(tenant || 'GX' || code source).
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT l.locataire::uuid, md5(l.locataire || 'K' || 'medicament-antimicrobien')::uuid, 'medicament-antimicrobien',
       '{"fr-CA": "Médicaments antimicrobiens"}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT k.locataire_id, md5(k.locataire_id::text || 'W' || 'ATB-' || lpad(n::text, 3, '0'))::uuid, k.id,
       'ATB-' || lpad(n::text, 3, '0'), jsonb_build_object('fr-CA', 'Antimicrobien ' || n), n, DATE '2020-01-01'
FROM referentiel.catalogue k CROSS JOIN generate_series(1, 400) AS n
WHERE k.code = 'medicament-antimicrobien' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT k.locataire_id, 'pharmacie.medicament', k.id FROM referentiel.catalogue k
WHERE k.code = 'medicament-antimicrobien' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id,
                                             effet_du)
SELECT v.locataire_id, md5(v.locataire_id::text || 'GX' || 'GX-' || v.code)::uuid, v.catalogue_id, 'GESPHARX', 'GX-' || v.code,
       v.id, DATE '2020-01-01'
FROM referentiel.valeur_catalogue v JOIN referentiel.catalogue k ON k.locataire_id = v.locataire_id AND k.id = v.catalogue_id
WHERE k.code = 'medicament-antimicrobien' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id,
                                             effet_du)
SELECT v.locataire_id, md5(v.locataire_id::text || 'GX' || c.source)::uuid, v.catalogue_id, 'GESPHARX', c.source, v.id,
       DATE '2020-01-01'
FROM referentiel.valeur_catalogue v JOIN referentiel.catalogue k ON k.locataire_id = v.locataire_id AND k.id = v.catalogue_id
JOIN (VALUES ('voie-administration', 'IV', 'IV'), ('voie-administration', 'PO', 'PO'), ('voie-administration', 'IM', 'IM'),
             ('voie-administration', 'SC', 'SC'), ('unite-dose', 'g', 'G'), ('unite-dose', 'mg', 'MG')) AS c(catalogue, source, cible)
     ON c.catalogue = k.code AND c.cible = v.code
WHERE k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.correspondance_code WHERE systeme_source = 'GESPHARX' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'pharmacie.medicament' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN (SELECT id FROM referentiel.catalogue WHERE code = 'medicament-antimicrobien' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%');
--rollback DELETE FROM referentiel.catalogue WHERE code = 'medicament-antimicrobien' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
