--liquibase formatted sql

--changeset vinafood:menu:004-scenarios-simulation
-- VF-20 (EF-28 ; ADR 0151) : scénarios de simulation enregistrés d'un cycle, en ajout seul — nom, période (premier jour et 1 à 28
-- jours), variations dans leur ordre (au plus 10, tableau JSON), sujet de l'auteur et instant. Les résultats ne sont pas
-- enregistrés : ils se recalculent à la lecture.
CREATE TABLE menu.scenario_simulation (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    cycle_id     UUID         NOT NULL,
    nom          VARCHAR(120) NOT NULL,
    date_debut   DATE         NOT NULL,
    jours        INTEGER      NOT NULL,
    variations   JSONB        NOT NULL,
    cree_par     VARCHAR(255) NOT NULL,
    cree_le      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT scenario_simulation_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT scenario_simulation_cycle_fk FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id),
    CONSTRAINT scenario_simulation_nom_ck CHECK (length(btrim(nom)) BETWEEN 1 AND 120),
    CONSTRAINT scenario_simulation_jours_ck CHECK (jours BETWEEN 1 AND 28),
    CONSTRAINT scenario_simulation_variations_ck CHECK (jsonb_typeof(variations) = 'array' AND jsonb_array_length(variations) <= 10)
);
CREATE INDEX scenario_simulation_cycle_ix ON menu.scenario_simulation (locataire_id, cycle_id, cree_le DESC);

ALTER TABLE menu.scenario_simulation ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu.scenario_simulation FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON menu.scenario_simulation
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);

GRANT SELECT, INSERT ON menu.scenario_simulation TO ${role_application};
--rollback DROP TABLE menu.scenario_simulation;
