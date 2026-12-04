--liquibase formatted sql
-- VF-01a. Ce fichier est inclus APRÈS demo.sql et volume.sql : leurs changesets publiés (demo-001 à 003, volume-001 et 002)
-- écrivent dans l'ancienne table « unite » et ne sont jamais modifiés (ADR 0008). Le schéma évolue ensuite, puis les jeux de
-- démonstration et de mesure sont complétés par de nouveaux changesets.

--changeset vinafood:organisation:006-regions-lieux-stockage
-- VF-01a : régions du tenant ; fuseau horaire, capacité et région des sites ; l'unité de soins héritée devient le lieu de
-- stockage, typé par une valeur du catalogue que le tenant désigne (référence logique vers referentiel, sans clé étrangère).
CREATE TABLE organisation.region (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    code         VARCHAR(30)  NOT NULL,
    nom          VARCHAR(150) NOT NULL,
    cree_le      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT region_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT region_code_uk UNIQUE (locataire_id, code)
);
ALTER TABLE organisation.region ENABLE ROW LEVEL SECURITY;
ALTER TABLE organisation.region FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON organisation.region
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON organisation.region TO ${role_application};
-- Les sites existants reçoivent le fuseau du Québec ; ensuite l'application fournit toujours le fuseau (aucune valeur par défaut).
ALTER TABLE organisation.installation
    ADD COLUMN region_id UUID,
    ADD COLUMN fuseau    VARCHAR(64) NOT NULL DEFAULT 'America/Toronto',
    ADD COLUMN capacite  INTEGER,
    ADD CONSTRAINT installation_region_fk FOREIGN KEY (locataire_id, region_id) REFERENCES organisation.region (locataire_id, id),
    ADD CONSTRAINT installation_capacite_ck CHECK (capacite IS NULL OR capacite BETWEEN 1 AND 100000);
ALTER TABLE organisation.installation ALTER COLUMN fuseau DROP DEFAULT;
ALTER TABLE organisation.unite RENAME TO lieu_stockage;
ALTER TABLE organisation.lieu_stockage RENAME CONSTRAINT unite_pk TO lieu_stockage_pk;
ALTER TABLE organisation.lieu_stockage RENAME CONSTRAINT unite_code_uk TO lieu_stockage_code_uk;
ALTER TABLE organisation.lieu_stockage RENAME CONSTRAINT unite_installation_fk TO lieu_stockage_installation_fk;
ALTER TABLE organisation.lieu_stockage ADD COLUMN type_lieu_id UUID;
ALTER TABLE organisation.parametre_organisation ADD COLUMN catalogue_types_lieu_id UUID;
--rollback ALTER TABLE organisation.parametre_organisation DROP COLUMN catalogue_types_lieu_id;
--rollback ALTER TABLE organisation.lieu_stockage DROP COLUMN type_lieu_id;
--rollback ALTER TABLE organisation.lieu_stockage RENAME CONSTRAINT lieu_stockage_installation_fk TO unite_installation_fk;
--rollback ALTER TABLE organisation.lieu_stockage RENAME CONSTRAINT lieu_stockage_code_uk TO unite_code_uk;
--rollback ALTER TABLE organisation.lieu_stockage RENAME CONSTRAINT lieu_stockage_pk TO unite_pk;
--rollback ALTER TABLE organisation.lieu_stockage RENAME TO unite;
--rollback ALTER TABLE organisation.installation DROP CONSTRAINT installation_capacite_ck, DROP CONSTRAINT installation_region_fk, DROP COLUMN capacite, DROP COLUMN fuseau, DROP COLUMN region_id;
--rollback DROP TABLE organisation.region;

--changeset vinafood:organisation:demo-004-structure-sites context:demo
-- Démonstration VF-01a : une région ; le camp y est rattaché avec sa capacité ; ses lieux de stockage sont typés par le gabarit
-- (VF-00b, referentiel/demo-gabarit.sql) ; le tenant désigne aussi son catalogue « Types de lieu de stockage ».
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO organisation.region (locataire_id, id, code, nom)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000a1', 'NORD', 'Région Nord');
UPDATE organisation.installation SET region_id = '6b2e0d7c-0000-4000-8000-0000000000a1', capacite = 240
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-0000000000b1';
UPDATE organisation.lieu_stockage SET code = 'RESERVE', nom = 'Réserve sèche',
       type_lieu_id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-lieu-stockage' || '/' || 'SEC')::uuid
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-0000000000c1';
INSERT INTO organisation.lieu_stockage (locataire_id, id, installation_id, code, nom, type_lieu_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000c2', '6b2e0d7c-0000-4000-8000-0000000000b1', 'FROID', 'Chambre froide',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-lieu-stockage' || '/' || 'REFRIGERE')::uuid),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000c3', '6b2e0d7c-0000-4000-8000-0000000000b1', 'CONGEL', 'Congélateur',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-lieu-stockage' || '/' || 'CONGELATEUR')::uuid);
UPDATE organisation.parametre_organisation
SET catalogue_types_lieu_id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-lieu-stockage')::uuid
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback UPDATE organisation.parametre_organisation SET catalogue_types_lieu_id = NULL WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM organisation.lieu_stockage WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id IN ('6b2e0d7c-0000-4000-8000-0000000000c2', '6b2e0d7c-0000-4000-8000-0000000000c3');
--rollback UPDATE organisation.lieu_stockage SET code = 'CUISINE', nom = 'Cuisine du camp', type_lieu_id = NULL WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-0000000000c1';
--rollback UPDATE organisation.installation SET region_id = NULL, capacite = NULL WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM organisation.region WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:organisation:volume-003-regions context:volume
-- Jeu « volume » VF-01a : 4 régions par tenant de mesure ; les 22 sites y sont répartis, avec une capacité de 60 à 270 couverts.
INSERT INTO organisation.region (locataire_id, id, code, nom)
SELECT l.locataire::uuid, md5(l.locataire || 'R' || n)::uuid, 'REG-' || n, 'Région ' || n
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 4) AS n;
UPDATE organisation.installation i
SET region_id = md5(i.locataire_id::text || 'R' || (1 + right(i.code, 2)::int % 4))::uuid, capacite = 50 + 10 * right(i.code, 2)::int
WHERE i.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback UPDATE organisation.installation SET region_id = NULL, capacite = NULL WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM organisation.region WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
