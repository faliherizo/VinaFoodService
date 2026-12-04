--liquibase formatted sql

--changeset vinafood:menu:001-cycles-journees-exception
-- VF-07b (EF-17, EF-19) : cycles de menus par site (durée calée sur les cédules, premier jour, état) et journées d'exception
-- par jour du cycle (journée thématique : valeur du catalogue désigné par le tenant, référence logique vers referentiel). Seul
-- l'état d'un cycle se met à jour ; les journées d'exception se prévoient, se remplacent et se retirent.
CREATE SCHEMA IF NOT EXISTS menu;
CREATE TABLE menu.cycle_menus (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    site_id      UUID         NOT NULL,
    nom          VARCHAR(150) NOT NULL,
    duree_jours  INTEGER      NOT NULL,
    debut        DATE         NOT NULL,
    etat         VARCHAR(20)  NOT NULL,
    cree_le      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT cycle_menus_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT cycle_menus_duree_ck CHECK (duree_jours BETWEEN 1 AND 120),
    CONSTRAINT cycle_menus_etat_ck CHECK (etat IN ('BROUILLON', 'VALIDE', 'PUBLIE'))
);
CREATE INDEX cycle_menus_site_ix ON menu.cycle_menus (locataire_id, site_id, debut DESC);
CREATE INDEX cycle_menus_debut_ix ON menu.cycle_menus (locataire_id, debut DESC);
CREATE TABLE menu.journee_exception (
    locataire_id          UUID    NOT NULL,
    cycle_id              UUID    NOT NULL,
    jour                  INTEGER NOT NULL,
    journee_thematique_id UUID    NOT NULL,
    CONSTRAINT journee_exception_pk PRIMARY KEY (locataire_id, cycle_id, jour),
    CONSTRAINT journee_exception_cycle_fk FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id),
    CONSTRAINT journee_exception_jour_ck CHECK (jour BETWEEN 1 AND 120)
);
ALTER TABLE menu.cycle_menus ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu.cycle_menus FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON menu.cycle_menus
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE menu.journee_exception ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu.journee_exception FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON menu.journee_exception
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA menu TO ${role_application};
GRANT SELECT, INSERT ON menu.cycle_menus TO ${role_application};
GRANT UPDATE (etat) ON menu.cycle_menus TO ${role_application};
GRANT SELECT, INSERT, DELETE ON menu.journee_exception TO ${role_application};
--rollback DROP SCHEMA menu CASCADE;
