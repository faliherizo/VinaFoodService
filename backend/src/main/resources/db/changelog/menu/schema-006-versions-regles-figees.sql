--liquibase formatted sql

--changeset vinafood:menu:006-versions-retours-regles-figees
-- VF-90 (EF-18, EF-20 à EF-22, EF-27 ; ADR 0205) : nouvelle version d'un cycle approuvé (numéro, lien vers la version précédente,
-- qui l'a créée et quand ; une seule nouvelle version par cycle ; la précédente est remplacée à l'approbation de la nouvelle) ; mets
-- placés par une recommandation acceptée, et mets recommandés écartés dans la trace (motif exigé) ; commentaires par cellule du
-- dernier retour ; règles figées à l'approbation (contenu et version de chaque règle appliquée) ; portée d'une règle par type de site
-- (référence logique vers le catalogue des types de site du tenant, module organisation).
ALTER TABLE menu.cycle_menus DROP CONSTRAINT cycle_menus_etat_ck;
ALTER TABLE menu.cycle_menus
    ADD CONSTRAINT cycle_menus_etat_ck CHECK (etat IN ('BROUILLON', 'EN_VALIDATION', 'APPROUVE', 'RETOURNE', 'REMPLACE')),
    ADD COLUMN numero_version   INTEGER      NOT NULL DEFAULT 1,
    ADD COLUMN precedente_id    UUID,
    ADD COLUMN version_creee_par VARCHAR(255),
    ADD COLUMN version_creee_le  TIMESTAMPTZ,
    ADD COLUMN regles_figees_le TIMESTAMPTZ,
    ADD CONSTRAINT cycle_menus_numero_version_ck CHECK (numero_version >= 1),
    ADD CONSTRAINT cycle_menus_precedente_ck CHECK ((precedente_id IS NULL) = (numero_version = 1)
        AND (precedente_id IS NULL) = (version_creee_par IS NULL) AND (version_creee_par IS NULL) = (version_creee_le IS NULL)),
    ADD CONSTRAINT cycle_menus_precedente_fk FOREIGN KEY (locataire_id, precedente_id) REFERENCES menu.cycle_menus (locataire_id, id),
    ADD CONSTRAINT cycle_menus_precedente_uk UNIQUE (locataire_id, precedente_id);

ALTER TABLE menu.repas_cycle
    ADD COLUMN recommandes UUID[] NOT NULL DEFAULT '{}',
    ADD CONSTRAINT repas_cycle_recommandes_ck CHECK (cardinality(recommandes) <= 8);

ALTER TABLE menu.modification_menu
    ADD COLUMN recommandes_ecartes UUID[] NOT NULL DEFAULT '{}',
    ADD CONSTRAINT modification_menu_recommandes_ck CHECK (cardinality(recommandes_ecartes) <= 8);

ALTER TABLE menu.regle_composition
    ADD COLUMN type_site_id UUID;

CREATE TABLE menu.commentaire_cellule (
    locataire_id  UUID          NOT NULL,
    id            UUID          NOT NULL,
    cycle_id      UUID          NOT NULL,
    jour          INTEGER       NOT NULL,
    type_repas_id UUID          NOT NULL,
    commentaire   VARCHAR(2000) NOT NULL,
    CONSTRAINT commentaire_cellule_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT commentaire_cellule_uk UNIQUE (locataire_id, cycle_id, jour, type_repas_id),
    CONSTRAINT commentaire_cellule_cycle_fk FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id),
    CONSTRAINT commentaire_cellule_jour_ck CHECK (jour BETWEEN 1 AND 120)
);

CREATE TABLE menu.regle_figee (
    locataire_id     UUID        NOT NULL,
    id               UUID        NOT NULL,
    cycle_id         UUID        NOT NULL,
    regle_id         UUID        NOT NULL,
    regle_version    BIGINT      NOT NULL,
    strategie        VARCHAR(40) NOT NULL,
    familles         UUID[]      NOT NULL,
    accords_premiere UUID[]      NOT NULL,
    accords_seconde  UUID[]      NOT NULL,
    seuil            INTEGER,
    types_repas      UUID[]      NOT NULL,
    types_plat       UUID[]      NOT NULL,
    severite         VARCHAR(20) NOT NULL,
    type_site_id     UUID,
    CONSTRAINT regle_figee_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT regle_figee_uk UNIQUE (locataire_id, cycle_id, regle_id),
    CONSTRAINT regle_figee_cycle_fk FOREIGN KEY (locataire_id, cycle_id) REFERENCES menu.cycle_menus (locataire_id, id),
    CONSTRAINT regle_figee_severite_ck CHECK (severite IN ('BLOQUANTE', 'AVERTISSEMENT')),
    CONSTRAINT regle_figee_accords_ck CHECK (cardinality(accords_premiere) = cardinality(accords_seconde)),
    CONSTRAINT regle_figee_version_ck CHECK (regle_version >= 0)
);

ALTER TABLE menu.commentaire_cellule ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu.commentaire_cellule FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON menu.commentaire_cellule
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE menu.regle_figee ENABLE ROW LEVEL SECURITY;
ALTER TABLE menu.regle_figee FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON menu.regle_figee
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);

GRANT UPDATE (regles_figees_le) ON menu.cycle_menus TO ${role_application};
GRANT UPDATE (type_site_id) ON menu.regle_composition TO ${role_application};
GRANT SELECT, INSERT, DELETE ON menu.commentaire_cellule TO ${role_application};
GRANT SELECT, INSERT ON menu.regle_figee TO ${role_application};
--rollback DROP TABLE menu.regle_figee;
--rollback DROP TABLE menu.commentaire_cellule;
--rollback ALTER TABLE menu.regle_composition DROP COLUMN type_site_id;
--rollback ALTER TABLE menu.modification_menu DROP CONSTRAINT modification_menu_recommandes_ck, DROP COLUMN recommandes_ecartes;
--rollback ALTER TABLE menu.repas_cycle DROP CONSTRAINT repas_cycle_recommandes_ck, DROP COLUMN recommandes;
--rollback UPDATE menu.cycle_menus SET etat = 'APPROUVE' WHERE etat = 'REMPLACE';
--rollback ALTER TABLE menu.cycle_menus DROP CONSTRAINT cycle_menus_precedente_uk, DROP CONSTRAINT cycle_menus_precedente_fk,
--rollback     DROP CONSTRAINT cycle_menus_precedente_ck, DROP CONSTRAINT cycle_menus_numero_version_ck, DROP COLUMN regles_figees_le,
--rollback     DROP COLUMN version_creee_le, DROP COLUMN version_creee_par, DROP COLUMN precedente_id, DROP COLUMN numero_version,
--rollback     DROP CONSTRAINT cycle_menus_etat_ck;
--rollback ALTER TABLE menu.cycle_menus
--rollback     ADD CONSTRAINT cycle_menus_etat_ck CHECK (etat IN ('BROUILLON', 'EN_VALIDATION', 'APPROUVE', 'RETOURNE'));
