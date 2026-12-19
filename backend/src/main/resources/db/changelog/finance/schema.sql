--liquibase formatted sql

--changeset vinafood:finance:001-transferts-charges-internes
-- VF-23 (EF-54 ; ADR 0134, ADR 0135) : transactions intersites. Un transfert (denrées ou production centralisée) va d'un site
-- émetteur à un autre site du tenant ; à approuver au-delà du seuil du tenant, il est expédié (sortie de l'inventaire de l'émetteur,
-- valeur figée), puis reçu (quantités confirmées, entrée à l'inventaire du bénéficiaire) ; la réception inscrit la charge interne au
-- site bénéficiaire. Les charges internes sont en AJOUT SEUL (SELECT, INSERT) ; des lignes, seules la valorisation (à l'expédition)
-- et la quantité reçue se mettent à jour. Sites, denrées, mets, unités et types de charge : références logiques vers organisation,
-- catalogue, recette et referentiel, sans clé étrangère entre modules ; le nom de l'objet est retenu tel qu'à l'envoi.
CREATE SCHEMA IF NOT EXISTS finance;
CREATE TABLE finance.transfert (
    locataire_id         UUID           NOT NULL,
    id                   UUID           NOT NULL,
    numero               VARCHAR(20)    NOT NULL,
    nature               VARCHAR(30)    NOT NULL,
    site_emetteur_id     UUID           NOT NULL,
    site_beneficiaire_id UUID           NOT NULL,
    type_charge_id       UUID           NOT NULL,
    etat                 VARCHAR(20)    NOT NULL,
    version              BIGINT         NOT NULL,
    envoye_par           VARCHAR(255)   NOT NULL,
    envoye_le            TIMESTAMPTZ    NOT NULL,
    modifie_par          VARCHAR(255)   NOT NULL,
    modifie_le           TIMESTAMPTZ    NOT NULL,
    decide_par           VARCHAR(255),
    decide_le            TIMESTAMPTZ,
    motif_refus          VARCHAR(500),
    expedie_le           TIMESTAMPTZ,
    recu_par             VARCHAR(255),
    recu_le              TIMESTAMPTZ,
    motif_ecart          VARCHAR(500),
    CONSTRAINT transfert_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT transfert_numero_uk UNIQUE (locataire_id, numero),
    CONSTRAINT transfert_nature_ck CHECK (nature IN ('DENREES', 'PRODUCTION_CENTRALISEE')),
    CONSTRAINT transfert_etat_ck CHECK (etat IN ('A_APPROUVER', 'EN_TRANSIT', 'RECU', 'REFUSE')),
    CONSTRAINT transfert_sites_ck CHECK (site_emetteur_id <> site_beneficiaire_id),
    CONSTRAINT transfert_version_ck CHECK (version >= 0),
    -- Un transfert en transit ou reçu est sorti de l'inventaire de l'émetteur ; un transfert à approuver ou refusé ne l'est pas.
    CONSTRAINT transfert_expedition_ck CHECK ((etat IN ('EN_TRANSIT', 'RECU')) = (expedie_le IS NOT NULL)),
    CONSTRAINT transfert_refus_ck CHECK ((etat = 'REFUSE') = (motif_refus IS NOT NULL)),
    CONSTRAINT transfert_reception_ck CHECK ((etat = 'RECU') = (recu_le IS NOT NULL) AND (recu_le IS NULL) = (recu_par IS NULL)),
    CONSTRAINT transfert_decision_ck CHECK ((decide_le IS NULL) = (decide_par IS NULL))
);
CREATE INDEX transfert_emetteur_ix ON finance.transfert (locataire_id, site_emetteur_id, envoye_le DESC, id);
CREATE INDEX transfert_beneficiaire_ix ON finance.transfert (locataire_id, site_beneficiaire_id, envoye_le DESC, id);
CREATE TABLE finance.ligne_transfert (
    locataire_id   UUID           NOT NULL,
    transfert_id   UUID           NOT NULL,
    rang           SMALLINT       NOT NULL,
    objet_id       UUID           NOT NULL,
    objet_nom      VARCHAR(200)   NOT NULL,
    unite_id       UUID,
    quantite       NUMERIC(14, 3) NOT NULL,
    cout_unitaire  NUMERIC(14, 6) NOT NULL,
    valeur         NUMERIC(14, 2) NOT NULL,
    quantite_recue NUMERIC(14, 3),
    CONSTRAINT ligne_transfert_pk PRIMARY KEY (locataire_id, transfert_id, rang),
    CONSTRAINT ligne_transfert_fk FOREIGN KEY (locataire_id, transfert_id) REFERENCES finance.transfert (locataire_id, id),
    CONSTRAINT ligne_transfert_objet_uk UNIQUE (locataire_id, transfert_id, objet_id),
    CONSTRAINT ligne_transfert_rang_ck CHECK (rang BETWEEN 1 AND 100),
    CONSTRAINT ligne_transfert_quantite_ck CHECK (quantite > 0 AND quantite <= 1000000),
    CONSTRAINT ligne_transfert_recue_ck CHECK (quantite_recue IS NULL OR quantite_recue BETWEEN 0 AND quantite),
    CONSTRAINT ligne_transfert_valeur_ck CHECK (cout_unitaire >= 0 AND valeur >= 0)
);
CREATE TABLE finance.charge_interne (
    locataire_id    UUID           NOT NULL,
    id              UUID           NOT NULL,
    transfert_id    UUID           NOT NULL,
    site_id         UUID           NOT NULL,
    site_origine_id UUID           NOT NULL,
    type_charge_id  UUID           NOT NULL,
    montant         NUMERIC(14, 2) NOT NULL,
    inscrite_par    VARCHAR(255)   NOT NULL,
    inscrite_le     TIMESTAMPTZ    NOT NULL,
    CONSTRAINT charge_interne_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT charge_interne_transfert_fk FOREIGN KEY (locataire_id, transfert_id) REFERENCES finance.transfert (locataire_id, id),
    -- Une seule charge par transfert : deux réceptions simultanées, la seconde est refusée.
    CONSTRAINT charge_interne_transfert_uk UNIQUE (locataire_id, transfert_id),
    CONSTRAINT charge_interne_montant_ck CHECK (montant >= 0)
);
CREATE INDEX charge_interne_site_ix ON finance.charge_interne (locataire_id, site_id, inscrite_le DESC);
CREATE TABLE finance.compteur_transfert (
    locataire_id UUID    NOT NULL,
    annee        INTEGER NOT NULL,
    dernier      INTEGER NOT NULL,
    CONSTRAINT compteur_transfert_pk PRIMARY KEY (locataire_id, annee),
    CONSTRAINT compteur_transfert_ck CHECK (dernier BETWEEN 1 AND 9999)
);
CREATE TABLE finance.parametres (
    locataire_id      UUID           NOT NULL,
    seuil_approbation NUMERIC(14, 2),
    version           BIGINT         NOT NULL,
    modifie_par       VARCHAR(255)   NOT NULL,
    modifie_le        TIMESTAMPTZ    NOT NULL,
    CONSTRAINT parametres_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_seuil_ck CHECK (seuil_approbation IS NULL OR seuil_approbation BETWEEN 0 AND 10000000),
    CONSTRAINT parametres_version_ck CHECK (version >= 1)
);
ALTER TABLE finance.transfert ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.transfert FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.transfert
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.ligne_transfert ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.ligne_transfert FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.ligne_transfert
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.charge_interne ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.charge_interne FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.charge_interne
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.compteur_transfert ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.compteur_transfert FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.compteur_transfert
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.parametres ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.parametres FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.parametres
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA finance TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON finance.transfert, finance.compteur_transfert, finance.parametres TO ${role_application};
GRANT SELECT, INSERT ON finance.ligne_transfert, finance.charge_interne TO ${role_application};
GRANT UPDATE (cout_unitaire, valeur, quantite_recue) ON finance.ligne_transfert TO ${role_application};
--rollback DROP SCHEMA finance CASCADE;

--changeset vinafood:finance:002-controle-prix-factures
-- VF-21 (EF-43 ; ADR 0147, ADR 0148) : contrôle hebdomadaire des prix facturés. Une facture fournisseur règle une commande envoyée
-- (référence logique vers approvisionnement) ; elle est en AJOUT SEUL (SELECT, INSERT), son contrôle se calcule à la lecture. Une
-- demande de crédit ou de charge fige ses lignes et leurs facteurs (ajout seul) ; seul son suivi change, sur la version lue. Les
-- paramètres du contrôle (tolérances, seuil de double contrôle) sont une donnée du tenant versionnée. Fournisseurs, sites, commandes
-- et denrées : références logiques, sans clé étrangère entre modules ; les noms sont retenus tels qu'à la saisie.
CREATE TABLE finance.facture (
    locataire_id    UUID          NOT NULL,
    id              UUID          NOT NULL,
    numero          VARCHAR(40)   NOT NULL,
    date_facture    DATE          NOT NULL,
    fournisseur_id  UUID          NOT NULL,
    fournisseur_nom VARCHAR(200)  NOT NULL,
    site_id         UUID          NOT NULL,
    commande_id     UUID          NOT NULL,
    commande_numero VARCHAR(20)   NOT NULL,
    devise          CHAR(3)       NOT NULL,
    saisie_par      VARCHAR(255)  NOT NULL,
    saisie_le       TIMESTAMPTZ   NOT NULL,
    CONSTRAINT facture_pk PRIMARY KEY (locataire_id, id),
    -- Une facture ne se saisit qu'une fois : deux saisies simultanées du même numéro, la seconde est refusée.
    CONSTRAINT facture_numero_uk UNIQUE (locataire_id, fournisseur_id, numero),
    CONSTRAINT facture_devise_ck CHECK (devise ~ '^[A-Z]{3}$')
);
CREATE INDEX facture_semaine_ix ON finance.facture (locataire_id, date_facture, fournisseur_id, numero);
CREATE TABLE finance.ligne_facture (
    locataire_id UUID           NOT NULL,
    facture_id   UUID           NOT NULL,
    rang         SMALLINT       NOT NULL,
    denree_id    UUID           NOT NULL,
    designation  VARCHAR(200)   NOT NULL,
    quantite     NUMERIC(8, 3)  NOT NULL,
    prix         NUMERIC(14, 4) NOT NULL,
    CONSTRAINT ligne_facture_pk PRIMARY KEY (locataire_id, facture_id, rang),
    CONSTRAINT ligne_facture_fk FOREIGN KEY (locataire_id, facture_id) REFERENCES finance.facture (locataire_id, id),
    CONSTRAINT ligne_facture_denree_uk UNIQUE (locataire_id, facture_id, denree_id),
    CONSTRAINT ligne_facture_rang_ck CHECK (rang BETWEEN 1 AND 100),
    CONSTRAINT ligne_facture_valeurs_ck CHECK (quantite > 0 AND quantite <= 99999 AND prix > 0 AND prix <= 1000000)
);
CREATE TABLE finance.demande_ajustement (
    locataire_id    UUID           NOT NULL,
    id              UUID           NOT NULL,
    numero          VARCHAR(20)    NOT NULL,
    nature          VARCHAR(10)    NOT NULL,
    facture_id      UUID           NOT NULL,
    fournisseur_id  UUID           NOT NULL,
    site_id         UUID           NOT NULL,
    devise          CHAR(3)        NOT NULL,
    montant         NUMERIC(14, 2) NOT NULL,
    motif           VARCHAR(500)   NOT NULL,
    etat            VARCHAR(10)    NOT NULL,
    version         BIGINT         NOT NULL,
    preparee_par    VARCHAR(255)   NOT NULL,
    preparee_le     TIMESTAMPTZ    NOT NULL,
    modifie_par     VARCHAR(255)   NOT NULL,
    modifie_le      TIMESTAMPTZ    NOT NULL,
    emise_par       VARCHAR(255),
    emise_le        TIMESTAMPTZ,
    reponse_par     VARCHAR(255),
    reponse_le      TIMESTAMPTZ,
    motif_refus     VARCHAR(500),
    reglee_par      VARCHAR(255),
    reglee_le       TIMESTAMPTZ,
    CONSTRAINT demande_ajustement_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT demande_ajustement_numero_uk UNIQUE (locataire_id, numero),
    CONSTRAINT demande_ajustement_facture_fk FOREIGN KEY (locataire_id, facture_id) REFERENCES finance.facture (locataire_id, id),
    CONSTRAINT demande_ajustement_nature_ck CHECK (nature IN ('CREDIT', 'CHARGE')),
    CONSTRAINT demande_ajustement_etat_ck CHECK (etat IN ('BROUILLON', 'EMISE', 'ACCEPTEE', 'REFUSEE', 'REGLEE')),
    CONSTRAINT demande_ajustement_montant_ck CHECK (montant > 0),
    CONSTRAINT demande_ajustement_version_ck CHECK (version >= 0),
    -- Le suivi suit la machine à états du domaine : émise dès qu'elle n'est plus un brouillon, réponse dès qu'elle est acceptée,
    -- refusée ou réglée, motif pour un refus seulement, règlement pour une demande réglée seulement.
    CONSTRAINT demande_ajustement_emission_ck CHECK ((etat <> 'BROUILLON') = (emise_le IS NOT NULL AND emise_par IS NOT NULL)),
    CONSTRAINT demande_ajustement_reponse_ck CHECK ((etat IN ('ACCEPTEE', 'REFUSEE', 'REGLEE'))
        = (reponse_le IS NOT NULL AND reponse_par IS NOT NULL)),
    CONSTRAINT demande_ajustement_refus_ck CHECK ((etat = 'REFUSEE') = (motif_refus IS NOT NULL)),
    CONSTRAINT demande_ajustement_reglement_ck CHECK ((etat = 'REGLEE') = (reglee_le IS NOT NULL AND reglee_par IS NOT NULL))
);
CREATE INDEX demande_ajustement_recentes_ix ON finance.demande_ajustement (locataire_id, preparee_le DESC, numero);
CREATE INDEX demande_ajustement_facture_ix ON finance.demande_ajustement (locataire_id, facture_id);
CREATE TABLE finance.ligne_ajustement (
    locataire_id      UUID           NOT NULL,
    demande_id        UUID           NOT NULL,
    rang              SMALLINT       NOT NULL,
    denree_id         UUID           NOT NULL,
    designation       VARCHAR(200)   NOT NULL,
    ecart             NUMERIC(14, 2) NOT NULL,
    prix_convenu      NUMERIC(14, 4) NOT NULL,
    source_prix       VARCHAR(12)    NOT NULL,
    prix_facture      NUMERIC(14, 4) NOT NULL,
    quantite_facturee NUMERIC(8, 3)  NOT NULL,
    quantite_recue    NUMERIC(8, 3)  NOT NULL,
    ecart_prix        NUMERIC(14, 2) NOT NULL,
    ecart_quantite    NUMERIC(14, 2) NOT NULL,
    CONSTRAINT ligne_ajustement_pk PRIMARY KEY (locataire_id, demande_id, rang),
    CONSTRAINT ligne_ajustement_fk FOREIGN KEY (locataire_id, demande_id) REFERENCES finance.demande_ajustement (locataire_id, id),
    CONSTRAINT ligne_ajustement_denree_uk UNIQUE (locataire_id, demande_id, denree_id),
    CONSTRAINT ligne_ajustement_rang_ck CHECK (rang BETWEEN 1 AND 100),
    CONSTRAINT ligne_ajustement_ecart_ck CHECK (ecart <> 0),
    CONSTRAINT ligne_ajustement_source_ck CHECK (source_prix IN ('CONTRAT', 'LISTE_PRIX'))
);
CREATE TABLE finance.compteur_demande (
    locataire_id UUID        NOT NULL,
    nature       VARCHAR(10) NOT NULL,
    annee        INTEGER     NOT NULL,
    dernier      INTEGER     NOT NULL,
    CONSTRAINT compteur_demande_pk PRIMARY KEY (locataire_id, nature, annee),
    CONSTRAINT compteur_demande_ck CHECK (dernier BETWEEN 1 AND 9999)
);
CREATE TABLE finance.parametres_controle (
    locataire_id          UUID           NOT NULL,
    tolerance_pourcentage NUMERIC(5, 2)  NOT NULL,
    tolerance_montant     NUMERIC(9, 2)  NOT NULL,
    seuil_double_controle NUMERIC(14, 2),
    version               BIGINT         NOT NULL,
    modifie_par           VARCHAR(255)   NOT NULL,
    modifie_le            TIMESTAMPTZ    NOT NULL,
    CONSTRAINT parametres_controle_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_controle_tolerance_ck CHECK (tolerance_pourcentage BETWEEN 0 AND 100
        AND tolerance_montant BETWEEN 0 AND 100000),
    CONSTRAINT parametres_controle_seuil_ck CHECK (seuil_double_controle IS NULL OR seuil_double_controle BETWEEN 0 AND 10000000),
    CONSTRAINT parametres_controle_version_ck CHECK (version >= 1)
);
ALTER TABLE finance.facture ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.facture FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.facture
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.ligne_facture ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.ligne_facture FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.ligne_facture
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.demande_ajustement ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.demande_ajustement FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.demande_ajustement
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.ligne_ajustement ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.ligne_ajustement FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.ligne_ajustement
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.compteur_demande ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.compteur_demande FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.compteur_demande
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.parametres_controle ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.parametres_controle FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.parametres_controle
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON finance.facture, finance.ligne_facture, finance.ligne_ajustement TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON finance.compteur_demande, finance.parametres_controle TO ${role_application};
GRANT SELECT, INSERT ON finance.demande_ajustement TO ${role_application};
GRANT UPDATE (etat, version, modifie_par, modifie_le, emise_par, emise_le, reponse_par, reponse_le, motif_refus, reglee_par, reglee_le)
    ON finance.demande_ajustement TO ${role_application};
--rollback DROP TABLE finance.parametres_controle, finance.compteur_demande, finance.ligne_ajustement, finance.demande_ajustement, finance.ligne_facture, finance.facture;

--changeset vinafood:finance:003-budgets-journal
-- VF-22 (EF-51 à EF-53 ; ADR 0159, ADR 0160) : budgets par site et par exercice, servis par un prestataire. Chaque saisie ajoute une
-- révision (montants mensuels, en ajout seul) ; seule l'approbation de la révision courante s'écrit après coup. Le journal financier
-- porte des écritures immuables (engagements, comptes à payer, débours, charges internes, ajustements), uniques par fait, nature et
-- site : un événement rejoué n'inscrit rien. Les prévisionnels hebdomadaires saisis par les prestataires s'ajoutent, le plus récent
-- fait foi. Sites, prestataires et commandes : références logiques, sans clé étrangère entre modules.
CREATE TABLE finance.budget (
    locataire_id      UUID          NOT NULL,
    id                UUID          NOT NULL,
    site_id           UUID          NOT NULL,
    prestataire_id    UUID          NOT NULL,
    prestataire_nom   VARCHAR(200)  NOT NULL,
    exercice          SMALLINT      NOT NULL,
    devise            CHAR(3)       NOT NULL,
    revision_courante INTEGER       NOT NULL,
    version           BIGINT        NOT NULL,
    modifie_par       VARCHAR(255)  NOT NULL,
    modifie_le        TIMESTAMPTZ   NOT NULL,
    CONSTRAINT budget_pk PRIMARY KEY (locataire_id, id),
    -- Un budget par site et par exercice : deux saisies simultanées, la seconde est refusée.
    CONSTRAINT budget_site_exercice_uk UNIQUE (locataire_id, site_id, exercice),
    CONSTRAINT budget_exercice_ck CHECK (exercice BETWEEN 2000 AND 2100),
    CONSTRAINT budget_devise_ck CHECK (devise ~ '^[A-Z]{3}$'),
    CONSTRAINT budget_revision_ck CHECK (revision_courante >= 1),
    CONSTRAINT budget_version_ck CHECK (version >= 0)
);
CREATE INDEX budget_exercice_ix ON finance.budget (locataire_id, exercice, site_id);
CREATE TABLE finance.revision_budget (
    locataire_id   UUID           NOT NULL,
    budget_id      UUID           NOT NULL,
    numero         INTEGER        NOT NULL,
    montant_annuel NUMERIC(14, 2) NOT NULL,
    saisie_par     VARCHAR(255)   NOT NULL,
    saisie_le      TIMESTAMPTZ    NOT NULL,
    approuvee_par  VARCHAR(255),
    approuvee_le   TIMESTAMPTZ,
    CONSTRAINT revision_budget_pk PRIMARY KEY (locataire_id, budget_id, numero),
    CONSTRAINT revision_budget_fk FOREIGN KEY (locataire_id, budget_id) REFERENCES finance.budget (locataire_id, id),
    CONSTRAINT revision_budget_numero_ck CHECK (numero >= 1),
    CONSTRAINT revision_budget_montant_ck CHECK (montant_annuel BETWEEN 0 AND 1200000000),
    CONSTRAINT revision_budget_approbation_ck CHECK ((approuvee_par IS NULL) = (approuvee_le IS NULL)),
    -- Séparation des tâches (ADR 0159) : l'auteur d'une révision ne l'approuve pas, même en contournant l'application.
    CONSTRAINT revision_budget_auteur_ck CHECK (approuvee_par IS NULL OR approuvee_par <> saisie_par)
);
CREATE TABLE finance.montant_budget (
    locataire_id UUID           NOT NULL,
    budget_id    UUID           NOT NULL,
    revision     INTEGER        NOT NULL,
    mois         SMALLINT       NOT NULL,
    montant      NUMERIC(12, 2) NOT NULL,
    CONSTRAINT montant_budget_pk PRIMARY KEY (locataire_id, budget_id, revision, mois),
    CONSTRAINT montant_budget_fk FOREIGN KEY (locataire_id, budget_id, revision)
        REFERENCES finance.revision_budget (locataire_id, budget_id, numero),
    CONSTRAINT montant_budget_mois_ck CHECK (mois BETWEEN 1 AND 12),
    CONSTRAINT montant_budget_montant_ck CHECK (montant BETWEEN 0 AND 100000000)
);
CREATE TABLE finance.ecriture (
    locataire_id UUID           NOT NULL,
    id           UUID           NOT NULL,
    site_id      UUID           NOT NULL,
    date_effet   DATE           NOT NULL,
    nature       VARCHAR(16)    NOT NULL,
    montant      NUMERIC(14, 2) NOT NULL,
    devise       CHAR(3)        NOT NULL,
    source       VARCHAR(10)    NOT NULL,
    fait_id      UUID           NOT NULL,
    reference    VARCHAR(40)    NOT NULL,
    commande_id  UUID,
    facture_id   UUID,
    inscrite_par VARCHAR(255)   NOT NULL,
    inscrite_le  TIMESTAMPTZ    NOT NULL,
    CONSTRAINT ecriture_pk PRIMARY KEY (locataire_id, id),
    -- Idempotence des abonnés (ADR 0160) : un fait n'inscrit qu'une écriture par nature et par site.
    CONSTRAINT ecriture_fait_uk UNIQUE (locataire_id, source, fait_id, nature, site_id),
    CONSTRAINT ecriture_nature_ck CHECK (nature IN ('ENGAGEMENT', 'COMPTE_A_PAYER', 'DEBOURS', 'CHARGE_INTERNE', 'AJUSTEMENT')),
    CONSTRAINT ecriture_source_ck CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE')),
    CONSTRAINT ecriture_montant_ck CHECK (montant <> 0 AND (nature <> 'DEBOURS' OR montant > 0)),
    CONSTRAINT ecriture_devise_ck CHECK (devise ~ '^[A-Z]{3}$')
);
CREATE INDEX ecriture_date_ix ON finance.ecriture (locataire_id, date_effet, site_id);
CREATE INDEX ecriture_commande_ix ON finance.ecriture (locataire_id, commande_id) WHERE commande_id IS NOT NULL;
CREATE INDEX ecriture_facture_ix ON finance.ecriture (locataire_id, facture_id) WHERE facture_id IS NOT NULL;
CREATE INDEX facture_commande_ix ON finance.facture (locataire_id, commande_id);
CREATE TABLE finance.previsionnel_saisi (
    locataire_id UUID           NOT NULL,
    site_id      UUID           NOT NULL,
    lundi        DATE           NOT NULL,
    semaine      CHAR(8)        NOT NULL,
    montant      NUMERIC(12, 2) NOT NULL,
    saisi_par    VARCHAR(255)   NOT NULL,
    saisi_le     TIMESTAMPTZ    NOT NULL,
    CONSTRAINT previsionnel_saisi_pk PRIMARY KEY (locataire_id, site_id, lundi, saisi_le),
    CONSTRAINT previsionnel_saisi_lundi_ck CHECK (EXTRACT(ISODOW FROM lundi) = 1),
    CONSTRAINT previsionnel_saisi_montant_ck CHECK (montant BETWEEN 0 AND 10000000)
);
CREATE TABLE finance.parametres_budget (
    locataire_id        UUID          NOT NULL,
    seuil_avertissement NUMERIC(5, 2) NOT NULL,
    seuil_critique      NUMERIC(5, 2) NOT NULL,
    version             BIGINT        NOT NULL,
    modifie_par         VARCHAR(255)  NOT NULL,
    modifie_le          TIMESTAMPTZ   NOT NULL,
    CONSTRAINT parametres_budget_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_budget_seuils_ck CHECK (seuil_avertissement BETWEEN 0 AND 100 AND seuil_critique BETWEEN 0 AND 100
        AND seuil_critique >= seuil_avertissement),
    CONSTRAINT parametres_budget_version_ck CHECK (version >= 1)
);
ALTER TABLE finance.budget ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.budget FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.budget
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.revision_budget ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.revision_budget FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.revision_budget
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.montant_budget ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.montant_budget FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.montant_budget
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.ecriture ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.ecriture FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.ecriture
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.previsionnel_saisi ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.previsionnel_saisi FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.previsionnel_saisi
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.parametres_budget ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.parametres_budget FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.parametres_budget
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON finance.budget, finance.revision_budget TO ${role_application};
GRANT UPDATE (revision_courante, version, modifie_par, modifie_le) ON finance.budget TO ${role_application};
GRANT UPDATE (approuvee_par, approuvee_le) ON finance.revision_budget TO ${role_application};
GRANT SELECT, INSERT ON finance.montant_budget, finance.ecriture, finance.previsionnel_saisi TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON finance.parametres_budget TO ${role_application};
--rollback DROP TABLE finance.parametres_budget, finance.previsionnel_saisi, finance.ecriture, finance.montant_budget, finance.revision_budget, finance.budget;
--rollback DROP INDEX finance.facture_commande_ix;

--changeset vinafood:finance:004-suites-controle-et-budgets
-- VF-41 (EF-43, EF-51 ; ADR 0169). 1) Une ligne de facture n'est portée que par une demande non refusée, garanti en base : la ligne
-- figée d'une demande porte la facture d'origine et un drapeau « en cours » que seul le refus éteint ; l'index unique partiel
-- départage deux préparations simultanées. 2) Pièces jointes d'une demande : métadonnées en ajout seul, binaire au stockage objet sous
-- une clé faite d'identifiants. 3) File de reprise des imputations budgétaires en échec : une par fait, suivi seul modifiable.
-- Les colonnes s'ajoutent ici ; elles sont reprises des demandes, rendues obligatoires et indexées par unicite-demandes.sql, inclus
-- après les jeux de démonstration et de volume dont les lignes figées sont antérieures à cette story.
ALTER TABLE finance.ligne_ajustement ADD COLUMN facture_id UUID;
ALTER TABLE finance.ligne_ajustement ADD COLUMN en_cours BOOLEAN NOT NULL DEFAULT true;
GRANT UPDATE (en_cours) ON finance.ligne_ajustement TO ${role_application};
CREATE TABLE finance.piece_jointe_demande (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    demande_id   UUID         NOT NULL,
    nom          VARCHAR(120) NOT NULL,
    type_media   VARCHAR(40)  NOT NULL,
    taille       INTEGER      NOT NULL,
    empreinte    CHAR(64)     NOT NULL,
    deposee_par  VARCHAR(255) NOT NULL,
    deposee_le   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT piece_jointe_demande_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT piece_jointe_demande_fk FOREIGN KEY (locataire_id, demande_id) REFERENCES finance.demande_ajustement (locataire_id, id),
    CONSTRAINT piece_jointe_demande_type_ck CHECK (type_media IN ('application/pdf', 'image/jpeg', 'image/png')),
    CONSTRAINT piece_jointe_demande_taille_ck CHECK (taille BETWEEN 1 AND 5242880),
    CONSTRAINT piece_jointe_demande_empreinte_ck CHECK (empreinte ~ '^[0-9a-f]{64}$')
);
CREATE INDEX piece_jointe_demande_ix ON finance.piece_jointe_demande (locataire_id, demande_id, deposee_le);
CREATE TABLE finance.imputation_en_echec (
    locataire_id   UUID          NOT NULL,
    id             UUID          NOT NULL,
    genre          VARCHAR(10)   NOT NULL,
    source         VARCHAR(10)   NOT NULL,
    fait_id        UUID          NOT NULL,
    commande_id    UUID,
    reference      VARCHAR(40),
    date_effet     DATE,
    devise         CHAR(3),
    etat           VARCHAR(10)   NOT NULL,
    essais         INTEGER       NOT NULL,
    prochain_essai TIMESTAMPTZ,
    dernier_code   VARCHAR(80)   NOT NULL,
    consignee_le   TIMESTAMPTZ   NOT NULL,
    reprise_le     TIMESTAMPTZ,
    CONSTRAINT imputation_en_echec_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT imputation_en_echec_fait_uk UNIQUE (locataire_id, source, fait_id),
    CONSTRAINT imputation_en_echec_genre_ck CHECK ((genre = 'ACHAT' AND commande_id IS NOT NULL)
        OR (genre = 'ECRITURES' AND reference IS NOT NULL AND date_effet IS NOT NULL AND devise ~ '^[A-Z]{3}$')),
    CONSTRAINT imputation_en_echec_source_ck CHECK (source IN ('COMMANDE', 'RECEPTION', 'FACTURE', 'DEBOURS', 'TRANSFERT', 'DEMANDE')),
    -- Mêmes règles que la boîte d'envoi comptable : un prochain essai tant qu'elle attend, une date de reprise une fois rejouée.
    CONSTRAINT imputation_en_echec_etat_ck CHECK (etat IN ('EN_ATTENTE', 'REPRISE', 'ABANDONNEE') AND essais >= 0
        AND (etat = 'EN_ATTENTE') = (prochain_essai IS NOT NULL) AND (etat = 'REPRISE') = (reprise_le IS NOT NULL))
);
CREATE INDEX imputation_en_echec_dues_ix ON finance.imputation_en_echec (locataire_id, etat, prochain_essai);
CREATE INDEX imputation_en_echec_recentes_ix ON finance.imputation_en_echec (locataire_id, consignee_le DESC, id);
CREATE TABLE finance.ligne_imputation_en_echec (
    locataire_id   UUID           NOT NULL,
    imputation_id  UUID           NOT NULL,
    rang           SMALLINT       NOT NULL,
    site_id        UUID           NOT NULL,
    nature         VARCHAR(15)    NOT NULL,
    montant        NUMERIC(14, 2) NOT NULL,
    CONSTRAINT ligne_imputation_en_echec_pk PRIMARY KEY (locataire_id, imputation_id, rang),
    CONSTRAINT ligne_imputation_en_echec_fk FOREIGN KEY (locataire_id, imputation_id)
        REFERENCES finance.imputation_en_echec (locataire_id, id),
    CONSTRAINT ligne_imputation_en_echec_rang_ck CHECK (rang BETWEEN 1 AND 20)
);
ALTER TABLE finance.piece_jointe_demande ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.piece_jointe_demande FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.piece_jointe_demande
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.imputation_en_echec ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.imputation_en_echec FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.imputation_en_echec
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE finance.ligne_imputation_en_echec ENABLE ROW LEVEL SECURITY;
ALTER TABLE finance.ligne_imputation_en_echec FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON finance.ligne_imputation_en_echec
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON finance.piece_jointe_demande, finance.imputation_en_echec, finance.ligne_imputation_en_echec
    TO ${role_application};
GRANT UPDATE (etat, essais, prochain_essai, dernier_code, reprise_le) ON finance.imputation_en_echec TO ${role_application};
--rollback DROP TABLE finance.ligne_imputation_en_echec, finance.imputation_en_echec, finance.piece_jointe_demande;
--rollback ALTER TABLE finance.ligne_ajustement DROP COLUMN en_cours, DROP COLUMN facture_id;
