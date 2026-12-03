--liquibase formatted sql

--changeset vinafood:organisation:demo-001-installations context:demo
-- Structure de DÉMONSTRATION du tenant fictif « demo » (profil local) ; modifiable par son administrateur.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000b1', 'DEMO-H1', 'Hôpital de démonstration', DATE '2020-01-01'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000b2', 'DEMO-C1', 'Centre d''hébergement de démonstration', DATE '2020-01-01');
INSERT INTO organisation.unite (locataire_id, id, installation_id, code, nom)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000c1', '6b2e0d7c-0000-4000-8000-0000000000b1', 'MED-4E', 'Médecine 4e est');
--rollback DELETE FROM organisation.unite WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM organisation.installation WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:organisation:demo-002-types-installation context:demo
-- Types des installations de démonstration : valeurs du catalogue « type-installation » du jeu de démonstration (MT-04).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
UPDATE organisation.installation SET type_installation_id = '7c3f1e8d-0000-4000-8000-000000000d01'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-0000000000b1';
UPDATE organisation.installation SET type_installation_id = '7c3f1e8d-0000-4000-8000-000000000d02'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-0000000000b2';
--rollback UPDATE organisation.installation SET type_installation_id = NULL WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:organisation:demo-003-parametres context:demo
-- Le tenant de démonstration désigne son catalogue « Types d'installation » (donnée du tenant, pas un nom figé).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO organisation.parametre_organisation (locataire_id, catalogue_types_installation_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e8d-0000-4000-8000-0000000000c1');
--rollback DELETE FROM organisation.parametre_organisation WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
