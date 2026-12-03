--liquibase formatted sql

--changeset vinafood:locataire:volume-001-tenants context:volume
-- Tenants FICTIFS du jeu « volume » (mesure de performance seulement).
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO locataire.locataire (locataire_id, code, nom, langues_actives, fuseau_horaire, administrateur_initial)
SELECT l.id::uuid, 'volume-' || l.rang, 'Tenant de mesure ' || l.rang, 'fr-CA', 'America/Toronto', 'perf'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0', 0), ('0f3c2b1a-0000-4000-8000-0000000001f1', 1),
             ('0f3c2b1a-0000-4000-8000-0000000001f2', 2)) AS l(id, rang);
--rollback DELETE FROM locataire.locataire WHERE code LIKE 'volume-%';
