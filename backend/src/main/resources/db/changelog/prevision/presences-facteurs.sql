--liquibase formatted sql

--changeset vinafood:prevision:002-presences-facteurs-parametres
-- VF-16 (EF-55) : présences réelles par site, jour et type de repas (une saisie corrige la précédente), facteurs déclarés
-- (travaux, événements hors norme) et paramètres de prévision du tenant, versionnés (ADR 0040, 0104). Le site et les types sont
-- des références logiques vers organisation et referentiel, sans clé étrangère entre modules.
CREATE TABLE prevision.presence_reelle (
    locataire_id  UUID         NOT NULL,
    id            UUID         NOT NULL,
    site_id       UUID         NOT NULL,
    jour          DATE         NOT NULL,
    type_repas_id UUID         NOT NULL,
    nombre        INTEGER      NOT NULL,
    saisie_par    VARCHAR(200) NOT NULL,
    saisie_le     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT presence_reelle_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT presence_reelle_repas_uk UNIQUE (locataire_id, site_id, jour, type_repas_id),
    CONSTRAINT presence_reelle_nombre_ck CHECK (nombre BETWEEN 0 AND 100000)
);
CREATE TABLE prevision.facteur (
    locataire_id      UUID         NOT NULL,
    id                UUID         NOT NULL,
    site_id           UUID         NOT NULL,
    nature            VARCHAR(20)  NOT NULL,
    type_id           UUID         NOT NULL,
    du                DATE         NOT NULL,
    au                DATE         NOT NULL,
    effet_pourcentage INTEGER      NOT NULL,
    description       VARCHAR(200) NOT NULL,
    cree_le           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT facteur_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT facteur_nature_ck CHECK (nature IN ('TRAVAUX', 'EVENEMENT')),
    CONSTRAINT facteur_periode_ck CHECK (au >= du AND au - du < 366),
    CONSTRAINT facteur_effet_ck CHECK (effet_pourcentage BETWEEN -100 AND 200)
);
CREATE INDEX facteur_site_ix ON prevision.facteur (locataire_id, site_id, du);
CREATE TABLE prevision.parametres (
    locataire_id         UUID         NOT NULL,
    strategie            VARCHAR(40)  NOT NULL,
    fenetre_jours        INTEGER      NOT NULL,
    minimum_observations INTEGER      NOT NULL,
    version              BIGINT       NOT NULL,
    modifie_par          VARCHAR(200) NOT NULL,
    modifie_le           TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_fenetre_ck CHECK (fenetre_jours BETWEEN 7 AND 90),
    CONSTRAINT parametres_minimum_ck CHECK (minimum_observations BETWEEN 1 AND 60 AND minimum_observations <= fenetre_jours),
    CONSTRAINT parametres_version_ck CHECK (version >= 1)
);
ALTER TABLE prevision.presence_reelle ENABLE ROW LEVEL SECURITY;
ALTER TABLE prevision.presence_reelle FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON prevision.presence_reelle
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE prevision.facteur ENABLE ROW LEVEL SECURITY;
ALTER TABLE prevision.facteur FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON prevision.facteur
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE prevision.parametres ENABLE ROW LEVEL SECURITY;
ALTER TABLE prevision.parametres FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON prevision.parametres
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON prevision.presence_reelle, prevision.parametres TO ${role_application};
GRANT SELECT, INSERT, DELETE ON prevision.facteur TO ${role_application};
--rollback DROP TABLE prevision.parametres;
--rollback DROP TABLE prevision.facteur;
--rollback DROP TABLE prevision.presence_reelle;

--changeset vinafood:prevision:demo-002-presences-facteurs context:demo
-- Démonstration VF-16 (données FICTIVES) : présences réelles des 14 derniers jours sur le camp du tenant fictif, au dîner et au
-- souper (environ 90 % des contingents prévus), et un arrêt planifié de la semaine prochaine (−40 %).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO prevision.presence_reelle (locataire_id, id, site_id, jour, type_repas_id, nombre, saisie_par, saisie_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('demo-vf16-presence' || r.code || g.ecart)::uuid,
       '6b2e0d7c-0000-4000-8000-0000000000b1'::uuid, current_date - g.ecart,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas/' || r.code)::uuid,
       r.base + (g.ecart % 5) * 3, 'demo', now()
FROM generate_series(1, 14) AS g(ecart)
CROSS JOIN (VALUES ('DINER', 140), ('SOUPER', 150)) AS r(code, base);
INSERT INTO prevision.facteur (locataire_id, id, site_id, nature, type_id, du, au, effet_pourcentage, description)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000016f1', '6b2e0d7c-0000-4000-8000-0000000000b1',
        'TRAVAUX', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-travaux/ARRET_PLANIFIE')::uuid,
        current_date + 7, current_date + 9, -40, 'Arrêt planifié de l''usine : équipe réduite');
--rollback DELETE FROM prevision.facteur WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM prevision.presence_reelle WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:prevision:volume-003-presences-facteurs context:volume
-- Jeu « volume » (VF-16, données FICTIVES) : sur les 22 sites de chacun des trois tenants de mesure, les présences réelles des
-- 90 derniers jours aux trois repas (5 940 par tenant : la fenêtre d'historique la plus large est pleine), deux facteurs par
-- site (44 par tenant, plafond 1 000) et des paramètres à la stratégie par défaut, version 1.
INSERT INTO prevision.presence_reelle (locataire_id, id, site_id, jour, type_repas_id, nombre, saisie_par, saisie_le)
SELECT l.locataire::uuid, md5(l.locataire || 'VF16-P' || i || '-' || r.code || '-' || d)::uuid, md5(l.locataire || 'I' || i)::uuid,
       current_date - d, md5(l.locataire || 'VF16-T' || r.code)::uuid, r.base + (d * 7 + i) % 30, 'volume', now()
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 90) AS d
CROSS JOIN (VALUES ('DEJEUNER', 110), ('DINER', 140), ('SOUPER', 150)) AS r(code, base);
INSERT INTO prevision.facteur (locataire_id, id, site_id, nature, type_id, du, au, effet_pourcentage, description)
SELECT l.locataire::uuid, md5(l.locataire || 'VF16-F' || i || '-' || f.nature)::uuid, md5(l.locataire || 'I' || i)::uuid,
       f.nature, md5(l.locataire || 'VF16-T' || f.code)::uuid, current_date + f.debut, current_date + f.debut + 2, f.effet,
       f.description
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN (VALUES ('TRAVAUX', 'ARRET_PLANIFIE', 7, -40, 'Arrêt planifié : équipe réduite'),
                   ('EVENEMENT', 'VISITE', 3, 10, 'Visite d''une équipe d''inspection')) AS f(nature, code, debut, effet, description);
INSERT INTO prevision.parametres (locataire_id, strategie, fenetre_jours, minimum_observations, version, modifie_par, modifie_le)
SELECT l.locataire::uuid, 'correction-ecarts', 28, 5, 1, 'volume', now()
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire);
--rollback DELETE FROM prevision.parametres WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM prevision.facteur WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM prevision.presence_reelle WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
