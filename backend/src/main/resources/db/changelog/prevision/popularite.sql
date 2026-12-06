--liquibase formatted sql

--changeset vinafood:prevision:003-parametres-popularite
-- VF-17 (EF-23, EF-24) : paramètres de la popularité relative des plats du tenant (stratégie, fenêtre d'historique, demi-largeur
-- de la saison, minimum d'observations), versionnés (ADR 0040, 0104, 0126). La popularité est calculée à la lecture sur les
-- portions servies de la production : aucune table d'observations n'est dupliquée ici.
CREATE TABLE prevision.parametres_popularite (
    locataire_id         UUID         NOT NULL,
    strategie            VARCHAR(40)  NOT NULL,
    fenetre_jours        INTEGER      NOT NULL,
    ecart_saison_jours   INTEGER      NOT NULL,
    minimum_observations INTEGER      NOT NULL,
    version              BIGINT       NOT NULL,
    modifie_par          VARCHAR(200) NOT NULL,
    modifie_le           TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_popularite_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_popularite_fenetre_ck CHECK (fenetre_jours BETWEEN 28 AND 730),
    CONSTRAINT parametres_popularite_saison_ck CHECK (ecart_saison_jours BETWEEN 7 AND 91),
    CONSTRAINT parametres_popularite_minimum_ck CHECK (minimum_observations BETWEEN 1 AND 60),
    CONSTRAINT parametres_popularite_version_ck CHECK (version >= 1)
);
ALTER TABLE prevision.parametres_popularite ENABLE ROW LEVEL SECURITY;
ALTER TABLE prevision.parametres_popularite FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON prevision.parametres_popularite
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON prevision.parametres_popularite TO ${role_application};
--rollback DROP TABLE prevision.parametres_popularite;

--changeset vinafood:prevision:volume-004-parametres-popularite context:volume
-- Jeu de mesure VF-17 (données FICTIVES) : paramètres de la popularité des tenants de mesure (fenêtre de 365 jours), pour que la
-- lecture mesurée charge des paramètres enregistrés et non ceux par défaut.
INSERT INTO prevision.parametres_popularite (locataire_id, strategie, fenetre_jours, ecart_saison_jours, minimum_observations, version,
                                             modifie_par, modifie_le)
SELECT l.locataire::uuid, 'parts-observees', 365, 45, 5, 1, 'volume', TIMESTAMPTZ '2026-12-01 09:00:00-05'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire);
--rollback DELETE FROM prevision.parametres_popularite WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
