--liquibase formatted sql

--changeset vinafood:menu:003-decisions-recommandation
-- VF-19 (EF-26, EF-48, EF-49 ; ADR 0104, 0143) : décisions des personnes sur les recommandations de menus, en ajout seul — la
-- proposition telle que présentée (repas, mets, surplus, facteurs), acceptée ou refusée (motif exigé), la version du cycle qui en
-- résulte. Une proposition ne se décide qu'une fois par cycle (clé unique).
CREATE TABLE menu.decision_recommandation (
    locataire_id     UUID          NOT NULL,
    id               UUID          NOT NULL,
    cycle_id         UUID          NOT NULL,
    cle              VARCHAR(400)  NOT NULL,
    strategie        VARCHAR(40)   NOT NULL,
    decision         VARCHAR(10)   NOT NULL,
    jour             INTEGER       NOT NULL,
    type_repas_id    UUID          NOT NULL,
    date_service     DATE          NOT NULL,
    remplace_id      UUID,
    remplace_nom     VARCHAR(300),
    propose_id       UUID          NOT NULL,
    propose_nom      VARCHAR(300)  NOT NULL,
    surplus_id       UUID,
    gain             NUMERIC(14, 4) NOT NULL,
    facteurs_codes   VARCHAR(40)[] NOT NULL,
    facteurs_valeurs VARCHAR(80)[] NOT NULL,
    motif            VARCHAR(500),
    version_cycle    BIGINT        NOT NULL,
    decide_par       VARCHAR(255)  NOT NULL,
    decide_le        TIMESTAMPTZ   NOT NULL,
    CONSTRAINT decision_recommandation_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT decision_recommandation_cle_uk UNIQUE (locataire_id, cycle_id, cle),
    CONSTRAINT decision_recommandation_cycle_fk FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id),
    CONSTRAINT decision_recommandation_decision_ck CHECK (decision IN ('ACCEPTEE', 'REFUSEE')),
    CONSTRAINT decision_recommandation_motif_ck CHECK (decision = 'ACCEPTEE' OR motif IS NOT NULL),
    CONSTRAINT decision_recommandation_facteurs_ck CHECK (cardinality(facteurs_codes) = cardinality(facteurs_valeurs))
);
CREATE INDEX decision_recommandation_cycle_ix ON menu.decision_recommandation (locataire_id, cycle_id, decide_le DESC);
CREATE INDEX decision_recommandation_surplus_ix ON menu.decision_recommandation (locataire_id, surplus_id, decide_le DESC)
    WHERE surplus_id IS NOT NULL;

ALTER TABLE menu.decision_recommandation ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu.decision_recommandation FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON menu.decision_recommandation
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);

GRANT SELECT, INSERT ON menu.decision_recommandation TO ${role_application};
--rollback DROP TABLE menu.decision_recommandation;
