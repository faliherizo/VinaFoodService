--liquibase formatted sql

--changeset vinafood:prevision:004-parametres-quantites
-- VF-18 (EF-25, EF-64) : paramètres des quantités recommandées par mets du tenant (stratégie, fenêtre et minimum de la consommation
-- observée, déduction des surplus utilisables), versionnés (ADR 0040, 0104, 0138). Les quantités sont calculées à la lecture sur
-- les présences prévues, la popularité, les portions servies et les surplus : aucune recommandation n'est enregistrée ici.
CREATE TABLE prevision.parametres_quantites (
    locataire_id         UUID         NOT NULL,
    strategie            VARCHAR(40)  NOT NULL,
    fenetre_jours        INTEGER      NOT NULL,
    minimum_observations INTEGER      NOT NULL,
    deduire_surplus      BOOLEAN      NOT NULL,
    version              BIGINT       NOT NULL,
    modifie_par          VARCHAR(200) NOT NULL,
    modifie_le           TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_quantites_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_quantites_fenetre_ck CHECK (fenetre_jours BETWEEN 7 AND 365),
    CONSTRAINT parametres_quantites_minimum_ck CHECK (minimum_observations BETWEEN 1 AND 60),
    CONSTRAINT parametres_quantites_version_ck CHECK (version >= 1)
);
ALTER TABLE prevision.parametres_quantites ENABLE ROW LEVEL SECURITY;
ALTER TABLE prevision.parametres_quantites FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON prevision.parametres_quantites
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE ON prevision.parametres_quantites TO ${role_application};
--rollback DROP TABLE prevision.parametres_quantites;

--changeset vinafood:prevision:volume-005-parametres-quantites context:volume
-- Jeu de mesure VF-18 (données FICTIVES) : paramètres des quantités des tenants de mesure (consommation observée sur 56 jours,
-- surplus déduits), pour que la lecture mesurée charge des paramètres enregistrés et non ceux par défaut.
INSERT INTO prevision.parametres_quantites (locataire_id, strategie, fenetre_jours, minimum_observations, deduire_surplus, version,
                                            modifie_par, modifie_le)
SELECT l.locataire::uuid, 'consommation-observee', 56, 5, TRUE, 1, 'volume', TIMESTAMPTZ '2026-12-01 09:00:00-05'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire);
--rollback DELETE FROM prevision.parametres_quantites WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
