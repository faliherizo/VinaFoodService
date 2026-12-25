--liquibase formatted sql

--changeset vinafood:approvisionnement:vf92-cycle-de-vie-commandes
-- VF-92 (EF-36, EF-37, ADR 0206) : une commande se confirme (origine interne ou fournisseur), s'annule avec un motif, et son bon
-- envoyé change par avenants numérotés (1 à 99). L'échec définitif de l'envoi est daté par canal (courriel, API), sur une commande
-- envoyée seulement. Les avenants et leurs lignes changées (avant, après) sont en ajout seul.
ALTER TABLE approvisionnement.commande DROP CONSTRAINT commande_etat_ck;
ALTER TABLE approvisionnement.commande ADD CONSTRAINT commande_etat_ck
    CHECK (etat IN ('BROUILLON', 'A_VALIDER', 'ENVOYEE', 'CONFIRMEE', 'ANNULEE'));
ALTER TABLE approvisionnement.commande DROP CONSTRAINT commande_envoi_ck;
ALTER TABLE approvisionnement.commande ADD CONSTRAINT commande_envoi_ck CHECK (CASE
    WHEN etat IN ('ENVOYEE', 'CONFIRMEE') THEN envoyee_le IS NOT NULL
    WHEN etat IN ('BROUILLON', 'A_VALIDER') THEN envoyee_le IS NULL
    ELSE TRUE END);
ALTER TABLE approvisionnement.commande ADD COLUMN avenant SMALLINT NOT NULL DEFAULT 0;
ALTER TABLE approvisionnement.commande ADD COLUMN confirmee_par VARCHAR(255);
ALTER TABLE approvisionnement.commande ADD COLUMN confirmee_le TIMESTAMPTZ;
ALTER TABLE approvisionnement.commande ADD COLUMN confirmation_origine VARCHAR(12);
ALTER TABLE approvisionnement.commande ADD COLUMN annulee_par VARCHAR(255);
ALTER TABLE approvisionnement.commande ADD COLUMN annulee_le TIMESTAMPTZ;
ALTER TABLE approvisionnement.commande ADD COLUMN motif_annulation VARCHAR(500);
ALTER TABLE approvisionnement.commande ADD COLUMN echec_courriel_le TIMESTAMPTZ;
ALTER TABLE approvisionnement.commande ADD COLUMN echec_api_le TIMESTAMPTZ;
ALTER TABLE approvisionnement.commande ADD CONSTRAINT commande_avenant_ck CHECK (avenant BETWEEN 0 AND 99);
ALTER TABLE approvisionnement.commande ADD CONSTRAINT commande_confirmation_ck CHECK (
    (confirmee_par IS NULL) = (confirmee_le IS NULL) AND (confirmee_par IS NULL) = (confirmation_origine IS NULL)
    AND (confirmation_origine IS NULL OR confirmation_origine IN ('INTERNE', 'FOURNISSEUR'))
    AND (etat <> 'CONFIRMEE' OR confirmee_par IS NOT NULL)
    AND (confirmee_par IS NULL OR etat IN ('CONFIRMEE', 'ANNULEE')));
ALTER TABLE approvisionnement.commande ADD CONSTRAINT commande_annulation_ck CHECK (
    (etat = 'ANNULEE') = (annulee_par IS NOT NULL) AND (annulee_par IS NULL) = (annulee_le IS NULL)
    AND (annulee_par IS NULL) = (motif_annulation IS NULL));
ALTER TABLE approvisionnement.commande ADD CONSTRAINT commande_echec_envoi_ck CHECK (
    (echec_courriel_le IS NULL AND echec_api_le IS NULL) OR etat = 'ENVOYEE');
GRANT UPDATE (avenant, confirmee_par, confirmee_le, confirmation_origine, annulee_par, annulee_le, motif_annulation,
    echec_courriel_le, echec_api_le) ON approvisionnement.commande TO ${role_application};
CREATE TABLE approvisionnement.avenant_commande (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    commande_id  UUID         NOT NULL,
    numero       SMALLINT     NOT NULL,
    motif        VARCHAR(500) NOT NULL,
    emis_par     VARCHAR(255) NOT NULL,
    emis_le      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT avenant_commande_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT avenant_commande_numero_uk UNIQUE (locataire_id, commande_id, numero),
    CONSTRAINT avenant_commande_commande_fk FOREIGN KEY (locataire_id, commande_id)
        REFERENCES approvisionnement.commande (locataire_id, id),
    CONSTRAINT avenant_commande_numero_ck CHECK (numero BETWEEN 1 AND 99 AND length(btrim(motif)) > 0)
);
CREATE TABLE approvisionnement.ligne_avenant (
    locataire_id UUID          NOT NULL,
    avenant_id   UUID          NOT NULL,
    denree_id    UUID          NOT NULL,
    avant        NUMERIC(8, 3) NOT NULL,
    apres        NUMERIC(8, 3) NOT NULL,
    CONSTRAINT ligne_avenant_pk PRIMARY KEY (locataire_id, avenant_id, denree_id),
    CONSTRAINT ligne_avenant_avenant_fk FOREIGN KEY (locataire_id, avenant_id)
        REFERENCES approvisionnement.avenant_commande (locataire_id, id),
    CONSTRAINT ligne_avenant_quantites_ck CHECK (avant BETWEEN 0 AND 99999 AND apres BETWEEN 0 AND 99999 AND avant <> apres)
);
ALTER TABLE approvisionnement.avenant_commande ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.avenant_commande FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.avenant_commande
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE approvisionnement.ligne_avenant ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.ligne_avenant FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.ligne_avenant
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON approvisionnement.avenant_commande, approvisionnement.ligne_avenant TO ${role_application};
--rollback DROP TABLE approvisionnement.ligne_avenant;
--rollback DROP TABLE approvisionnement.avenant_commande;
--rollback REVOKE UPDATE (avenant, confirmee_par, confirmee_le, confirmation_origine, annulee_par, annulee_le, motif_annulation, echec_courriel_le, echec_api_le) ON approvisionnement.commande FROM ${role_application};
--rollback ALTER TABLE approvisionnement.commande DROP CONSTRAINT commande_echec_envoi_ck, DROP CONSTRAINT commande_annulation_ck, DROP CONSTRAINT commande_confirmation_ck, DROP CONSTRAINT commande_avenant_ck;
--rollback ALTER TABLE approvisionnement.commande DROP COLUMN echec_api_le, DROP COLUMN echec_courriel_le, DROP COLUMN motif_annulation, DROP COLUMN annulee_le, DROP COLUMN annulee_par, DROP COLUMN confirmation_origine, DROP COLUMN confirmee_le, DROP COLUMN confirmee_par, DROP COLUMN avenant;
--rollback ALTER TABLE approvisionnement.commande DROP CONSTRAINT commande_envoi_ck;
--rollback ALTER TABLE approvisionnement.commande ADD CONSTRAINT commande_envoi_ck CHECK ((etat = 'ENVOYEE') = (envoyee_le IS NOT NULL));
--rollback ALTER TABLE approvisionnement.commande DROP CONSTRAINT commande_etat_ck;
--rollback ALTER TABLE approvisionnement.commande ADD CONSTRAINT commande_etat_ck CHECK (etat IN ('BROUILLON', 'A_VALIDER', 'ENVOYEE'));

--changeset vinafood:approvisionnement:vf92-transitions-et-avenants splitStatements:false
-- ADR 0206 : défense en profondeur. Transitions permises : BROUILLON → A_VALIDER → ENVOYEE, A_VALIDER → BROUILLON (retour),
-- ENVOYEE → CONFIRMEE, ENVOYEE | CONFIRMEE → ENVOYEE (avenant), toute commande non annulée → ANNULEE ; une commande annulée ne
-- change plus ; le numéro d'avenant ne fait que croître d'un. Les lignes d'une commande qui n'est pas un brouillon ne changent que
-- pour prendre la quantité « après » du dernier avenant de la même denrée. Droits de l'appelant, sous la RLS de sa transaction.
CREATE OR REPLACE FUNCTION approvisionnement.commande_transition() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF NOT ((OLD.etat = 'BROUILLON' AND NEW.etat IN ('BROUILLON', 'A_VALIDER', 'ANNULEE'))
            OR (OLD.etat = 'A_VALIDER' AND NEW.etat IN ('BROUILLON', 'ENVOYEE', 'ANNULEE'))
            OR (OLD.etat = 'ENVOYEE' AND NEW.etat IN ('ENVOYEE', 'CONFIRMEE', 'ANNULEE'))
            OR (OLD.etat = 'CONFIRMEE' AND NEW.etat IN ('ENVOYEE', 'ANNULEE'))) THEN
        RAISE EXCEPTION 'approvisionnement.commande : passage % → % refusé', OLD.etat, NEW.etat USING ERRCODE = '23514';
    END IF;
    IF NEW.avenant NOT IN (OLD.avenant, OLD.avenant + 1) THEN
        RAISE EXCEPTION 'approvisionnement.commande : avenant % → % refusé', OLD.avenant, NEW.avenant USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;
CREATE OR REPLACE FUNCTION approvisionnement.ligne_commande_figee() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF EXISTS (SELECT 1 FROM approvisionnement.commande c WHERE c.locataire_id = NEW.locataire_id AND c.id = NEW.commande_id
            AND c.etat <> 'BROUILLON')
        AND NOT EXISTS (SELECT 1 FROM approvisionnement.commande c
            JOIN approvisionnement.avenant_commande a ON a.locataire_id = c.locataire_id AND a.commande_id = c.id AND a.numero = c.avenant
            JOIN approvisionnement.ligne_avenant l ON l.locataire_id = a.locataire_id AND l.avenant_id = a.id
            WHERE c.locataire_id = NEW.locataire_id AND c.id = NEW.commande_id AND c.etat IN ('ENVOYEE', 'CONFIRMEE')
              AND l.denree_id = NEW.denree_id AND l.avant = OLD.commandee AND l.apres = NEW.commandee) THEN
        RAISE EXCEPTION 'approvisionnement.ligne_commande : les lignes d''une commande soumise ou envoyée ne changent que par avenant'
            USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;
--rollback CREATE OR REPLACE FUNCTION approvisionnement.ligne_commande_figee() RETURNS TRIGGER LANGUAGE plpgsql SET search_path = pg_catalog, pg_temp AS $$ BEGIN IF EXISTS (SELECT 1 FROM approvisionnement.commande c WHERE c.locataire_id = NEW.locataire_id AND c.id = NEW.commande_id AND c.etat <> 'BROUILLON') THEN RAISE EXCEPTION 'approvisionnement.ligne_commande : les lignes d''une commande soumise ou envoyée sont figées' USING ERRCODE = '23514'; END IF; RETURN NEW; END; $$;
--rollback CREATE OR REPLACE FUNCTION approvisionnement.commande_transition() RETURNS TRIGGER LANGUAGE plpgsql SET search_path = pg_catalog, pg_temp AS $$ BEGIN IF NOT (OLD.etat = NEW.etat AND OLD.etat = 'BROUILLON' OR (OLD.etat = 'BROUILLON' AND NEW.etat = 'A_VALIDER') OR (OLD.etat = 'A_VALIDER' AND NEW.etat IN ('BROUILLON', 'ENVOYEE'))) THEN RAISE EXCEPTION 'approvisionnement.commande : passage % → % refusé', OLD.etat, NEW.etat USING ERRCODE = '23514'; END IF; RETURN NEW; END; $$;
