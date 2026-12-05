--liquibase formatted sql

--changeset vinafood:recette:006-parametres-nutrition
-- VF-05b (EF-30, ADR 0118) : unité du tenant qui vaut un gramme, désignée une fois pour le calcul de la valeur nutritive. Une
-- ligne par tenant, écrite sur la version lue (ADR 0040) ; pas de DELETE au rôle applicatif (l'effacement du tenant s'en charge).
CREATE TABLE recette.parametres_nutrition (
    locataire_id   UUID         NOT NULL,
    unite_masse_id UUID         NOT NULL,
    version        BIGINT       NOT NULL,
    modifie_par    VARCHAR(255) NOT NULL,
    modifie_le     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_nutrition_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_nutrition_version_ck CHECK (version >= 1)
);
ALTER TABLE recette.parametres_nutrition ENABLE ROW LEVEL SECURITY;
ALTER TABLE recette.parametres_nutrition FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON recette.parametres_nutrition
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON recette.parametres_nutrition TO ${role_application};
GRANT UPDATE (unite_masse_id, version, modifie_par, modifie_le) ON recette.parametres_nutrition TO ${role_application};
--rollback DROP TABLE recette.parametres_nutrition;
