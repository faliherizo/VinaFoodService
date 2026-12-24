--liquibase formatted sql

--changeset vinafood:approvisionnement:vf91-reception-par-livraison
-- VF-91 (EF-41, ADR 0203) : une commande se reçoit en une ou plusieurs livraisons. Chaque réception porte son rang (1 pour la
-- première) ; l'unicité passe de la commande au couple (commande, rang). Le reliquat d'une réception attestée est AUCUN (la commande
-- est soldée), ATTENDU (une réception suivante le recevra) ou SOLDE (avec un motif, qui, quand). Les articles qu'attend une réception
-- suivante (le reliquat de la précédente) sont figés à son commencement, en ajout seul.
ALTER TABLE approvisionnement.reception ADD COLUMN rang SMALLINT NOT NULL DEFAULT 1;
ALTER TABLE approvisionnement.reception ADD COLUMN reliquat VARCHAR(10) NOT NULL DEFAULT 'AUCUN';
ALTER TABLE approvisionnement.reception ADD COLUMN reliquat_solde_par VARCHAR(255);
ALTER TABLE approvisionnement.reception ADD COLUMN reliquat_solde_le TIMESTAMPTZ;
ALTER TABLE approvisionnement.reception ADD COLUMN motif_solde VARCHAR(500);
ALTER TABLE approvisionnement.reception DROP CONSTRAINT reception_commande_uk;
ALTER TABLE approvisionnement.reception ADD CONSTRAINT reception_commande_rang_uk UNIQUE (locataire_id, commande_id, rang);
ALTER TABLE approvisionnement.reception ADD CONSTRAINT reception_rang_ck CHECK (rang >= 1);
ALTER TABLE approvisionnement.reception ADD CONSTRAINT reception_reliquat_ck CHECK (reliquat IN ('AUCUN', 'ATTENDU', 'SOLDE')
    AND (reliquat = 'AUCUN' OR etat = 'ATTESTEE')
    AND ((reliquat = 'SOLDE') = (reliquat_solde_par IS NOT NULL AND reliquat_solde_le IS NOT NULL AND motif_solde IS NOT NULL))
    AND (reliquat_solde_par IS NOT NULL OR (reliquat_solde_le IS NULL AND motif_solde IS NULL)));
GRANT UPDATE (reliquat, reliquat_solde_par, reliquat_solde_le, motif_solde) ON approvisionnement.reception TO ${role_application};
CREATE TABLE approvisionnement.article_attendu (
    locataire_id UUID          NOT NULL,
    reception_id UUID          NOT NULL,
    denree_id    UUID          NOT NULL,
    quantite     NUMERIC(8, 3) NOT NULL,
    CONSTRAINT article_attendu_pk PRIMARY KEY (locataire_id, reception_id, denree_id),
    CONSTRAINT article_attendu_reception_fk FOREIGN KEY (locataire_id, reception_id)
        REFERENCES approvisionnement.reception (locataire_id, id),
    CONSTRAINT article_attendu_quantite_ck CHECK (quantite > 0 AND quantite <= 99999)
);
ALTER TABLE approvisionnement.article_attendu ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.article_attendu FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.article_attendu
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON approvisionnement.article_attendu TO ${role_application};
--rollback DROP TABLE approvisionnement.article_attendu;
--rollback REVOKE UPDATE (reliquat, reliquat_solde_par, reliquat_solde_le, motif_solde) ON approvisionnement.reception FROM ${role_application};
--rollback ALTER TABLE approvisionnement.reception DROP CONSTRAINT reception_reliquat_ck;
--rollback ALTER TABLE approvisionnement.reception DROP CONSTRAINT reception_rang_ck;
--rollback ALTER TABLE approvisionnement.reception DROP CONSTRAINT reception_commande_rang_uk;
--rollback ALTER TABLE approvisionnement.reception ADD CONSTRAINT reception_commande_uk UNIQUE (locataire_id, commande_id);
--rollback ALTER TABLE approvisionnement.reception DROP COLUMN motif_solde, DROP COLUMN reliquat_solde_le, DROP COLUMN reliquat_solde_par, DROP COLUMN reliquat, DROP COLUMN rang;

--changeset vinafood:approvisionnement:vf91-reliquat-solde-seul splitStatements:false
-- ADR 0130, 0203 : une réception attestée reste figée ; seul son reliquat attendu peut être soldé (ATTENDU → SOLDE), une fois, sans
-- toucher à son attestation. Droits de l'appelant, sous la RLS de sa transaction.
CREATE OR REPLACE FUNCTION approvisionnement.reception_transition() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF OLD.etat <> 'EN_COURS' AND NOT (OLD.reliquat = 'ATTENDU' AND NEW.reliquat = 'SOLDE' AND NEW.etat = OLD.etat
            AND NEW.attestee_par = OLD.attestee_par AND NEW.attestee_le = OLD.attestee_le) THEN
        RAISE EXCEPTION 'approvisionnement.reception : une réception attestée est figée' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;
--rollback CREATE OR REPLACE FUNCTION approvisionnement.reception_transition() RETURNS TRIGGER LANGUAGE plpgsql SET search_path = pg_catalog, pg_temp AS $$ BEGIN IF OLD.etat <> 'EN_COURS' THEN RAISE EXCEPTION 'approvisionnement.reception : une réception attestée est figée' USING ERRCODE = '23514'; END IF; RETURN NEW; END; $$;

--changeset vinafood:approvisionnement:vf91-constat-lieu-et-substitut
-- VF-91 (EF-39, EF-41, EF-42) : le constat porte le lieu de stockage du lot (module organisation, référence logique ; il exige une
-- péremption ou un numéro de lot) et, pour une substitution par une autre denrée, le produit choisi chez le fournisseur, figé au
-- constat : denrée, nom, unité principale, article, code, format, facteur et prix convenu (tous présents ou tous absents).
ALTER TABLE approvisionnement.constat_reception ADD COLUMN lieu_id UUID;
ALTER TABLE approvisionnement.constat_reception ADD COLUMN substitut_denree_id UUID;
ALTER TABLE approvisionnement.constat_reception ADD COLUMN substitut_nom VARCHAR(150);
ALTER TABLE approvisionnement.constat_reception ADD COLUMN substitut_unite_id UUID;
ALTER TABLE approvisionnement.constat_reception ADD COLUMN substitut_article_id UUID;
ALTER TABLE approvisionnement.constat_reception ADD COLUMN substitut_code_produit VARCHAR(60);
ALTER TABLE approvisionnement.constat_reception ADD COLUMN substitut_format VARCHAR(120);
ALTER TABLE approvisionnement.constat_reception ADD COLUMN substitut_facteur NUMERIC(14, 6);
ALTER TABLE approvisionnement.constat_reception ADD COLUMN substitut_prix NUMERIC(14, 4);
ALTER TABLE approvisionnement.constat_reception ADD CONSTRAINT constat_reception_lieu_ck
    CHECK (lieu_id IS NULL OR peremption_le IS NOT NULL OR numero_lot IS NOT NULL);
ALTER TABLE approvisionnement.constat_reception ADD CONSTRAINT constat_reception_substitut_ck
    CHECK ((substitut_denree_id IS NULL) = (substitut_nom IS NULL) AND (substitut_denree_id IS NULL) = (substitut_unite_id IS NULL)
        AND (substitut_denree_id IS NULL) = (substitut_article_id IS NULL)
        AND (substitut_denree_id IS NULL) = (substitut_code_produit IS NULL)
        AND (substitut_denree_id IS NULL) = (substitut_format IS NULL)
        AND (substitut_denree_id IS NULL) = (substitut_facteur IS NULL)
        AND (substitut_denree_id IS NULL) = (substitut_prix IS NULL)
        AND (substitut_denree_id IS NULL OR substitution IS NOT NULL)
        AND (substitut_facteur IS NULL OR substitut_facteur > 0) AND (substitut_prix IS NULL OR substitut_prix > 0));
--rollback ALTER TABLE approvisionnement.constat_reception DROP CONSTRAINT constat_reception_substitut_ck, DROP CONSTRAINT constat_reception_lieu_ck, DROP COLUMN substitut_prix, DROP COLUMN substitut_facteur, DROP COLUMN substitut_format, DROP COLUMN substitut_code_produit, DROP COLUMN substitut_article_id, DROP COLUMN substitut_unite_id, DROP COLUMN substitut_nom, DROP COLUMN substitut_denree_id, DROP COLUMN lieu_id;

--changeset vinafood:approvisionnement:vf91-photo-constat splitStatements:false
-- VF-91 (EF-39, ADR 0203) : photos de non-conformité, en ajout seul ; le binaire est au stockage du socle sous une clé faite des seuls
-- identifiants. Aucune photo ne s'ajoute à une réception attestée, ni au-delà de trois par article : la réception est verrouillée
-- avant le compte, ce qui sérialise deux dépôts simultanés (défense en profondeur, droits de l'appelant sous sa RLS).
CREATE TABLE approvisionnement.photo_constat (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    reception_id UUID         NOT NULL,
    denree_id    UUID         NOT NULL,
    type_media   VARCHAR(20)  NOT NULL,
    taille       INTEGER      NOT NULL,
    empreinte    CHAR(64)     NOT NULL,
    deposee_par  VARCHAR(255) NOT NULL,
    deposee_le   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT photo_constat_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT photo_constat_reception_fk FOREIGN KEY (locataire_id, reception_id)
        REFERENCES approvisionnement.reception (locataire_id, id),
    CONSTRAINT photo_constat_type_ck CHECK (type_media IN ('image/jpeg', 'image/png')),
    CONSTRAINT photo_constat_taille_ck CHECK (taille BETWEEN 1 AND 5242880)
);
CREATE INDEX photo_constat_article_ix ON approvisionnement.photo_constat (locataire_id, reception_id, denree_id);
ALTER TABLE approvisionnement.photo_constat ENABLE ROW LEVEL SECURITY;
ALTER TABLE approvisionnement.photo_constat FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON approvisionnement.photo_constat
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON approvisionnement.photo_constat TO ${role_application};
CREATE FUNCTION approvisionnement.photo_constat_ouverte() RETURNS TRIGGER LANGUAGE plpgsql
    SET search_path = pg_catalog, pg_temp AS $$
DECLARE
    etat_reception VARCHAR(20);
BEGIN
    SELECT r.etat INTO etat_reception FROM approvisionnement.reception r
        WHERE r.locataire_id = NEW.locataire_id AND r.id = NEW.reception_id FOR UPDATE;
    IF etat_reception <> 'EN_COURS' THEN
        RAISE EXCEPTION 'approvisionnement.photo_constat : la réception est attestée' USING ERRCODE = '23514';
    END IF;
    IF (SELECT count(*) FROM approvisionnement.photo_constat p WHERE p.locataire_id = NEW.locataire_id
            AND p.reception_id = NEW.reception_id AND p.denree_id = NEW.denree_id) >= 3 THEN
        RAISE EXCEPTION 'approvisionnement.photo_constat : trois photos au plus par article' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER photo_constat_ouverte BEFORE INSERT ON approvisionnement.photo_constat
    FOR EACH ROW EXECUTE FUNCTION approvisionnement.photo_constat_ouverte();
--rollback DROP TRIGGER photo_constat_ouverte ON approvisionnement.photo_constat; DROP FUNCTION approvisionnement.photo_constat_ouverte(); DROP TABLE approvisionnement.photo_constat;
