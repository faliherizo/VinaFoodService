--liquibase formatted sql
-- VF-01b : organisations partenaires (prestataires, fournisseurs) et affectations des prestataires aux sites (ADR 0101).

--changeset vinafood:organisation:007-partenaires-affectations
CREATE TABLE organisation.partenaire (
    locataire_id   UUID         NOT NULL,
    id             UUID         NOT NULL,
    nature         VARCHAR(20)  NOT NULL,
    code           VARCHAR(30)  NOT NULL,
    nom            VARCHAR(150) NOT NULL,
    numero_externe VARCHAR(50),
    cree_le        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT partenaire_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT partenaire_code_uk UNIQUE (locataire_id, code),
    -- Valeurs du domaine (NaturePartenaire) : elles déterminent la portée d'accès, ce ne sont pas des données du tenant.
    CONSTRAINT partenaire_nature_ck CHECK (nature IN ('PRESTATAIRE', 'FOURNISSEUR'))
);
CREATE TABLE organisation.affectation_site (
    locataire_id    UUID        NOT NULL,
    id              UUID        NOT NULL,
    partenaire_id   UUID        NOT NULL,
    installation_id UUID        NOT NULL,
    debut           DATE        NOT NULL,
    fin             DATE,
    cree_le         TIMESTAMPTZ NOT NULL DEFAULT now(),
    modifie_le      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT affectation_site_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT affectation_site_partenaire_fk FOREIGN KEY (locataire_id, partenaire_id)
        REFERENCES organisation.partenaire (locataire_id, id),
    CONSTRAINT affectation_site_installation_fk FOREIGN KEY (locataire_id, installation_id)
        REFERENCES organisation.installation (locataire_id, id),
    CONSTRAINT affectation_site_periode_ck CHECK (fin IS NULL OR fin > debut)
);
CREATE INDEX affectation_site_partenaire_ix ON organisation.affectation_site (locataire_id, partenaire_id, installation_id);
CREATE INDEX affectation_site_installation_ix ON organisation.affectation_site (locataire_id, installation_id);
ALTER TABLE organisation.partenaire ENABLE ROW LEVEL SECURITY;
ALTER TABLE organisation.partenaire FORCE ROW LEVEL SECURITY;
ALTER TABLE organisation.affectation_site ENABLE ROW LEVEL SECURITY;
ALTER TABLE organisation.affectation_site FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON organisation.partenaire
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
CREATE POLICY isolation_locataire ON organisation.affectation_site
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON organisation.partenaire TO ${role_application};
GRANT SELECT, INSERT ON organisation.affectation_site TO ${role_application};
GRANT UPDATE (fin, modifie_le) ON organisation.affectation_site TO ${role_application};
--rollback DROP TABLE organisation.affectation_site;
--rollback DROP TABLE organisation.partenaire;

--changeset vinafood:organisation:demo-005-partenaires context:demo
-- Démonstration VF-01b : un prestataire affecté au camp depuis l'ouverture, un fournisseur de denrées.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom, numero_externe)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000e1', 'PRESTATAIRE', 'CUISINE-BOREALE',
        'Cuisine boréale (démonstration)', NULL),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000e2', 'FOURNISSEUR', 'DISTRIBUTION-NORD',
        'Distribution Nord (démonstration)', 'F-0042');
INSERT INTO organisation.affectation_site (locataire_id, id, partenaire_id, installation_id, debut)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000f1', '6b2e0d7c-0000-4000-8000-0000000000e1',
        '6b2e0d7c-0000-4000-8000-0000000000b1', DATE '2020-01-01');
--rollback DELETE FROM organisation.affectation_site WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM organisation.partenaire WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:organisation:volume-004-partenaires context:volume
-- Jeu « volume » VF-01b : 3 prestataires et 5 fournisseurs par tenant de mesure ; chaque site est desservi par un prestataire.
INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom)
SELECT l.locataire::uuid, md5(l.locataire || 'P' || n)::uuid, CASE WHEN n <= 3 THEN 'PRESTATAIRE' ELSE 'FOURNISSEUR' END,
       'PART-' || n, 'Partenaire ' || n
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 8) AS n;
INSERT INTO organisation.affectation_site (locataire_id, id, partenaire_id, installation_id, debut)
SELECT i.locataire_id, gen_random_uuid(), md5(i.locataire_id::text || 'P' || (1 + right(i.code, 2)::int % 3))::uuid, i.id, DATE '2020-01-01'
FROM organisation.installation i
WHERE i.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM organisation.affectation_site WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM organisation.partenaire WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
