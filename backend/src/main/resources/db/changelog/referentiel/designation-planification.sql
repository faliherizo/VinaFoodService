--liquibase formatted sql

--changeset vinafood:referentiel:demo-vf07-designation-journees-thematiques context:demo
-- Démonstration VF-07b (données FICTIVES) : le tenant fictif désigne son catalogue « Journées thématiques » (gabarit VF-00b)
-- pour le rôle menu.journees-thematiques.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'menu.journees-thematiques',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'journee-thematique')::uuid);
--rollback DELETE FROM referentiel.designation_catalogue WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND role = 'menu.journees-thematiques';
