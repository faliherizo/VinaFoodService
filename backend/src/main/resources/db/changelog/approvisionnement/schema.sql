--liquibase formatted sql

--changeset vinafood:approvisionnement:001-commandes
-- VF-09 (EF-36, EF-37, ADR 0122) : commandes d'un site à un fournisseur, préparées depuis les besoins calculés (rien du calcul n'est
-- enregistré, sauf l'instantané de chaque ligne), validées par une autre personne puis envoyées ; canal d'envoi des bons par
-- fournisseur ; compteur des numéros par tenant et par année. Site, fournisseur, denrée, article : références logiques (aucune clé
-- étrangère entre modules). Les écritures versionnées sont des mises à jour conditionnelles sur la version lue (ADR 0040).
CREATE SCHEMA IF NOT EXISTS approvisionnement;
CREATE TABLE approvisionnement.commande (
    locataire_id       UUID          NOT NULL,
    id                 UUID          NOT NULL,
    numero             VARCHAR(20)   NOT NULL,
    site_id            UUID          NOT NULL,
    fournisseur_id     UUID          NOT NULL,
    periode_du         DATE          NOT NULL,
    periode_au         DATE          NOT NULL,
    livraison_le       DATE          NOT NULL,
    etat               VARCHAR(20)   NOT NULL,
    version            BIGINT        NOT NULL,
    prepare_par        VARCHAR(255)  NOT NULL,
    prepare_le         TIMESTAMPTZ   NOT NULL,
    modifie_par        VARCHAR(255)  NOT NULL,
    modifie_le         TIMESTAMPTZ   NOT NULL,
    soumis_par         VARCHAR(255),
    soumis_le          TIMESTAMPTZ,
    decide_par         VARCHAR(255),
    decide_le          TIMESTAMPTZ,
    commentaire_retour VARCHAR(2000),
    envoyee_le         TIMESTAMPTZ,
    CONSTRAINT commande_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT commande_numero_uk UNIQUE (locataire_id, numero),
    CONSTRAINT commande_etat_ck CHECK (etat IN ('BROUILLON', 'A_VALIDER', 'ENVOYEE')),
    CONSTRAINT commande_periode_ck CHECK (periode_au >= periode_du AND periode_au - periode_du < 31),
    CONSTRAINT commande_version_ck CHECK (version >= 0),
    CONSTRAINT commande_envoi_ck CHECK ((etat = 'ENVOYEE') = (envoyee_le IS NOT NULL))
);
CREATE INDEX commande_recentes_ix ON approvisionnement.commande (locataire_id, prepare_le DESC, id);
CREATE INDEX commande_attente_ix ON approvisionnement.commande (locataire_id, site_id, etat, livraison_le);
CREATE INDEX commande_fournisseur_ix ON approvisionnement.commande (locataire_id, fournisseur_id, etat);
CREATE TABLE approvisionnement.ligne_commande (
    locataire_id UUID           NOT NULL,
    commande_id  UUID           NOT NULL,
    denree_id    UUID           NOT NULL,
    denree_nom   VARCHAR(150)   NOT NULL,
    unite_id     UUID           NOT NULL,
    article_id   UUID           NOT NULL,
    code_produit VARCHAR(40)    NOT NULL,
    format       VARCHAR(100)   NOT NULL,
    facteur      NUMERIC(13, 6) NOT NULL,
    besoin_menus NUMERIC(15, 3) NOT NULL,
    stock        NUMERIC(15, 3) NOT NULL,
    en_attente   NUMERIC(15, 3) NOT NULL,
    proposee     NUMERIC(8, 3)  NOT NULL,
    commandee    NUMERIC(8, 3)  NOT NULL,
    prix         NUMERIC(14, 4) NOT NULL,
    CONSTRAINT ligne_commande_pk PRIMARY KEY (locataire_id, commande_id, denree_id),
    CONSTRAINT ligne_commande_commande_fk FOREIGN KEY (locataire_id, commande_id)
        REFERENCES approvisionnement.commande (locataire_id, id),
    CONSTRAINT ligne_commande_quantites_ck CHECK (facteur > 0 AND prix > 0 AND proposee >= 0 AND commandee >= 0
        AND commandee <= 99999 AND besoin_menus >= 0 AND stock >= 0 AND en_attente >= 0)
);
CREATE TABLE approvisionnement.canal_fournisseur (
    locataire_id   UUID         NOT NULL,
    fournisseur_id UUID         NOT NULL,
    courriel       VARCHAR(254),
    version        BIGINT       NOT NULL,
    modifie_par    VARCHAR(255) NOT NULL,
    modifie_le     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT canal_fournisseur_pk PRIMARY KEY (locataire_id, fournisseur_id),
    CONSTRAINT canal_fournisseur_version_ck CHECK (version >= 1)
);
CREATE TABLE approvisionnement.compteur_commande (
    locataire_id UUID    NOT NULL,
    annee        INTEGER NOT NULL,
    dernier      INTEGER NOT NULL,
    CONSTRAINT compteur_commande_pk PRIMARY KEY (locataire_id, annee),
    CONSTRAINT compteur_commande_ck CHECK (annee BETWEEN 2000 AND 9999 AND dernier BETWEEN 1 AND 999999)
);
ALTER TABLE approvisionnement.commande ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.commande FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.commande
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE approvisionnement.ligne_commande ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.ligne_commande FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.ligne_commande
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE approvisionnement.canal_fournisseur ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.canal_fournisseur FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.canal_fournisseur
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE approvisionnement.compteur_commande ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.compteur_commande FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.compteur_commande
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA approvisionnement TO ${role_application};
GRANT SELECT, INSERT ON approvisionnement.commande, approvisionnement.ligne_commande, approvisionnement.canal_fournisseur,
    approvisionnement.compteur_commande TO ${role_application};
GRANT UPDATE (etat, version, modifie_par, modifie_le, soumis_par, soumis_le, decide_par, decide_le, commentaire_retour, envoyee_le)
    ON approvisionnement.commande TO ${role_application};
GRANT UPDATE (commandee) ON approvisionnement.ligne_commande TO ${role_application};
GRANT UPDATE (courriel, version, modifie_par, modifie_le) ON approvisionnement.canal_fournisseur TO ${role_application};
GRANT UPDATE (dernier) ON approvisionnement.compteur_commande TO ${role_application};
--rollback DROP SCHEMA approvisionnement CASCADE;

--changeset vinafood:approvisionnement:002-bon-fige splitStatements:false
-- ADR 0122 : défense en profondeur. Une commande ne passe que de BROUILLON à A_VALIDER, puis à BROUILLON (retour) ou à ENVOYEE ;
-- une commande envoyée ne change plus d'état. Les quantités d'une commande qui n'est pas un brouillon sont figées. Les fonctions
-- s'exécutent avec les droits de l'appelant, sous la RLS de sa transaction.
CREATE FUNCTION approvisionnement.commande_transition() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF NOT (OLD.etat = NEW.etat AND OLD.etat = 'BROUILLON' OR (OLD.etat = 'BROUILLON' AND NEW.etat = 'A_VALIDER')
            OR (OLD.etat = 'A_VALIDER' AND NEW.etat IN ('BROUILLON', 'ENVOYEE'))) THEN
        RAISE EXCEPTION 'approvisionnement.commande : passage % → % refusé', OLD.etat, NEW.etat USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER commande_transition BEFORE UPDATE ON approvisionnement.commande
    FOR EACH ROW EXECUTE FUNCTION approvisionnement.commande_transition();
CREATE FUNCTION approvisionnement.ligne_commande_figee() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF EXISTS (SELECT 1 FROM approvisionnement.commande c WHERE c.locataire_id = NEW.locataire_id AND c.id = NEW.commande_id
            AND c.etat <> 'BROUILLON') THEN
        RAISE EXCEPTION 'approvisionnement.ligne_commande : les lignes d''une commande soumise ou envoyée sont figées'
            USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER ligne_commande_figee BEFORE UPDATE ON approvisionnement.ligne_commande
    FOR EACH ROW EXECUTE FUNCTION approvisionnement.ligne_commande_figee();
--rollback DROP TRIGGER ligne_commande_figee ON approvisionnement.ligne_commande; DROP TRIGGER commande_transition ON approvisionnement.commande; DROP FUNCTION approvisionnement.ligne_commande_figee(); DROP FUNCTION approvisionnement.commande_transition();

--changeset vinafood:approvisionnement:003-receptions
-- VF-10 (EF-39 à EF-42, ADR 0130) : réception d'une commande envoyée (une au plus par commande), constats des articles livrés en
-- ajout seul (chaque saisie ajoute un rang, le dernier fait foi), retours et demande de remboursement figés à l'attestation. Le rôle
-- applicatif n'a que SELECT et INSERT sur les constats, les retours et les demandes ; seul l'en-tête de la réception suit sa version.
-- Motif de retour : valeur du catalogue désigné par le tenant (référence logique). Denrées : références logiques.
CREATE TABLE approvisionnement.reception (
    locataire_id  UUID         NOT NULL,
    id            UUID         NOT NULL,
    commande_id   UUID         NOT NULL,
    bon_livraison VARCHAR(40)  NOT NULL,
    livree_le     DATE         NOT NULL,
    etat          VARCHAR(20)  NOT NULL,
    version       BIGINT       NOT NULL,
    commencee_par VARCHAR(255) NOT NULL,
    commencee_le  TIMESTAMPTZ  NOT NULL,
    modifie_par   VARCHAR(255) NOT NULL,
    modifie_le    TIMESTAMPTZ  NOT NULL,
    attestee_par  VARCHAR(255),
    attestee_le   TIMESTAMPTZ,
    CONSTRAINT reception_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT reception_commande_uk UNIQUE (locataire_id, commande_id),
    CONSTRAINT reception_commande_fk FOREIGN KEY (locataire_id, commande_id) REFERENCES approvisionnement.commande (locataire_id, id),
    CONSTRAINT reception_etat_ck CHECK (etat IN ('EN_COURS', 'ATTESTEE')),
    CONSTRAINT reception_version_ck CHECK (version >= 0),
    CONSTRAINT reception_attestation_ck CHECK ((etat = 'ATTESTEE') = (attestee_le IS NOT NULL AND attestee_par IS NOT NULL))
);
CREATE TABLE approvisionnement.constat_reception (
    locataire_id          UUID           NOT NULL,
    reception_id          UUID           NOT NULL,
    denree_id             UUID           NOT NULL,
    rang                  INTEGER        NOT NULL,
    quantite_livree       NUMERIC(8, 3)  NOT NULL,
    quantite_retournee    NUMERIC(8, 3)  NOT NULL,
    motif_retour_id       UUID,
    substitution          VARCHAR(200),
    prix_substitution     NUMERIC(14, 4),
    substitution_acceptee BOOLEAN,
    peremption_le         DATE,
    saisi_par             VARCHAR(255)   NOT NULL,
    saisi_le              TIMESTAMPTZ    NOT NULL,
    CONSTRAINT constat_reception_pk PRIMARY KEY (locataire_id, reception_id, denree_id, rang),
    CONSTRAINT constat_reception_reception_fk FOREIGN KEY (locataire_id, reception_id)
        REFERENCES approvisionnement.reception (locataire_id, id),
    CONSTRAINT constat_reception_quantites_ck CHECK (rang >= 1 AND quantite_livree BETWEEN 0 AND 99999
        AND quantite_retournee >= 0 AND quantite_retournee <= quantite_livree),
    CONSTRAINT constat_reception_retour_ck CHECK ((quantite_retournee > 0) = (motif_retour_id IS NOT NULL)),
    CONSTRAINT constat_reception_substitution_ck CHECK ((substitution IS NULL) = (substitution_acceptee IS NULL)
        AND (substitution IS NOT NULL OR prix_substitution IS NULL) AND (prix_substitution IS NULL OR prix_substitution > 0)
        AND (substitution_acceptee IS NOT FALSE OR quantite_retournee = quantite_livree))
);
CREATE TABLE approvisionnement.demande_remboursement (
    locataire_id UUID          NOT NULL,
    id           UUID          NOT NULL,
    reception_id UUID          NOT NULL,
    numero       VARCHAR(20)   NOT NULL,
    montant      NUMERIC(14, 2) NOT NULL,
    emise_par    VARCHAR(255)  NOT NULL,
    emise_le     TIMESTAMPTZ   NOT NULL,
    CONSTRAINT demande_remboursement_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT demande_remboursement_reception_uk UNIQUE (locataire_id, reception_id),
    CONSTRAINT demande_remboursement_numero_uk UNIQUE (locataire_id, numero),
    CONSTRAINT demande_remboursement_reception_fk FOREIGN KEY (locataire_id, reception_id)
        REFERENCES approvisionnement.reception (locataire_id, id),
    CONSTRAINT demande_remboursement_montant_ck CHECK (montant > 0)
);
CREATE TABLE approvisionnement.retour (
    locataire_id    UUID           NOT NULL,
    demande_id      UUID           NOT NULL,
    denree_id       UUID           NOT NULL,
    denree_nom      VARCHAR(150)   NOT NULL,
    motif_retour_id UUID           NOT NULL,
    quantite        NUMERIC(8, 3)  NOT NULL,
    prix            NUMERIC(14, 4) NOT NULL,
    montant         NUMERIC(14, 2) NOT NULL,
    CONSTRAINT retour_pk PRIMARY KEY (locataire_id, demande_id, denree_id),
    CONSTRAINT retour_demande_fk FOREIGN KEY (locataire_id, demande_id)
        REFERENCES approvisionnement.demande_remboursement (locataire_id, id),
    CONSTRAINT retour_quantites_ck CHECK (quantite > 0 AND prix > 0 AND montant >= 0)
);
ALTER TABLE approvisionnement.reception ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.reception FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.reception
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE approvisionnement.constat_reception ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.constat_reception FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.constat_reception
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE approvisionnement.demande_remboursement ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.demande_remboursement FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.demande_remboursement
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE approvisionnement.retour ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.retour FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.retour
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON approvisionnement.reception, approvisionnement.constat_reception, approvisionnement.demande_remboursement,
    approvisionnement.retour TO ${role_application};
GRANT UPDATE (etat, version, modifie_par, modifie_le, attestee_par, attestee_le) ON approvisionnement.reception TO ${role_application};
--rollback DROP TABLE approvisionnement.retour; DROP TABLE approvisionnement.demande_remboursement; DROP TABLE approvisionnement.constat_reception; DROP TABLE approvisionnement.reception;

--changeset vinafood:approvisionnement:004-reception-attestee-figee splitStatements:false
-- ADR 0130 : défense en profondeur. Une réception passe de EN_COURS à EN_COURS (constat) ou à ATTESTEE, jamais au-delà ; aucun
-- constat ne s'ajoute à une réception attestée. Droits de l'appelant, sous la RLS de sa transaction.
CREATE FUNCTION approvisionnement.reception_transition() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF OLD.etat <> 'EN_COURS' THEN
        RAISE EXCEPTION 'approvisionnement.reception : une réception attestée est figée' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER reception_transition BEFORE UPDATE ON approvisionnement.reception
    FOR EACH ROW EXECUTE FUNCTION approvisionnement.reception_transition();
CREATE FUNCTION approvisionnement.constat_reception_ouverte() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF EXISTS (SELECT 1 FROM approvisionnement.reception r WHERE r.locataire_id = NEW.locataire_id AND r.id = NEW.reception_id
            AND r.etat <> 'EN_COURS') THEN
        RAISE EXCEPTION 'approvisionnement.constat_reception : la réception est attestée' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER constat_reception_ouverte BEFORE INSERT ON approvisionnement.constat_reception
    FOR EACH ROW EXECUTE FUNCTION approvisionnement.constat_reception_ouverte();
--rollback DROP TRIGGER constat_reception_ouverte ON approvisionnement.constat_reception; DROP TRIGGER reception_transition ON approvisionnement.reception; DROP FUNCTION approvisionnement.constat_reception_ouverte(); DROP FUNCTION approvisionnement.reception_transition();
