-- Jeu de référence de VM-07 (docs/stories/VM-07.md §9), calculé à la main : chargé par le propriétaire dans un tenant neuf,
-- {{tenant}} remplacé par l'essai, identifiants déterministes md5(tenant || nom). Amorçage en portée « plateforme » : une DDD
-- datée du passé n'est insérable qu'ainsi (ADR 0041).
SELECT set_config('app.portee', 'plateforme', false);

INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du)
VALUES ('{{tenant}}', md5('{{tenant}}' || 'H1')::uuid, 'H1', 'Hôpital de référence', DATE '2020-01-01');
INSERT INTO organisation.unite (locataire_id, id, installation_id, code, nom)
VALUES ('{{tenant}}', md5('{{tenant}}' || 'A')::uuid, md5('{{tenant}}' || 'H1')::uuid, 'A', 'Unité A'),
       ('{{tenant}}', md5('{{tenant}}' || 'B')::uuid, md5('{{tenant}}' || 'H1')::uuid, 'B', 'Unité B');

INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite)
SELECT '{{tenant}}', md5('{{tenant}}' || p)::uuid, p, 'Référence', lower(p), DATE '1960-01-01', 'CONFIRMEE'
FROM unnest(ARRAY['P1', 'P2', 'P3', 'P4']) AS p;

INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le, sorti_le)
VALUES ('{{tenant}}', md5('{{tenant}}' || 'S1')::uuid, md5('{{tenant}}' || 'P1')::uuid, md5('{{tenant}}' || 'H1')::uuid, 'V-S1',
        TIMESTAMP '2026-06-29 10:00', TIMESTAMP '2026-07-08 11:00'),
       ('{{tenant}}', md5('{{tenant}}' || 'S2')::uuid, md5('{{tenant}}' || 'P2')::uuid, md5('{{tenant}}' || 'H1')::uuid, 'V-S2',
        TIMESTAMP '2026-07-02 08:00', NULL),
       ('{{tenant}}', md5('{{tenant}}' || 'S3')::uuid, md5('{{tenant}}' || 'P3')::uuid, md5('{{tenant}}' || 'H1')::uuid, 'V-S3',
        TIMESTAMP '2026-07-05 20:00', TIMESTAMP '2026-07-12 10:00');
INSERT INTO parcours.mouvement (locataire_id, sejour_id, rang, unite_id, debut, nature)
VALUES ('{{tenant}}', md5('{{tenant}}' || 'S1')::uuid, 1, md5('{{tenant}}' || 'A')::uuid, TIMESTAMP '2026-06-29 10:00', 'ADMISSION'),
       ('{{tenant}}', md5('{{tenant}}' || 'S1')::uuid, 2, md5('{{tenant}}' || 'B')::uuid, TIMESTAMP '2026-07-04 14:00', 'TRANSFERT'),
       ('{{tenant}}', md5('{{tenant}}' || 'S1')::uuid, 3, md5('{{tenant}}' || 'B')::uuid, TIMESTAMP '2026-07-08 11:00', 'SORTIE'),
       ('{{tenant}}', md5('{{tenant}}' || 'S2')::uuid, 1, md5('{{tenant}}' || 'B')::uuid, TIMESTAMP '2026-07-02 08:00', 'ADMISSION'),
       ('{{tenant}}', md5('{{tenant}}' || 'S3')::uuid, 1, md5('{{tenant}}' || 'A')::uuid, TIMESTAMP '2026-07-05 20:00', 'ADMISSION'),
       ('{{tenant}}', md5('{{tenant}}' || 'S3')::uuid, 2, md5('{{tenant}}' || 'A')::uuid, TIMESTAMP '2026-07-12 10:00', 'SORTIE');

INSERT INTO pharmacie.antimicrobien (locataire_id, id, code, libelle_fr, libelle_en, abreviation, code_atc)
VALUES ('{{tenant}}', md5('{{tenant}}' || 'PIP-TAZO')::uuid, 'PIP-TAZO', 'Pipéracilline-tazobactam', 'Piperacillin-tazobactam',
        'P/T', 'J01CR05'),
       ('{{tenant}}', md5('{{tenant}}' || 'VANCO')::uuid, 'VANCO', 'Vancomycine', 'Vancomycin', 'VAN', 'J01XA01'),
       ('{{tenant}}', md5('{{tenant}}' || 'AMOX')::uuid, 'AMOX', 'Amoxicilline', 'Amoxicillin', 'AMX', 'J01CA04'),
       ('{{tenant}}', md5('{{tenant}}' || 'CEFTRI')::uuid, 'CEFTRI', 'Ceftriaxone', 'Ceftriaxone', 'CRO', 'J01DD04'),
       ('{{tenant}}', md5('{{tenant}}' || 'FOSFO')::uuid, 'FOSFO', 'Fosfomycine', 'Fosfomycin', 'FOS', 'J01XX01');
INSERT INTO pharmacie.ddd_reference (locataire_id, antimicrobien_id, voie, effet_du, quantite, unite)
VALUES ('{{tenant}}', md5('{{tenant}}' || 'PIP-TAZO')::uuid, 'IV', DATE '2020-01-01', 14, 'G'),
       ('{{tenant}}', md5('{{tenant}}' || 'VANCO')::uuid, 'IV', DATE '2020-01-01', 2, 'G'),
       ('{{tenant}}', md5('{{tenant}}' || 'AMOX')::uuid, 'PO', DATE '2020-01-01', 1, 'G'),
       ('{{tenant}}', md5('{{tenant}}' || 'AMOX')::uuid, 'PO', DATE '2026-07-06', 1.5, 'G'),
       ('{{tenant}}', md5('{{tenant}}' || 'AMOX')::uuid, 'IV', DATE '2020-01-01', 3, 'G'),
       ('{{tenant}}', md5('{{tenant}}' || 'CEFTRI')::uuid, 'IV', DATE '2020-01-01', 2, 'G');

INSERT INTO consommation.conversion_unite (locataire_id, id, unite_source, unite_cible, facteur, definie_le)
VALUES ('{{tenant}}', md5('{{tenant}}' || 'MG-G')::uuid, 'MG', 'G', 0.001, TIMESTAMPTZ '2026-06-01 00:00:00+00');

-- Administrations reçues (ajouts) : #, usager, séjour transmis (P1 seulement), instant, molécule, quantité, unité, voie.
INSERT INTO pharmacie.administration (locataire_id, id, patient_id, sejour_id, connecteur, systeme_source, identifiant_source,
                                      controle, action, cloture_id, antimicrobien_id, antimicrobien_code, quantite, unite, voie,
                                      administree_le, jour, recue_le)
SELECT '{{tenant}}', md5('{{tenant}}' || 'ADM' || n)::uuid, md5('{{tenant}}' || usager)::uuid,
       CASE WHEN usager = 'P1' THEN md5('{{tenant}}' || 'S1')::uuid END, 'GX-REFERENCE', 'GESPHARX', 'REF-' || n, 'REF-' || n,
       'AJOUT', NULL, md5('{{tenant}}' || molecule)::uuid, molecule, quantite, unite, voie, instant, instant::date,
       instant + INTERVAL '1 hour'
FROM (VALUES (1, 'P1', TIMESTAMP '2026-07-01 08:00', 'PIP-TAZO', 4, 'G', 'IV'),
             (2, 'P1', TIMESTAMP '2026-07-01 16:00', 'PIP-TAZO', 4, 'G', 'IV'),
             (3, 'P1', TIMESTAMP '2026-07-02 08:00', 'PIP-TAZO', 4, 'G', 'IV'),
             (4, 'P1', TIMESTAMP '2026-07-04 09:00', 'VANCO', 1000, 'MG', 'IV'),
             (5, 'P1', TIMESTAMP '2026-07-04 21:00', 'VANCO', 1000, 'MG', 'IV'),
             (6, 'P1', TIMESTAMP '2026-07-05 09:00', 'VANCO', 1000, 'MG', 'IV'),
             (7, 'P1', TIMESTAMP '2026-07-06 09:00', 'AMOX', 500, 'MG', 'PO'),
             (8, 'P2', TIMESTAMP '2026-07-03 10:00', 'AMOX', 1, 'G', 'PO'),
             (9, 'P2', TIMESTAMP '2026-07-03 22:00', 'AMOX', 1, 'G', 'PO'),
             (10, 'P2', TIMESTAMP '2026-07-06 10:00', 'AMOX', 1, 'G', 'PO'),
             (11, 'P2', TIMESTAMP '2026-07-07 10:00', 'AMOX', 1.5, 'G', 'PO'),
             (12, 'P2', TIMESTAMP '2026-07-07 10:00', 'FOSFO', 4, 'G', 'IV'),
             (13, 'P2', TIMESTAMP '2026-07-08 09:00', 'PIP-TAZO', 4, 'G', 'IV'),
             (14, 'P2', TIMESTAMP '2026-07-08 17:00', 'PIP-TAZO', 100, 'ML', 'IV'),
             (15, 'P3', TIMESTAMP '2026-07-06 08:00', 'CEFTRI', 2, 'G', 'IV'),
             (16, 'P3', TIMESTAMP '2026-07-07 08:00', 'CEFTRI', 2, 'G', 'IV'),
             (17, 'P3', TIMESTAMP '2026-07-09 08:00', 'AMOX', 1, 'G', 'IV'),
             (18, 'P3', TIMESTAMP '2026-07-10 08:00', 'CEFTRI', 2, 'G', 'IV'),
             (19, 'P3', TIMESTAMP '2026-07-11 08:00', 'CEFTRI', 2, 'G', 'IV'),
             (20, 'P4', TIMESTAMP '2026-07-03 12:00', 'CEFTRI', 1, 'G', 'IV'))
     AS a (n, usager, instant, molecule, quantite, unite, voie);

-- #6 remplacée par 1 250 mg (RXA-21 U), #18 annulée (RXA-21 D) : lignes en ajout seul qui clôturent (ADR 0042).
INSERT INTO pharmacie.administration (locataire_id, id, patient_id, sejour_id, connecteur, systeme_source, identifiant_source,
                                      controle, action, cloture_id, antimicrobien_id, antimicrobien_code, quantite, unite, voie,
                                      administree_le, jour, recue_le)
SELECT locataire_id, md5(id::text || 'CORR')::uuid, patient_id, sejour_id, connecteur, systeme_source, identifiant_source,
       controle || '-C', CASE WHEN identifiant_source = 'REF-6' THEN 'REMPLACEMENT' ELSE 'ANNULATION' END, id, antimicrobien_id,
       antimicrobien_code, CASE WHEN identifiant_source = 'REF-6' THEN 1250 ELSE quantite END, unite, voie, administree_le, jour,
       recue_le + INTERVAL '2 hours'
FROM pharmacie.administration
WHERE locataire_id = '{{tenant}}' AND identifiant_source IN ('REF-6', 'REF-18');
