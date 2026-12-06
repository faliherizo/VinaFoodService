--liquibase formatted sql

--changeset vinafood:integration:001-lots-de-reprise
-- VF-29 (EF-59, ADR 0136) : lots de reprise des données. Le fichier déposé (au plus 1 Mio, contrôlé aux frontières) est conservé
-- pour qu'un lot se rejoue tel qu'il a été validé ; chaque ligne garde son dernier verdict et ses erreurs (colonne, code), jamais
-- la valeur saisie. Le lot n'écrit dans aucune table d'un autre module : les modules cibles écrivent par leurs commandes. Aucune
-- suppression n'est accordée au rôle applicatif, sauf celle des erreurs d'une ligne, remplacées à chaque application.
CREATE SCHEMA IF NOT EXISTS integration;
CREATE TABLE integration.lot_reprise (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    numero       INTEGER      NOT NULL,
    type         VARCHAR(30)  NOT NULL,
    activer      BOOLEAN      NOT NULL,
    etat         VARCHAR(20)  NOT NULL,
    lignes       INTEGER      NOT NULL,
    a_appliquer  INTEGER      NOT NULL,
    inchangees   INTEGER      NOT NULL,
    appliquees   INTEGER      NOT NULL,
    rejetees     INTEGER      NOT NULL,
    depose_par   VARCHAR(255) NOT NULL,
    depose_le    TIMESTAMPTZ  NOT NULL,
    applique_par VARCHAR(255),
    applique_le  TIMESTAMPTZ,
    applications INTEGER      NOT NULL,
    version      BIGINT       NOT NULL,
    CONSTRAINT lot_reprise_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT lot_reprise_numero_uk UNIQUE (locataire_id, numero),
    CONSTRAINT lot_reprise_numero_ck CHECK (numero >= 1),
    CONSTRAINT lot_reprise_type_ck CHECK (type ~ '^[a-z][a-z-]{1,29}$'),
    CONSTRAINT lot_reprise_etat_ck CHECK (etat IN ('VALIDE', 'VALIDE_AVEC_ERREURS', 'REJETE', 'APPLIQUE')),
    CONSTRAINT lot_reprise_compteurs_ck CHECK (lignes BETWEEN 1 AND 5000
        AND a_appliquer + inchangees + appliquees + rejetees = lignes AND least(a_appliquer, inchangees, appliquees, rejetees) >= 0),
    CONSTRAINT lot_reprise_application_ck CHECK ((applications = 0) = (applique_le IS NULL)
        AND (applique_le IS NULL) = (applique_par IS NULL)),
    CONSTRAINT lot_reprise_version_ck CHECK (version >= 0 AND applications >= 0)
);
CREATE INDEX lot_reprise_recents_ix ON integration.lot_reprise (locataire_id, numero DESC);
-- Le fichier à part : la liste des lots ne lit jamais les octets déposés.
CREATE TABLE integration.fichier_lot (
    locataire_id UUID  NOT NULL,
    lot_id       UUID  NOT NULL,
    contenu      BYTEA NOT NULL,
    CONSTRAINT fichier_lot_pk PRIMARY KEY (locataire_id, lot_id),
    CONSTRAINT fichier_lot_lot_fk FOREIGN KEY (locataire_id, lot_id) REFERENCES integration.lot_reprise (locataire_id, id),
    CONSTRAINT fichier_lot_taille_ck CHECK (octet_length(contenu) BETWEEN 1 AND 1048576)
);
CREATE TABLE integration.ligne_lot (
    locataire_id UUID        NOT NULL,
    lot_id       UUID        NOT NULL,
    numero       INTEGER     NOT NULL,
    statut       VARCHAR(15) NOT NULL,
    cle          VARCHAR(80) NOT NULL,
    CONSTRAINT ligne_lot_pk PRIMARY KEY (locataire_id, lot_id, numero),
    CONSTRAINT ligne_lot_lot_fk FOREIGN KEY (locataire_id, lot_id) REFERENCES integration.lot_reprise (locataire_id, id),
    CONSTRAINT ligne_lot_numero_ck CHECK (numero >= 2),
    CONSTRAINT ligne_lot_statut_ck CHECK (statut IN ('A_APPLIQUER', 'INCHANGEE', 'APPLIQUEE', 'REJETEE'))
);
CREATE INDEX ligne_lot_statut_ix ON integration.ligne_lot (locataire_id, lot_id, statut, numero);
CREATE TABLE integration.erreur_ligne_lot (
    locataire_id UUID        NOT NULL,
    lot_id       UUID        NOT NULL,
    numero       INTEGER     NOT NULL,
    rang         INTEGER     NOT NULL,
    colonne      VARCHAR(40),
    code         VARCHAR(80) NOT NULL,
    CONSTRAINT erreur_ligne_lot_pk PRIMARY KEY (locataire_id, lot_id, numero, rang),
    CONSTRAINT erreur_ligne_lot_ligne_fk FOREIGN KEY (locataire_id, lot_id, numero)
        REFERENCES integration.ligne_lot (locataire_id, lot_id, numero)
);
ALTER TABLE integration.lot_reprise ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.lot_reprise FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.lot_reprise
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE integration.fichier_lot ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.fichier_lot FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.fichier_lot
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE integration.ligne_lot ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.ligne_lot FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.ligne_lot
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE integration.erreur_ligne_lot ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.erreur_ligne_lot FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.erreur_ligne_lot
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA integration TO ${role_application};
GRANT SELECT, INSERT ON integration.lot_reprise TO ${role_application};
GRANT UPDATE (etat, a_appliquer, inchangees, appliquees, rejetees, applique_par, applique_le, applications, version)
    ON integration.lot_reprise TO ${role_application};
GRANT SELECT, INSERT ON integration.fichier_lot TO ${role_application};
GRANT SELECT, INSERT ON integration.ligne_lot TO ${role_application};
GRANT UPDATE (statut, cle) ON integration.ligne_lot TO ${role_application};
GRANT SELECT, INSERT, DELETE ON integration.erreur_ligne_lot TO ${role_application};
--rollback DROP SCHEMA integration CASCADE;
