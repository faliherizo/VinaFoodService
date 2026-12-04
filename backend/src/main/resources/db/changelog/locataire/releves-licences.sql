--liquibase formatted sql

--changeset vinafood:locataire:vf32-releves-licences
-- ENF-16 (VF-32, ADR 0114) : relevé quotidien des licences du tenant, en ajout seul. Schéma locataire : hors du périmètre de la
-- destruction (detruire_tenant) et de l'export de portabilité, le relevé survit au contrat (rétention d'au moins 10 ans). La RLS
-- ne reconnaît que le tenant courant : la console de la plateforme lit un tenant désigné dans sa portée, jamais en portée
-- plateforme (ADR 0011). Le rôle applicatif ne peut ni modifier ni supprimer un relevé.
CREATE TABLE locataire.releve_licences (
    locataire_id        UUID        NOT NULL,
    jour                DATE        NOT NULL,
    utilisateurs_actifs BIGINT      NOT NULL,
    sites_actifs        BIGINT      NOT NULL,
    releve_le           TIMESTAMPTZ NOT NULL,
    CONSTRAINT releve_licences_pk PRIMARY KEY (locataire_id, jour),
    CONSTRAINT releve_licences_locataire_fk FOREIGN KEY (locataire_id) REFERENCES locataire.locataire (locataire_id),
    CONSTRAINT releve_licences_decomptes_ck CHECK (utilisateurs_actifs >= 0 AND sites_actifs >= 0)
);
ALTER TABLE locataire.releve_licences ENABLE ROW LEVEL SECURITY;
ALTER TABLE locataire.releve_licences FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON locataire.releve_licences
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON locataire.releve_licences TO ${role_application};
--rollback REVOKE ALL ON locataire.releve_licences FROM ${role_application};
--rollback DROP TABLE locataire.releve_licences;

--changeset vinafood:locataire:demo-vf32-releves context:demo
-- Relevés FICTIFS du tenant « demo » : les sept jours précédant la migration, pour que l'écran « Licences et utilisation » ait un
-- historique dès la première connexion. La tâche planifiée ajoute ensuite le relevé de chaque jour (un seul par jour).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO locataire.releve_licences (locataire_id, jour, utilisateurs_actifs, sites_actifs, releve_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0', CURRENT_DATE - n, 4 + (n % 3), 2,
       (CURRENT_DATE - n)::timestamp AT TIME ZONE 'America/Toronto' + INTERVAL '5 minutes'
FROM generate_series(1, 7) AS n
ON CONFLICT (locataire_id, jour) DO NOTHING;
--rollback SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
--rollback DELETE FROM locataire.releve_licences WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:locataire:volume-vf32-releves context:volume
-- Jeu « volume » : 365 relevés par tenant de mesure (lecture paginée de l'historique, plan JMeter vf32), tenant par tenant (RLS).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-0000000001f0', true);
INSERT INTO locataire.releve_licences (locataire_id, jour, utilisateurs_actifs, sites_actifs, releve_le)
SELECT '0f3c2b1a-0000-4000-8000-0000000001f0', CURRENT_DATE - n, 40 + (n % 17), 5 + (n % 4),
       (CURRENT_DATE - n)::timestamp AT TIME ZONE 'America/Toronto' + INTERVAL '5 minutes'
FROM generate_series(1, 365) AS n
ON CONFLICT (locataire_id, jour) DO NOTHING;
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-0000000001f1', true);
INSERT INTO locataire.releve_licences (locataire_id, jour, utilisateurs_actifs, sites_actifs, releve_le)
SELECT '0f3c2b1a-0000-4000-8000-0000000001f1', CURRENT_DATE - n, 40 + (n % 17), 5 + (n % 4),
       (CURRENT_DATE - n)::timestamp AT TIME ZONE 'America/Toronto' + INTERVAL '5 minutes'
FROM generate_series(1, 365) AS n
ON CONFLICT (locataire_id, jour) DO NOTHING;
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-0000000001f2', true);
INSERT INTO locataire.releve_licences (locataire_id, jour, utilisateurs_actifs, sites_actifs, releve_le)
SELECT '0f3c2b1a-0000-4000-8000-0000000001f2', CURRENT_DATE - n, 40 + (n % 17), 5 + (n % 4),
       (CURRENT_DATE - n)::timestamp AT TIME ZONE 'America/Toronto' + INTERVAL '5 minutes'
FROM generate_series(1, 365) AS n
ON CONFLICT (locataire_id, jour) DO NOTHING;
--rollback SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-0000000001f0', true);
--rollback DELETE FROM locataire.releve_licences WHERE locataire_id = '0f3c2b1a-0000-4000-8000-0000000001f0';
--rollback SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-0000000001f1', true);
--rollback DELETE FROM locataire.releve_licences WHERE locataire_id = '0f3c2b1a-0000-4000-8000-0000000001f1';
--rollback SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-0000000001f2', true);
--rollback DELETE FROM locataire.releve_licences WHERE locataire_id = '0f3c2b1a-0000-4000-8000-0000000001f2';
