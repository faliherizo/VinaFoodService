--liquibase formatted sql

--changeset vinafood:locataire:demo-001-tenants context:demo
-- Tenants FICTIFS de démonstration (profil local) : le tenant de démonstration et son voisin des tests E2E d'isolation.
SELECT set_config('app.portee', 'plateforme', true);
INSERT INTO locataire.locataire (locataire_id, code, nom, langues_actives, fuseau_horaire, administrateur_initial)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'demo', 'Organisation de démonstration', 'fr-CA,en-CA', 'America/Toronto',
        'developpeur-local'),
       ('0f3c2b1a-0000-4000-8000-00000000e2e9', 'demo-voisin', 'Organisation voisine (isolation)', 'fr-CA',
        'America/Toronto', 'developpeur-local');
--rollback DELETE FROM locataire.locataire WHERE code IN ('demo', 'demo-voisin');

--changeset vinafood:locataire:demo-002-microbiologie-active context:demo
-- VM-05 : la microbiologie est activée pour les tenants fictifs de démonstration et d'e2e (consultation des antibiogrammes).
SELECT set_config('app.portee', 'plateforme', true);
UPDATE locataire.locataire SET modules_inactifs = array_remove(modules_inactifs, 'microbiologie')
WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback SELECT set_config('app.portee', 'plateforme', true);
--rollback UPDATE locataire.locataire SET modules_inactifs = array_append(modules_inactifs, 'microbiologie') WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
