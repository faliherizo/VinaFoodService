--liquibase formatted sql

--changeset vinafood:menu:005-variantes-servies-parametres-cout
-- VF-89 (EF-02, EF-11, EF-27 ; ADR 0204) : variante servie de chaque mets d'un repas du cycle — une entrée par substitution (mets,
-- rang d'ingrédient, denrée servie), tableaux parallèles — avec le repas et dans sa trace (avant, après) ; stratégie du coût par
-- convive retenue par le tenant, versionnée (ADR 0040). Mets et denrées sont des références logiques (aucune clé étrangère entre
-- modules).
ALTER TABLE menu.repas_cycle
    ADD COLUMN variante_recettes UUID[]    NOT NULL DEFAULT '{}',
    ADD COLUMN variante_rangs    INTEGER[] NOT NULL DEFAULT '{}',
    ADD COLUMN variante_denrees  UUID[]    NOT NULL DEFAULT '{}',
    ADD CONSTRAINT repas_cycle_variantes_ck CHECK (cardinality(variante_recettes) = cardinality(variante_rangs)
        AND cardinality(variante_rangs) = cardinality(variante_denrees) AND cardinality(variante_rangs) <= 480);

ALTER TABLE menu.modification_menu
    ADD COLUMN variantes_avant_recettes UUID[]    NOT NULL DEFAULT '{}',
    ADD COLUMN variantes_avant_rangs    INTEGER[] NOT NULL DEFAULT '{}',
    ADD COLUMN variantes_avant_denrees  UUID[]    NOT NULL DEFAULT '{}',
    ADD COLUMN variantes_apres_recettes UUID[]    NOT NULL DEFAULT '{}',
    ADD COLUMN variantes_apres_rangs    INTEGER[] NOT NULL DEFAULT '{}',
    ADD COLUMN variantes_apres_denrees  UUID[]    NOT NULL DEFAULT '{}',
    ADD CONSTRAINT modification_menu_variantes_ck CHECK (cardinality(variantes_avant_recettes) = cardinality(variantes_avant_rangs)
        AND cardinality(variantes_avant_rangs) = cardinality(variantes_avant_denrees)
        AND cardinality(variantes_apres_recettes) = cardinality(variantes_apres_rangs)
        AND cardinality(variantes_apres_rangs) = cardinality(variantes_apres_denrees));

CREATE TABLE menu.parametres_cout (
    locataire_id UUID         NOT NULL,
    strategie    VARCHAR(40)  NOT NULL,
    version      BIGINT       NOT NULL,
    modifie_par  VARCHAR(255) NOT NULL,
    modifie_le   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT parametres_cout_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_cout_version_ck CHECK (version >= 1)
);

ALTER TABLE menu.parametres_cout ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu.parametres_cout FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON menu.parametres_cout
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);

GRANT SELECT, INSERT ON menu.parametres_cout TO ${role_application};
GRANT UPDATE (strategie, version, modifie_par, modifie_le) ON menu.parametres_cout TO ${role_application};
--rollback DROP TABLE menu.parametres_cout;
--rollback ALTER TABLE menu.modification_menu DROP CONSTRAINT modification_menu_variantes_ck, DROP COLUMN variantes_avant_recettes,
--rollback     DROP COLUMN variantes_avant_rangs, DROP COLUMN variantes_avant_denrees, DROP COLUMN variantes_apres_recettes,
--rollback     DROP COLUMN variantes_apres_rangs, DROP COLUMN variantes_apres_denrees;
--rollback ALTER TABLE menu.repas_cycle DROP CONSTRAINT repas_cycle_variantes_ck, DROP COLUMN variante_recettes,
--rollback     DROP COLUMN variante_rangs, DROP COLUMN variante_denrees;
