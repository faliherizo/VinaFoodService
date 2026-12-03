--liquibase formatted sql

--changeset vinafood:referentiel:demo-vm08-analyses-suivies context:demo
-- VM-08 : catalogue de DÉMONSTRATION des analyses suivies par la ligne du temps (FSC, CRP, créatinine, dosage), correspondances
-- des codes du SIL fictif SIL-P, désigné pour le rôle laboratoire.analyses-suivies. En production, le tenant les crée (gabarit
-- d'amorçage, ADR 0005, ADR 0049) ; aucun code de SIL n'est dans le logiciel.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e080000-0000-4000-8000-0000000000c0', 'analyse-suivie',
        '{"fr-CA": "Analyses suivies (ligne du temps)", "en-CA": "Monitored tests (timeline)"}');
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, v.id::uuid, '5e080000-0000-4000-8000-0000000000c0'::uuid, v.code,
       v.libelles::jsonb, v.ordre, DATE '2020-01-01'
FROM (VALUES ('5e080000-0000-4000-8000-0000000000c1', 'FSC-LEUCO', '{"fr-CA": "FSC — leucocytes", "en-CA": "CBC — white blood cells"}', 1),
             ('5e080000-0000-4000-8000-0000000000c2', 'CRP', '{"fr-CA": "Protéine C réactive", "en-CA": "C-reactive protein"}', 2),
             ('5e080000-0000-4000-8000-0000000000c3', 'CREAT', '{"fr-CA": "Créatinine", "en-CA": "Creatinine"}', 3),
             ('5e080000-0000-4000-8000-0000000000c4', 'VANCO-RES', '{"fr-CA": "Vancomycine résiduelle", "en-CA": "Vancomycin trough"}', 4))
     AS v(id, code, libelles, ordre);
INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id, effet_du)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('vm08' || c.source)::uuid, '5e080000-0000-4000-8000-0000000000c0'::uuid,
       'SIL-P', c.source, c.valeur::uuid, DATE '2020-01-01'
FROM (VALUES ('LEUCO', '5e080000-0000-4000-8000-0000000000c1'), ('CRP', '5e080000-0000-4000-8000-0000000000c2'),
             ('CREA', '5e080000-0000-4000-8000-0000000000c3'), ('VANR', '5e080000-0000-4000-8000-0000000000c4')) AS c(source, valeur);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'laboratoire.analyses-suivies', '5e080000-0000-4000-8000-0000000000c0');
-- Analyses de culture (classement positif d'une culture, ADR 0049) : hémoculture, code fictif 600-7 du SIL-P en OBR-4.
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e080000-0000-4000-8000-0000000000e0', 'analyse-culture',
        '{"fr-CA": "Analyses de culture", "en-CA": "Culture tests"}');
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5e080000-0000-4000-8000-0000000000e1', '5e080000-0000-4000-8000-0000000000e0',
        'HEMOCULTURE', '{"fr-CA": "Hémoculture", "en-CA": "Blood culture"}', 1, DATE '2020-01-01');
INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id, effet_du)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('vm08-culture-600-7')::uuid, '5e080000-0000-4000-8000-0000000000e0', 'SIL-P',
        '600-7', '5e080000-0000-4000-8000-0000000000e1', DATE '2020-01-01');
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'laboratoire.analyses-culture', '5e080000-0000-4000-8000-0000000000e0');
--rollback DELETE FROM referentiel.designation_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND role IN ('laboratoire.analyses-suivies', 'laboratoire.analyses-culture');
--rollback DELETE FROM referentiel.correspondance_code WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND catalogue_id IN ('5e080000-0000-4000-8000-0000000000c0', '5e080000-0000-4000-8000-0000000000e0');
--rollback DELETE FROM referentiel.valeur_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND catalogue_id IN ('5e080000-0000-4000-8000-0000000000c0', '5e080000-0000-4000-8000-0000000000e0');
--rollback DELETE FROM referentiel.catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id IN ('5e080000-0000-4000-8000-0000000000c0', '5e080000-0000-4000-8000-0000000000e0');
