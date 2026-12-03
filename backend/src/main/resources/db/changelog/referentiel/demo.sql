--liquibase formatted sql

--changeset vinafood:referentiel:demo-001-types-identifiant context:demo
-- Gabarit d'amorçage de DÉMONSTRATION (profil local) pour le tenant fictif « demo ». En production, ces valeurs viennent du
-- gabarit appliqué à la création du tenant et restent modifiables par son administrateur (ADR 0005). Le NAS est inactif.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.type_identifiant (locataire_id, id, code, libelles, portee, algorithme_validation,
                                         parametre_validation, sensibilite, caracteres_visibles, est_unique,
                                         exige_motif_demasquage, est_actif, justification_activation)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6a1d0c51-0000-4000-8000-0000000000a1', 'NAM',
        '{"fr-CA": "Numéro d''assurance maladie", "en-CA": "Health insurance number"}', 'LOCATAIRE', 'MOTIF',
        '[A-Z]{4}[0-9]{8}', 'MODEREE', 3, true, false, true, NULL),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6a1d0c51-0000-4000-8000-0000000000a2', 'DOSSIER',
        '{"fr-CA": "Numéro de dossier de l''installation", "en-CA": "Facility record number"}', 'INSTALLATION', 'AUCUNE',
        NULL, 'MODEREE', 3, true, false, true, NULL),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6a1d0c51-0000-4000-8000-0000000000a3', 'NAS',
        '{"fr-CA": "Numéro d''assurance sociale", "en-CA": "Social insurance number"}', 'LOCATAIRE', 'LUHN',
        NULL, 'ELEVEE', 3, true, true, false, NULL);
--rollback DELETE FROM referentiel.type_identifiant WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:referentiel:demo-002-catalogues context:demo
-- Catalogues de DÉMONSTRATION (profil local) : exemples génériques, modifiables par l'administrateur du tenant fictif. En
-- production, ils viennent du gabarit d'amorçage du tenant (MT-01) ; aucune liste n'est figée dans le code (ADR 0005).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000000c1', 'type-installation',
        '{"fr-CA": "Types d''installation", "en-CA": "Facility types"}'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000000c2', 'pathogene',
        '{"fr-CA": "Pathogènes", "en-CA": "Pathogens"}'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000000c3', 'type-precaution',
        '{"fr-CA": "Types de précaution", "en-CA": "Precaution types"}');
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, v.id::uuid, v.catalogue::uuid, v.code, v.libelles::jsonb, v.ordre,
       DATE '2020-01-01'
FROM (VALUES ('7c3f1e8d-0000-4000-8000-000000000d01', '7c3f1e8d-0000-4000-8000-0000000000c1', 'CH',
              '{"fr-CA": "Centre hospitalier", "en-CA": "Hospital"}', 1),
             ('7c3f1e8d-0000-4000-8000-000000000d02', '7c3f1e8d-0000-4000-8000-0000000000c1', 'CHSLD',
              '{"fr-CA": "Centre d''hébergement de soins de longue durée", "en-CA": "Long-term care centre"}', 2),
             ('7c3f1e8d-0000-4000-8000-000000000d03', '7c3f1e8d-0000-4000-8000-0000000000c1', 'MDAA',
              '{"fr-CA": "Maison des aînés et maison alternative", "en-CA": "Seniors'' and alternative home"}', 3),
             ('7c3f1e8d-0000-4000-8000-000000000d11', '7c3f1e8d-0000-4000-8000-0000000000c2', 'SARM',
              '{"fr-CA": "Staphylococcus aureus résistant à la méthicilline", "en-CA": "Methicillin-resistant Staphylococcus aureus"}', 1),
             ('7c3f1e8d-0000-4000-8000-000000000d12', '7c3f1e8d-0000-4000-8000-0000000000c2', 'ERV',
              '{"fr-CA": "Entérocoque résistant à la vancomycine", "en-CA": "Vancomycin-resistant Enterococcus"}', 2),
             ('7c3f1e8d-0000-4000-8000-000000000d13', '7c3f1e8d-0000-4000-8000-0000000000c2', 'EPC',
              '{"fr-CA": "Entérobactérie productrice de carbapénémase", "en-CA": "Carbapenemase-producing Enterobacterales"}', 3),
             ('7c3f1e8d-0000-4000-8000-000000000d14', '7c3f1e8d-0000-4000-8000-0000000000c2', 'CDIFF',
              '{"fr-CA": "Clostridioides difficile", "en-CA": "Clostridioides difficile"}', 4),
             ('7c3f1e8d-0000-4000-8000-000000000d21', '7c3f1e8d-0000-4000-8000-0000000000c3', 'CONTACT',
              '{"fr-CA": "Précautions contact", "en-CA": "Contact precautions"}', 1),
             ('7c3f1e8d-0000-4000-8000-000000000d22', '7c3f1e8d-0000-4000-8000-0000000000c3', 'GOUTTELETTES',
              '{"fr-CA": "Précautions gouttelettes", "en-CA": "Droplet precautions"}', 2),
             ('7c3f1e8d-0000-4000-8000-000000000d23', '7c3f1e8d-0000-4000-8000-0000000000c3', 'AERIENNES',
              '{"fr-CA": "Précautions aériennes", "en-CA": "Airborne precautions"}', 3))
     AS v(id, catalogue, code, libelles, ordre);
INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id,
                                             effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, c.id::uuid, '7c3f1e8d-0000-4000-8000-0000000000c2'::uuid, 'SIL-P', c.code,
       c.valeur::uuid, DATE '2020-01-01'
FROM (VALUES ('7c3f1e8d-0000-4000-8000-000000000e01', 'MRSA', '7c3f1e8d-0000-4000-8000-000000000d11'),
             ('7c3f1e8d-0000-4000-8000-000000000e02', 'VRE', '7c3f1e8d-0000-4000-8000-000000000d12'),
             ('7c3f1e8d-0000-4000-8000-000000000e03', 'CPE', '7c3f1e8d-0000-4000-8000-000000000d13'),
             ('7c3f1e8d-0000-4000-8000-000000000e04', 'C.DIFF', '7c3f1e8d-0000-4000-8000-000000000d14')) AS c(id, code, valeur);
--rollback DELETE FROM referentiel.correspondance_code WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM referentiel.catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:referentiel:demo-003-sexes context:demo
-- ST-13 bis : catalogue des sexes de DÉMONSTRATION et correspondances des codes PID-8 des systèmes sources fictifs (CLINIBASE,
-- SIL-P). Valeurs attendues par SI-SPIN : Q-54 ; le tenant les modifie, aucune liste n'est figée dans le code (ADR 0005).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000005e0', 'sexe', '{"fr-CA": "Sexes", "en-CA": "Sexes"}');
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, v.id::uuid, '7c3f1e8d-0000-4000-8000-0000000005e0'::uuid, v.code,
       v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES ('7c3f1e8d-0000-4000-8000-0000000005e1', 'F', '{"fr-CA": "Féminin", "en-CA": "Female"}', 1),
             ('7c3f1e8d-0000-4000-8000-0000000005e2', 'M', '{"fr-CA": "Masculin", "en-CA": "Male"}', 2),
             ('7c3f1e8d-0000-4000-8000-0000000005e3', 'X', '{"fr-CA": "Autre", "en-CA": "Other"}', 3),
             ('7c3f1e8d-0000-4000-8000-0000000005e4', 'U', '{"fr-CA": "Inconnu", "en-CA": "Unknown"}', 4)) AS v(id, code, libelles, ordre);
INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id,
                                             effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5(s.systeme || v.code)::uuid, '7c3f1e8d-0000-4000-8000-0000000005e0'::uuid,
       s.systeme, v.code, v.id::uuid, DATE '2020-01-01'
FROM (VALUES ('CLINIBASE'), ('SIL-P')) AS s(systeme)
CROSS JOIN (VALUES ('F', '7c3f1e8d-0000-4000-8000-0000000005e1'), ('M', '7c3f1e8d-0000-4000-8000-0000000005e2'),
                   ('X', '7c3f1e8d-0000-4000-8000-0000000005e3'), ('U', '7c3f1e8d-0000-4000-8000-0000000005e4')) AS v(code, id);
--rollback DELETE FROM referentiel.correspondance_code WHERE catalogue_id = '7c3f1e8d-0000-4000-8000-0000000005e0';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id = '7c3f1e8d-0000-4000-8000-0000000005e0';
--rollback DELETE FROM referentiel.catalogue WHERE id = '7c3f1e8d-0000-4000-8000-0000000005e0';

--changeset vinafood:referentiel:demo-004-designation-sexes context:demo
-- ST-13 bis : le tenant fictif désigne son catalogue des sexes pour le rôle patient.sexe.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'patient.sexe', '7c3f1e8d-0000-4000-8000-0000000005e0');
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'patient.sexe';

--changeset vinafood:referentiel:demo-005-specialites-et-raisons context:demo
-- ST-16 a : spécialités et raisons d'admission FICTIVES, correspondances des codes CLINIBASE (PV1-10, PV2-3), désignées pour le
-- tenant fictif (rôles parcours.specialite et parcours.raison-admission). Aucune liste figée dans le code (ADR 0005).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000006a0', 'specialite',
        '{"fr-CA": "Spécialités", "en-CA": "Specialties"}'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000006b0', 'raison-admission',
        '{"fr-CA": "Raisons d''admission", "en-CA": "Admission reasons"}');
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, v.id::uuid, v.catalogue::uuid, v.code, v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES ('7c3f1e8d-0000-4000-8000-0000000006a1', '7c3f1e8d-0000-4000-8000-0000000006a0', 'MEDECINE',
              '{"fr-CA": "Médecine interne", "en-CA": "Internal medicine"}', 1),
             ('7c3f1e8d-0000-4000-8000-0000000006a2', '7c3f1e8d-0000-4000-8000-0000000006a0', 'CHIRURGIE',
              '{"fr-CA": "Chirurgie", "en-CA": "Surgery"}', 2),
             ('7c3f1e8d-0000-4000-8000-0000000006b1', '7c3f1e8d-0000-4000-8000-0000000006b0', 'ORTHOPEDIE',
              '{"fr-CA": "Orthopédie", "en-CA": "Orthopedics"}', 1),
             ('7c3f1e8d-0000-4000-8000-0000000006b2', '7c3f1e8d-0000-4000-8000-0000000006b0', 'INFECTION',
              '{"fr-CA": "Infection", "en-CA": "Infection"}', 2)) AS v(id, catalogue, code, libelles, ordre);
INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id, effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('st16' || c.source)::uuid, c.catalogue::uuid, 'CLINIBASE', c.source,
       c.valeur::uuid, DATE '2020-01-01'
FROM (VALUES ('MED', '7c3f1e8d-0000-4000-8000-0000000006a0', '7c3f1e8d-0000-4000-8000-0000000006a1'),
             ('CHIR', '7c3f1e8d-0000-4000-8000-0000000006a0', '7c3f1e8d-0000-4000-8000-0000000006a2'),
             ('ORTHO', '7c3f1e8d-0000-4000-8000-0000000006b0', '7c3f1e8d-0000-4000-8000-0000000006b1'),
             ('INF', '7c3f1e8d-0000-4000-8000-0000000006b0', '7c3f1e8d-0000-4000-8000-0000000006b2')) AS c(source, catalogue, valeur);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'parcours.specialite', '7c3f1e8d-0000-4000-8000-0000000006a0'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'parcours.raison-admission', '7c3f1e8d-0000-4000-8000-0000000006b0');
--rollback DELETE FROM referentiel.designation_catalogue WHERE role IN ('parcours.specialite', 'parcours.raison-admission');
--rollback DELETE FROM referentiel.correspondance_code WHERE catalogue_id IN ('7c3f1e8d-0000-4000-8000-0000000006a0', '7c3f1e8d-0000-4000-8000-0000000006b0');
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN ('7c3f1e8d-0000-4000-8000-0000000006a0', '7c3f1e8d-0000-4000-8000-0000000006b0');
--rollback DELETE FROM referentiel.catalogue WHERE id IN ('7c3f1e8d-0000-4000-8000-0000000006a0', '7c3f1e8d-0000-4000-8000-0000000006b0');

--changeset vinafood:referentiel:demo-006-voies-unites context:demo
-- VM-01 : catalogues de DÉMONSTRATION des voies d'administration et des unités de dose, que les paramètres de la pharmacie du
-- tenant fictif désignent (pharmacie demo-027). En production, ils viennent du gabarit d'amorçage (ADR 0005, ADR 0041).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000007a0', 'voie-administration',
        '{"fr-CA": "Voies d''administration", "en-CA": "Routes of administration"}'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000007b0', 'unite-dose',
        '{"fr-CA": "Unités de dose", "en-CA": "Dose units"}');
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, v.id::uuid, v.catalogue::uuid, v.code, v.libelles::jsonb, v.ordre,
       DATE '2020-01-01'
FROM (VALUES ('7c3f1e8d-0000-4000-8000-0000000007a1', '7c3f1e8d-0000-4000-8000-0000000007a0', 'IV',
              '{"fr-CA": "Intraveineuse", "en-CA": "Intravenous"}', 1),
             ('7c3f1e8d-0000-4000-8000-0000000007a2', '7c3f1e8d-0000-4000-8000-0000000007a0', 'PO',
              '{"fr-CA": "Orale", "en-CA": "Oral"}', 2),
             ('7c3f1e8d-0000-4000-8000-0000000007a3', '7c3f1e8d-0000-4000-8000-0000000007a0', 'IM',
              '{"fr-CA": "Intramusculaire", "en-CA": "Intramuscular"}', 3),
             ('7c3f1e8d-0000-4000-8000-0000000007b1', '7c3f1e8d-0000-4000-8000-0000000007b0', 'G',
              '{"fr-CA": "g", "en-CA": "g"}', 1),
             ('7c3f1e8d-0000-4000-8000-0000000007b2', '7c3f1e8d-0000-4000-8000-0000000007b0', 'MG',
              '{"fr-CA": "mg", "en-CA": "mg"}', 2),
             ('7c3f1e8d-0000-4000-8000-0000000007b3', '7c3f1e8d-0000-4000-8000-0000000007b0', 'MU',
              '{"fr-CA": "MU (million d''unités)", "en-CA": "MU (million units)"}', 3))
     AS v(id, catalogue, code, libelles, ordre);
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN ('7c3f1e8d-0000-4000-8000-0000000007a0', '7c3f1e8d-0000-4000-8000-0000000007b0');
--rollback DELETE FROM referentiel.catalogue WHERE id IN ('7c3f1e8d-0000-4000-8000-0000000007a0', '7c3f1e8d-0000-4000-8000-0000000007b0');

--changeset vinafood:referentiel:demo-008-medicaments-gespharx context:demo
-- VM-04 (ADR 0042) : catalogue de DÉMONSTRATION des médicaments antimicrobiens (codes des antimicrobiens fictifs de pharmacie
-- demo-027), désigné pour le rôle pharmacie.medicament, et correspondances fictives du système source GESPHARX : médicaments,
-- voies (codes HL7 de la table 0162) et unités. Aucun code de GespharX n'est dans le logiciel ; en production, ces
-- correspondances sont saisies par l'administrateur du tenant (écran des catalogues, MT-04).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000009b0', 'medicament-antimicrobien',
        '{"fr-CA": "Médicaments antimicrobiens", "en-CA": "Antimicrobial drugs"}');
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, v.id::uuid, '7c3f1e8d-0000-4000-8000-0000000009b0'::uuid, v.code,
       v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES ('7c3f1e8d-0000-4000-8000-0000000009b1', 'PIP-TAZO', '{"fr-CA": "Pipéracilline-tazobactam", "en-CA": "Piperacillin-tazobactam"}', 1),
             ('7c3f1e8d-0000-4000-8000-0000000009b2', 'VANCO', '{"fr-CA": "Vancomycine", "en-CA": "Vancomycin"}', 2),
             ('7c3f1e8d-0000-4000-8000-0000000009b3', 'MERO', '{"fr-CA": "Méropénem", "en-CA": "Meropenem"}', 3),
             ('7c3f1e8d-0000-4000-8000-0000000009b4', 'CEFTRI', '{"fr-CA": "Ceftriaxone", "en-CA": "Ceftriaxone"}', 4))
     AS v(id, code, libelles, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'pharmacie.medicament', '7c3f1e8d-0000-4000-8000-0000000009b0');
INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id,
                                             effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('GESPHARX' || c.catalogue || c.code)::uuid, c.catalogue::uuid,
       'GESPHARX', c.code, c.valeur::uuid, DATE '2020-01-01'
FROM (VALUES ('7c3f1e8d-0000-4000-8000-0000000009b0', 'GX-PIPTAZ45', '7c3f1e8d-0000-4000-8000-0000000009b1'),
             ('7c3f1e8d-0000-4000-8000-0000000009b0', 'GX-VANCO1G', '7c3f1e8d-0000-4000-8000-0000000009b2'),
             ('7c3f1e8d-0000-4000-8000-0000000009b0', 'GX-MERO1G', '7c3f1e8d-0000-4000-8000-0000000009b3'),
             ('7c3f1e8d-0000-4000-8000-0000000009b0', 'GX-CEFTRI2G', '7c3f1e8d-0000-4000-8000-0000000009b4'),
             ('7c3f1e8d-0000-4000-8000-0000000007a0', 'IV', '7c3f1e8d-0000-4000-8000-0000000007a1'),
             ('7c3f1e8d-0000-4000-8000-0000000007a0', 'PO', '7c3f1e8d-0000-4000-8000-0000000007a2'),
             ('7c3f1e8d-0000-4000-8000-0000000007a0', 'IM', '7c3f1e8d-0000-4000-8000-0000000007a3'),
             ('7c3f1e8d-0000-4000-8000-0000000007b0', 'g', '7c3f1e8d-0000-4000-8000-0000000007b1'),
             ('7c3f1e8d-0000-4000-8000-0000000007b0', 'mg', '7c3f1e8d-0000-4000-8000-0000000007b2'))
     AS c(catalogue, code, valeur);
--rollback DELETE FROM referentiel.correspondance_code WHERE systeme_source = 'GESPHARX';
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'pharmacie.medicament';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id = '7c3f1e8d-0000-4000-8000-0000000009b0';
--rollback DELETE FROM referentiel.catalogue WHERE id = '7c3f1e8d-0000-4000-8000-0000000009b0';
--changeset vinafood:referentiel:demo-007-antibiotiques-antibiogramme context:demo
-- VM-05 : catalogue de DÉMONSTRATION des antibiotiques de l'antibiogramme (une valeur par antimicrobien fictif de pharmacie
-- demo-027, de même code), correspondances des codes du SIL fictif SIL-P, désigné pour le rôle microbiologie.antibiotiques. En
-- production, le tenant les crée (gabarit d'amorçage, ADR 0005) ; aucun code Softmic n'est dans le logiciel.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000008a0', 'antibiotique-antibiogramme',
        '{"fr-CA": "Antibiotiques de l''antibiogramme", "en-CA": "Antibiogram antibiotics"}');
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, v.id::uuid, '7c3f1e8d-0000-4000-8000-0000000008a0'::uuid, v.code,
       v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES ('7c3f1e8d-0000-4000-8000-0000000008a1', 'PIP-TAZO', '{"fr-CA": "Pipéracilline-tazobactam", "en-CA": "Piperacillin-tazobactam"}', 1),
             ('7c3f1e8d-0000-4000-8000-0000000008a2', 'VANCO', '{"fr-CA": "Vancomycine", "en-CA": "Vancomycin"}', 2),
             ('7c3f1e8d-0000-4000-8000-0000000008a3', 'MERO', '{"fr-CA": "Méropénem", "en-CA": "Meropenem"}', 3),
             ('7c3f1e8d-0000-4000-8000-0000000008a4', 'CEFTRI', '{"fr-CA": "Ceftriaxone", "en-CA": "Ceftriaxone"}', 4))
     AS v(id, code, libelles, ordre);
INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id, effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('vm05' || c.source)::uuid, '7c3f1e8d-0000-4000-8000-0000000008a0'::uuid,
       'SIL-P', c.source, c.valeur::uuid, DATE '2020-01-01'
FROM (VALUES ('PTZ', '7c3f1e8d-0000-4000-8000-0000000008a1'), ('VAN', '7c3f1e8d-0000-4000-8000-0000000008a2'),
             ('MEM', '7c3f1e8d-0000-4000-8000-0000000008a3'), ('CRO', '7c3f1e8d-0000-4000-8000-0000000008a4')) AS c(source, valeur);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'microbiologie.antibiotiques', '7c3f1e8d-0000-4000-8000-0000000008a0');
--rollback DELETE FROM referentiel.designation_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND role = 'microbiologie.antibiotiques' AND catalogue_id = '7c3f1e8d-0000-4000-8000-0000000008a0';
--rollback DELETE FROM referentiel.correspondance_code WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND catalogue_id = '7c3f1e8d-0000-4000-8000-0000000008a0';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND catalogue_id = '7c3f1e8d-0000-4000-8000-0000000008a0';
--rollback DELETE FROM referentiel.catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '7c3f1e8d-0000-4000-8000-0000000008a0';

--changeset vinafood:referentiel:demo-009-organismes-specimens context:demo
-- VM-14 : catalogues de DÉMONSTRATION des organismes et des types de spécimen du laboratoire (désignés par laboratoire demo-001),
-- pour que l'antibiogramme cumulé de démonstration porte des libellés ; « Écouvillon rectal (dépistage) » illustre le paramètre
-- des spécimens de dépistage. En production, le tenant les crée (gabarit d'amorçage, ADR 0005).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000009a0', 'organisme-laboratoire',
        '{"fr-CA": "Organismes du laboratoire", "en-CA": "Laboratory organisms"}'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000009c0', 'type-specimen',
        '{"fr-CA": "Types de spécimen", "en-CA": "Specimen types"}');
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, v.id::uuid, v.catalogue::uuid, v.code, v.libelles::jsonb, v.ordre,
       DATE '2020-01-01'
FROM (VALUES ('7c3f1e8d-0000-4000-8000-000000000901', '7c3f1e8d-0000-4000-8000-0000000009a0', 'ECOLI',
              '{"fr-CA": "Escherichia coli", "en-CA": "Escherichia coli"}', 1),
             ('7c3f1e8d-0000-4000-8000-000000000902', '7c3f1e8d-0000-4000-8000-0000000009a0', 'SAUR',
              '{"fr-CA": "Staphylococcus aureus", "en-CA": "Staphylococcus aureus"}', 2),
             ('7c3f1e8d-0000-4000-8000-000000000911', '7c3f1e8d-0000-4000-8000-0000000009c0', 'URINE',
              '{"fr-CA": "Urine", "en-CA": "Urine"}', 1),
             ('7c3f1e8d-0000-4000-8000-000000000912', '7c3f1e8d-0000-4000-8000-0000000009c0', 'HEMOC',
              '{"fr-CA": "Hémoculture", "en-CA": "Blood culture"}', 2),
             ('7c3f1e8d-0000-4000-8000-000000000913', '7c3f1e8d-0000-4000-8000-0000000009c0', 'ECOUV-R',
              '{"fr-CA": "Écouvillon rectal (dépistage)", "en-CA": "Rectal swab (screening)"}', 3))
     AS v(id, catalogue, code, libelles, ordre);
--rollback DELETE FROM referentiel.valeur_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND catalogue_id IN ('7c3f1e8d-0000-4000-8000-0000000009a0', '7c3f1e8d-0000-4000-8000-0000000009c0');
--rollback DELETE FROM referentiel.catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id IN ('7c3f1e8d-0000-4000-8000-0000000009a0', '7c3f1e8d-0000-4000-8000-0000000009c0');
