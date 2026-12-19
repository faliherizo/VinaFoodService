--liquibase formatted sql

--changeset vinafood:pilotage:002-anomalies
-- VF-31 (EF-63 ; ADR 0155) : anomalies de saisie détectées à la lecture. Le module pilotage ne garde que la configuration du tenant
-- et les traitements : les paramètres de la détection (versionnés, ADR 0040 : une ligne par tenant et ses réglages par type —
-- activation, seuil, fenêtre) et les traitements (prise en charge, justifiée, exclue des calculs, avec un motif pour ces deux
-- dernières), en AJOUT SEUL (SELECT, INSERT). Sites : références logiques vers organisation, sans clé étrangère entre modules.
CREATE TABLE pilotage.parametres_anomalies (
    locataire_id UUID         NOT NULL,
    version      BIGINT       NOT NULL,
    modifie_par  VARCHAR(255) NOT NULL,
    modifie_le   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_anomalies_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_anomalies_version_ck CHECK (version >= 1)
);
CREATE TABLE pilotage.reglage_anomalie (
    locataire_id UUID        NOT NULL,
    type         VARCHAR(30) NOT NULL,
    actif        BOOLEAN     NOT NULL,
    seuil        INTEGER     NOT NULL,
    fenetre      INTEGER     NOT NULL,
    CONSTRAINT reglage_anomalie_pk PRIMARY KEY (locataire_id, type),
    CONSTRAINT reglage_anomalie_parametres_fk FOREIGN KEY (locataire_id) REFERENCES pilotage.parametres_anomalies (locataire_id),
    CONSTRAINT reglage_anomalie_bornes_ck CHECK (seuil BETWEEN 0 AND 1000 AND fenetre BETWEEN 0 AND 1000)
);
CREATE TABLE pilotage.traitement_anomalie (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    cle          VARCHAR(300) NOT NULL,
    site_id      UUID         NOT NULL,
    decision     VARCHAR(20)  NOT NULL,
    motif        VARCHAR(500),
    traite_par   VARCHAR(255) NOT NULL,
    traite_le    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT traitement_anomalie_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT traitement_anomalie_decision_ck CHECK (decision IN ('PRISE_EN_CHARGE', 'JUSTIFIEE', 'EXCLUE')),
    CONSTRAINT traitement_anomalie_motif_ck CHECK (decision = 'PRISE_EN_CHARGE' OR motif IS NOT NULL)
);
CREATE INDEX traitement_anomalie_cle_ix ON pilotage.traitement_anomalie (locataire_id, cle, traite_le DESC, id);
ALTER TABLE pilotage.parametres_anomalies ENABLE ROW LEVEL SECURITY;
ALTER TABLE pilotage.parametres_anomalies FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pilotage.parametres_anomalies
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE pilotage.reglage_anomalie ENABLE ROW LEVEL SECURITY;
ALTER TABLE pilotage.reglage_anomalie FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pilotage.reglage_anomalie
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE pilotage.traitement_anomalie ENABLE ROW LEVEL SECURITY;
ALTER TABLE pilotage.traitement_anomalie FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pilotage.traitement_anomalie
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON pilotage.parametres_anomalies TO ${role_application};
GRANT SELECT, INSERT, DELETE ON pilotage.reglage_anomalie TO ${role_application};
GRANT SELECT, INSERT ON pilotage.traitement_anomalie TO ${role_application};
--rollback DROP TABLE pilotage.traitement_anomalie, pilotage.reglage_anomalie, pilotage.parametres_anomalies;

--changeset vinafood:pilotage:demo-005-anomalies context:demo
-- Démonstration VF-31 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration lit, traite et règle
-- les anomalies et consulte le journal des saisies (auteurs nommés) ; le rôle « chef de cuisine » fictif lit le journal des saisies
-- de ses sites. Sur le camp du tenant de démonstration, la présence réelle du dîner d'avant-hier a été saisie cinq fois en deux
-- heures (143, 310, 145, 310, 310) : corrections répétées et écart hors norme (les présences des jours précédents vont de 140 à
-- 152) ; celle du souper d'il y a dix jours a été corrigée aujourd'hui : modification tardive.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('pilotage.anomalies.lire'), ('pilotage.anomalies.traiter'), ('pilotage.anomalies.configurer'),
                   ('audit.saisies.lire'), ('audit.saisies.identifier')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid,
       'audit.saisies.lire';
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
UPDATE prevision.presence_reelle SET nombre = 310
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = md5('demo-vf16-presence' || 'DINER' || 2)::uuid;
INSERT INTO audit.trace_saisie (locataire_id, id, nature, objet, site_id, jour, valeur, contenu, auteur, saisie_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('demo-vf31-trace-diner' || s.rang)::uuid, 'prevision.presence-reelle',
       '6b2e0d7c-0000-4000-8000-0000000000b1|' || (current_date - 2) || '|'
           || md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas/DINER')::uuid,
       '6b2e0d7c-0000-4000-8000-0000000000b1'::uuid, current_date - 2, s.nombre,
       jsonb_build_object('saisie.nombre', s.nombre::text), 'demo', now() - interval '3 hours' + s.rang * interval '25 minutes'
FROM (VALUES (0, 143), (1, 310), (2, 145), (3, 310), (4, 310)) AS s(rang, nombre);
INSERT INTO audit.trace_saisie (locataire_id, id, nature, objet, site_id, jour, valeur, contenu, auteur, saisie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('demo-vf31-trace-souper')::uuid, 'prevision.presence-reelle',
        '6b2e0d7c-0000-4000-8000-0000000000b1|' || (current_date - 10) || '|'
            || md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-repas/SOUPER')::uuid,
        '6b2e0d7c-0000-4000-8000-0000000000b1', current_date - 10, 150, '{"saisie.nombre": "150"}'::jsonb, 'demo',
        now() - interval '1 hour');
--rollback DELETE FROM audit.trace_saisie WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND auteur = 'demo';
--rollback UPDATE prevision.presence_reelle SET nombre = 146 WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = md5('demo-vf16-presence' || 'DINER' || 2)::uuid;
--rollback DELETE FROM identite.permission_role WHERE permission IN ('pilotage.anomalies.lire', 'pilotage.anomalies.traiter', 'pilotage.anomalies.configurer', 'audit.saisies.lire', 'audit.saisies.identifier') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:pilotage:volume-004-anomalies context:volume
-- Jeu « volume » (VF-31, données FICTIVES) : le rôle d'administration fictif des trois tenants de mesure lit les anomalies et le
-- journal des saisies ; sur chacun de leurs 22 sites, 30 jours de saisies de présences tracées (trois repas, deux corrections le
-- dernier jour) — 2 046 traces par tenant —, pour que le plan JMeter vf31 mesure la détection sur 22 sites.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('pilotage.anomalies.lire'), ('pilotage.anomalies.traiter'), ('audit.saisies.lire')) AS p(permission);
INSERT INTO audit.trace_saisie (locataire_id, id, nature, objet, site_id, jour, valeur, contenu, auteur, saisie_le)
SELECT l.locataire::uuid, md5(l.locataire || 'VF31-T' || i || '-' || r.code || '-' || d || '-' || c)::uuid, 'prevision.presence-reelle',
       md5(l.locataire || 'I' || i)::uuid || '|' || (current_date - d) || '|' || md5(l.locataire || 'VF16-T' || r.code)::uuid,
       md5(l.locataire || 'I' || i)::uuid, current_date - d, r.base + c, '{}'::jsonb, 'volume',
       (current_date - d)::timestamptz + interval '20 hours' + c * interval '10 minutes'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 22) AS i
CROSS JOIN generate_series(1, 30) AS d
CROSS JOIN (VALUES ('DEJEUNER', 110), ('DINER', 140), ('SOUPER', 150)) AS r(code, base)
CROSS JOIN generate_series(0, 2) AS c
WHERE c = 0 OR d = 1;
--rollback DELETE FROM audit.trace_saisie WHERE auteur = 'volume' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM identite.permission_role WHERE permission IN ('pilotage.anomalies.lire', 'pilotage.anomalies.traiter', 'audit.saisies.lire') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');

--changeset vinafood:pilotage:003-exclusions-des-calculs
-- VF-39 (EF-63 ; ADR 0167) : les données exclues des calculs se lisent par site (prévision, popularité, quantités, rapports de
-- coûts) ; index du dernier traitement de chaque clé d'un site.
CREATE INDEX traitement_anomalie_site_ix ON pilotage.traitement_anomalie (locataire_id, site_id, cle, traite_le DESC, id DESC);
--rollback DROP INDEX pilotage.traitement_anomalie_site_ix;
