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

--changeset vinafood:integration:002-echanges-fournisseurs
-- VF-28 (EF-09, EF-37, EF-41 ; ADR 0157, 0158) : connecteurs des fournisseurs, leur santé, hôtes autorisés, boîte d'envoi des bons, avis
-- de livraison reçus et journal des échanges. Aucun secret en base : seul le nom de sa référence au coffre. Le journal ne garde qu'un
-- résumé (type, issue, durée, volume, code stable, référence métier), jamais un contenu ni un en-tête. Avis et journal en ajout seul.
CREATE TABLE integration.connecteur_fournisseur (
    locataire_id     UUID         NOT NULL,
    fournisseur_id   UUID         NOT NULL,
    protocole        VARCHAR(30)  NOT NULL,
    adresse          VARCHAR(255),
    secret_reference VARCHAR(63),
    capacites        VARCHAR(20)  NOT NULL,
    frequence_heures INTEGER      NOT NULL,
    actif            BOOLEAN      NOT NULL,
    version          BIGINT       NOT NULL,
    modifie_par      VARCHAR(255) NOT NULL,
    modifie_le       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT connecteur_fournisseur_pk PRIMARY KEY (locataire_id, fournisseur_id),
    CONSTRAINT connecteur_fournisseur_protocole_ck CHECK (protocole ~ '^[a-z][a-z0-9-]{1,29}$'),
    CONSTRAINT connecteur_fournisseur_adresse_ck CHECK (adresse IS NULL OR adresse LIKE 'https://%'),
    CONSTRAINT connecteur_fournisseur_secret_ck CHECK (secret_reference IS NULL OR secret_reference ~ '^[a-z0-9][a-z0-9._-]{0,62}$'),
    CONSTRAINT connecteur_fournisseur_capacites_ck CHECK (capacites ~ '^(AVIS|BONS|PRIX)(,(AVIS|BONS|PRIX)){0,2}$'),
    CONSTRAINT connecteur_fournisseur_frequence_ck CHECK (frequence_heures BETWEEN 0 AND 168),
    CONSTRAINT connecteur_fournisseur_version_ck CHECK (version >= 1)
);
CREATE INDEX connecteur_fournisseur_recents_ix ON integration.connecteur_fournisseur (locataire_id, modifie_le DESC, fournisseur_id);
-- La santé à part : tenue par les échanges, hors de la version du réglage.
CREATE TABLE integration.sante_connecteur (
    locataire_id       UUID        NOT NULL,
    fournisseur_id     UUID        NOT NULL,
    dernier_succes     TIMESTAMPTZ,
    dernier_echec      TIMESTAMPTZ,
    dernier_code       VARCHAR(80),
    echecs_consecutifs INTEGER     NOT NULL,
    ouvert_jusqua      TIMESTAMPTZ,
    prochain_tirage    TIMESTAMPTZ,
    CONSTRAINT sante_connecteur_pk PRIMARY KEY (locataire_id, fournisseur_id),
    CONSTRAINT sante_connecteur_connecteur_fk FOREIGN KEY (locataire_id, fournisseur_id)
        REFERENCES integration.connecteur_fournisseur (locataire_id, fournisseur_id),
    CONSTRAINT sante_connecteur_echec_ck CHECK ((dernier_echec IS NULL) = (dernier_code IS NULL) AND echecs_consecutifs >= 0)
);
CREATE INDEX sante_connecteur_tirage_ix ON integration.sante_connecteur (locataire_id, prochain_tirage);
CREATE TABLE integration.hotes_autorises (
    locataire_id UUID          NOT NULL,
    hotes        VARCHAR(5300) NOT NULL,
    version      BIGINT        NOT NULL,
    modifie_par  VARCHAR(255)  NOT NULL,
    modifie_le   TIMESTAMPTZ   NOT NULL,
    CONSTRAINT hotes_autorises_pk PRIMARY KEY (locataire_id),
    CONSTRAINT hotes_autorises_version_ck CHECK (version >= 1)
);
CREATE TABLE integration.envoi_bon (
    locataire_id    UUID        NOT NULL,
    id              UUID        NOT NULL,
    fournisseur_id  UUID        NOT NULL,
    commande_id     UUID        NOT NULL,
    numero_commande VARCHAR(20) NOT NULL,
    contenu         TEXT        NOT NULL,
    etat            VARCHAR(15) NOT NULL,
    essais          INTEGER     NOT NULL,
    prochain_essai  TIMESTAMPTZ,
    dernier_code    VARCHAR(80),
    programme_le    TIMESTAMPTZ NOT NULL,
    envoye_le       TIMESTAMPTZ,
    CONSTRAINT envoi_bon_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT envoi_bon_commande_uk UNIQUE (locataire_id, commande_id),
    CONSTRAINT envoi_bon_contenu_ck CHECK (octet_length(contenu) BETWEEN 2 AND 1048576),
    CONSTRAINT envoi_bon_etat_ck CHECK (etat IN ('EN_ATTENTE', 'ENVOYE', 'ABANDONNE') AND essais >= 0
        AND (etat = 'EN_ATTENTE') = (prochain_essai IS NOT NULL) AND (etat = 'ENVOYE') = (envoye_le IS NOT NULL))
);
CREATE INDEX envoi_bon_dus_ix ON integration.envoi_bon (locataire_id, etat, prochain_essai);
CREATE INDEX envoi_bon_recents_ix ON integration.envoi_bon (locataire_id, programme_le DESC, id);
CREATE TABLE integration.avis_livraison (
    locataire_id     UUID        NOT NULL,
    id               UUID        NOT NULL,
    fournisseur_id   UUID        NOT NULL,
    numero           VARCHAR(40) NOT NULL,
    commande_id      UUID        NOT NULL,
    numero_commande  VARCHAR(20) NOT NULL,
    site_id          UUID        NOT NULL,
    livraison_prevue DATE,
    nombre_lignes    INTEGER     NOT NULL,
    lignes           TEXT        NOT NULL,
    recu_le          TIMESTAMPTZ NOT NULL,
    CONSTRAINT avis_livraison_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT avis_livraison_numero_uk UNIQUE (locataire_id, fournisseur_id, numero),
    CONSTRAINT avis_livraison_lignes_ck CHECK (nombre_lignes BETWEEN 1 AND 500 AND octet_length(lignes) <= 262144)
);
CREATE INDEX avis_livraison_recents_ix ON integration.avis_livraison (locataire_id, recu_le DESC, id);
CREATE INDEX avis_livraison_commande_ix ON integration.avis_livraison (locataire_id, numero_commande);
CREATE TABLE integration.echange (
    locataire_id   UUID        NOT NULL,
    id             UUID        NOT NULL DEFAULT gen_random_uuid(),
    fournisseur_id UUID        NOT NULL,
    type           VARCHAR(10) NOT NULL,
    resultat       VARCHAR(10) NOT NULL,
    le             TIMESTAMPTZ NOT NULL,
    duree_ms       BIGINT      NOT NULL,
    volume         INTEGER     NOT NULL,
    quarantaine    INTEGER     NOT NULL,
    code           VARCHAR(80),
    reference      VARCHAR(40),
    CONSTRAINT echange_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT echange_type_ck CHECK (type IN ('PRIX', 'BON', 'AVIS', 'TEST')),
    CONSTRAINT echange_resultat_ck CHECK (resultat IN ('SUCCES', 'ECHEC', 'REFUSE')),
    CONSTRAINT echange_bornes_ck CHECK (duree_ms >= 0 AND volume >= 0 AND quarantaine >= 0)
);
CREATE INDEX echange_recents_ix ON integration.echange (locataire_id, le DESC, id);
CREATE INDEX echange_fournisseur_ix ON integration.echange (locataire_id, fournisseur_id, type, le DESC);
ALTER TABLE integration.connecteur_fournisseur ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.connecteur_fournisseur FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.connecteur_fournisseur
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE integration.sante_connecteur ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.sante_connecteur FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.sante_connecteur
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE integration.hotes_autorises ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.hotes_autorises FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.hotes_autorises
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE integration.envoi_bon ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.envoi_bon FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.envoi_bon
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE integration.avis_livraison ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.avis_livraison FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.avis_livraison
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE integration.echange ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.echange FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.echange
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON integration.connecteur_fournisseur TO ${role_application};
GRANT UPDATE (protocole, adresse, secret_reference, capacites, frequence_heures, actif, version, modifie_par, modifie_le)
    ON integration.connecteur_fournisseur TO ${role_application};
GRANT SELECT, INSERT ON integration.sante_connecteur TO ${role_application};
GRANT UPDATE (dernier_succes, dernier_echec, dernier_code, echecs_consecutifs, ouvert_jusqua, prochain_tirage)
    ON integration.sante_connecteur TO ${role_application};
GRANT SELECT, INSERT ON integration.hotes_autorises TO ${role_application};
GRANT UPDATE (hotes, version, modifie_par, modifie_le) ON integration.hotes_autorises TO ${role_application};
GRANT SELECT, INSERT ON integration.envoi_bon TO ${role_application};
GRANT UPDATE (etat, essais, prochain_essai, dernier_code, envoye_le) ON integration.envoi_bon TO ${role_application};
GRANT SELECT, INSERT ON integration.avis_livraison TO ${role_application};
GRANT SELECT, INSERT ON integration.echange TO ${role_application};
--rollback DROP TABLE integration.echange; DROP TABLE integration.avis_livraison; DROP TABLE integration.envoi_bon; DROP TABLE integration.hotes_autorises; DROP TABLE integration.sante_connecteur; DROP TABLE integration.connecteur_fournisseur;
