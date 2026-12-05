--liquibase formatted sql

--changeset vinafood:menu:002-menus-regles-validation
-- VF-08 (EF-11, EF-18, EF-20 à EF-22, EF-27) : repas composés de chaque jour du cycle, historique de leurs remplacements (ajout
-- seul), version et validation du cycle (ADR 0120), règles de composition du tenant (ADR 0119) et familles d'aliments des mets.
-- Mets, familles, types de repas et de plat sont des références logiques (aucune clé étrangère entre modules). Les écritures
-- versionnées sont des mises à jour conditionnelles sur la version lue (ADR 0040).
ALTER TABLE menu.cycle_menus
    ADD COLUMN version            BIGINT        NOT NULL DEFAULT 0,
    ADD COLUMN modifie_par        VARCHAR(255),
    ADD COLUMN modifie_le         TIMESTAMPTZ,
    ADD COLUMN soumis_par         VARCHAR(255),
    ADD COLUMN soumis_le          TIMESTAMPTZ,
    ADD COLUMN decide_par         VARCHAR(255),
    ADD COLUMN decide_le          TIMESTAMPTZ,
    ADD COLUMN commentaire_retour VARCHAR(2000);
ALTER TABLE menu.cycle_menus DROP CONSTRAINT cycle_menus_etat_ck;
ALTER TABLE menu.cycle_menus
    ADD CONSTRAINT cycle_menus_etat_ck CHECK (etat IN ('BROUILLON', 'EN_VALIDATION', 'APPROUVE', 'RETOURNE'));

CREATE TABLE menu.repas_cycle (
    locataire_id  UUID    NOT NULL,
    cycle_id      UUID    NOT NULL,
    jour          INTEGER NOT NULL,
    type_repas_id UUID    NOT NULL,
    choix         UUID[]  NOT NULL,
    CONSTRAINT repas_cycle_pk PRIMARY KEY (locataire_id, cycle_id, jour, type_repas_id),
    CONSTRAINT repas_cycle_cycle_fk FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id),
    CONSTRAINT repas_cycle_jour_ck CHECK (jour BETWEEN 1 AND 120),
    CONSTRAINT repas_cycle_choix_ck CHECK (cardinality(choix) BETWEEN 1 AND 8)
);

CREATE TABLE menu.modification_menu (
    locataire_id  UUID          NOT NULL,
    id            UUID          NOT NULL,
    cycle_id      UUID          NOT NULL,
    jour          INTEGER       NOT NULL,
    type_repas_id UUID          NOT NULL,
    avant         UUID[]        NOT NULL,
    apres         UUID[]        NOT NULL,
    motif         VARCHAR(500),
    auteur        VARCHAR(255)  NOT NULL,
    le            TIMESTAMPTZ   NOT NULL,
    CONSTRAINT modification_menu_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT modification_menu_cycle_fk FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id)
);
CREATE INDEX modification_menu_cycle_ix ON menu.modification_menu (locataire_id, cycle_id, le DESC);

CREATE TABLE menu.regle_composition (
    locataire_id     UUID         NOT NULL,
    id               UUID         NOT NULL,
    strategie        VARCHAR(40)  NOT NULL,
    familles         UUID[]       NOT NULL,
    accords_premiere UUID[]       NOT NULL,
    accords_seconde  UUID[]       NOT NULL,
    seuil            INTEGER,
    types_repas      UUID[]       NOT NULL,
    types_plat       UUID[]       NOT NULL,
    severite         VARCHAR(20)  NOT NULL,
    est_active       BOOLEAN      NOT NULL,
    version          BIGINT       NOT NULL,
    modifie_par      VARCHAR(255) NOT NULL,
    modifie_le       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT regle_composition_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT regle_composition_severite_ck CHECK (severite IN ('BLOQUANTE', 'AVERTISSEMENT')),
    CONSTRAINT regle_composition_accords_ck CHECK (cardinality(accords_premiere) = cardinality(accords_seconde))
);

CREATE TABLE menu.classement_mets (
    locataire_id UUID         NOT NULL,
    recette_id   UUID         NOT NULL,
    familles     UUID[]       NOT NULL,
    version      BIGINT       NOT NULL,
    modifie_par  VARCHAR(255) NOT NULL,
    modifie_le   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT classement_mets_pk PRIMARY KEY (locataire_id, recette_id),
    CONSTRAINT classement_mets_familles_ck CHECK (cardinality(familles) <= 5)
);

ALTER TABLE menu.repas_cycle ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu.repas_cycle FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON menu.repas_cycle
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE menu.modification_menu ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu.modification_menu FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON menu.modification_menu
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE menu.regle_composition ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu.regle_composition FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON menu.regle_composition
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE menu.classement_mets ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu.classement_mets FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON menu.classement_mets
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);

GRANT UPDATE (version, modifie_par, modifie_le, soumis_par, soumis_le, decide_par, decide_le, commentaire_retour)
    ON menu.cycle_menus TO ${role_application};
GRANT SELECT, INSERT, DELETE ON menu.repas_cycle TO ${role_application};
GRANT SELECT, INSERT ON menu.modification_menu TO ${role_application};
GRANT SELECT, INSERT ON menu.regle_composition TO ${role_application};
GRANT UPDATE (strategie, familles, accords_premiere, accords_seconde, seuil, types_repas, types_plat, severite, est_active,
              version, modifie_par, modifie_le) ON menu.regle_composition TO ${role_application};
GRANT SELECT, INSERT ON menu.classement_mets TO ${role_application};
GRANT UPDATE (familles, version, modifie_par, modifie_le) ON menu.classement_mets TO ${role_application};
--rollback DROP TABLE menu.classement_mets; DROP TABLE menu.regle_composition; DROP TABLE menu.modification_menu; DROP TABLE menu.repas_cycle; ALTER TABLE menu.cycle_menus DROP CONSTRAINT cycle_menus_etat_ck; ALTER TABLE menu.cycle_menus ADD CONSTRAINT cycle_menus_etat_ck CHECK (etat IN ('BROUILLON', 'VALIDE', 'PUBLIE')); ALTER TABLE menu.cycle_menus DROP COLUMN version, DROP COLUMN modifie_par, DROP COLUMN modifie_le, DROP COLUMN soumis_par, DROP COLUMN soumis_le, DROP COLUMN decide_par, DROP COLUMN decide_le, DROP COLUMN commentaire_retour;
