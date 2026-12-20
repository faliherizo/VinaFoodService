--liquibase formatted sql

--changeset vinafood:configuration:demo-002-complement-aide-recettes context:demo
-- VF-54 : le complément d'aide fictif du socle visait l'écran « cas » d'un registre de santé, absent de VinaFoodService, avec une
-- consigne de santé. Il est remplacé par une consigne locale du bottin de recettes (données fictives). Une consigne que le tenant
-- aurait déjà posée sur le bottin est gardée (ON CONFLICT).
DELETE FROM configuration.complement_aide WHERE cle_ecran = 'cas'
    AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
INSERT INTO configuration.complement_aide (locataire_id, cle_ecran, blocs)
SELECT t.id::uuid, 'recettes', '{"fr-CA": [{"type": "PARAGRAPHE", "texte": "Joindre la diététiste au poste 1234 avant d''activer une recette destinée à un menu adapté."}, {"type": "LIEN", "libelle": "Guide des menus adaptés de l''organisation", "adresse": "/aide"}], "en-CA": [{"type": "PARAGRAPHE", "texte": "Call the dietitian at extension 1234 before activating a recipe meant for an adapted menu."}]}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
ON CONFLICT (locataire_id, cle_ecran) DO NOTHING;
--rollback DELETE FROM configuration.complement_aide WHERE cle_ecran = 'recettes' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
