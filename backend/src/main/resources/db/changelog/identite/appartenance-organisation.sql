--liquibase formatted sql
-- VF-01c : un utilisateur travaille pour une organisation partenaire du tenant ; sa portée en découle (ADR 0101).

--changeset vinafood:identite:vf01c-appartenance-organisation
-- Le partenaire appartient au module organisation : aucune clé étrangère entre modules, il est vérifié par le port publié.
CREATE TABLE identite.appartenance_organisation (
    locataire_id   UUID        NOT NULL,
    utilisateur_id UUID        NOT NULL,
    partenaire_id  UUID        NOT NULL,
    modifie_le     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT appartenance_organisation_pk PRIMARY KEY (locataire_id, utilisateur_id),
    CONSTRAINT appartenance_organisation_utilisateur_fk FOREIGN KEY (locataire_id, utilisateur_id)
        REFERENCES identite.utilisateur (locataire_id, id)
);
ALTER TABLE identite.appartenance_organisation ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.appartenance_organisation FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.appartenance_organisation
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, DELETE ON identite.appartenance_organisation TO ${role_application};
GRANT UPDATE (partenaire_id, modifie_le) ON identite.appartenance_organisation TO ${role_application};
--rollback DROP TABLE identite.appartenance_organisation;

--changeset vinafood:identite:demo-vf01c-appartenance context:demo
-- Démonstration VF-01c : une cheffe du prestataire CUISINE-BOREALE (affecté au seul camp) lit la structure ; elle ne voit
-- que le camp, alors que son rôle vaut pour tout le tenant.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO identite.role (locataire_id, id, code, nom)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid,
        'chef-cuisine', 'Chef de cuisine (fictif)');
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid,
        'organisation.lire');
INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'cheffe-boreale')::uuid,
        'cheffe-boreale', 'Cheffe boréale (fictive)', true);
INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'attribution-cheffe')::uuid,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'cheffe-boreale')::uuid,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid);
INSERT INTO identite.appartenance_organisation (locataire_id, utilisateur_id, partenaire_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'cheffe-boreale')::uuid,
        '6b2e0d7c-0000-4000-8000-0000000000e1');
--rollback DELETE FROM identite.appartenance_organisation WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM identite.attribution WHERE id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'attribution-cheffe')::uuid;
--rollback DELETE FROM identite.utilisateur WHERE id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'cheffe-boreale')::uuid;
--rollback DELETE FROM identite.permission_role WHERE role_id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid;
--rollback DELETE FROM identite.role WHERE id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid;
