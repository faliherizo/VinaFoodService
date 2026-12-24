--liquibase formatted sql

--changeset vinafood:traiteur:demo-vf85-resident-donneur-ordre context:demo
-- Démonstration VF-85 (données FICTIVES, ADR 0201) : la résidente fictive, inscrite par demo-001 après la reprise des appartenances
-- d'identite, est rattachée explicitement au donneur d'ordre ; sans appartenance en vigueur, elle n'aurait aucune permission. Sur une
-- base où elle existait déjà avant la reprise, elle a reçu sa période par la reprise : rien n'est ajouté (une seule période en cours).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO identite.appartenance_organisation (locataire_id, id, utilisateur_id, donneur_ordre, partenaire_id, debut)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'appartenance-resident')::uuid,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'resident-demo')::uuid, true, NULL, DATE '2026-01-01'
WHERE NOT EXISTS (SELECT 1 FROM identite.appartenance_organisation
                  WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0'
                    AND utilisateur_id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'resident-demo')::uuid);
--rollback DELETE FROM identite.appartenance_organisation WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'appartenance-resident')::uuid;
