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
