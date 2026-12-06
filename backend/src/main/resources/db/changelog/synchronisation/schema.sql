--liquibase formatted sql

--changeset vinafood:synchronisation:001-journal-et-parametres
-- VF-15 (EF-38, EF-58, ENF-15 ; ADR 0102, 0153) : journal d'idempotence des saisies de la tablette rejouées et appliquées, clé
-- (tenant, identifiant généré par le client) ; une saisie refusée ou en conflit n'y laisse rien (l'unité de travail est annulée).
-- Aucune donnée de la saisie n'y est conservée : seulement son type, son auteur (sujet) et ses instants. Paramètres du tenant :
-- durée de vie hors ligne des données d'un site (1 à 720 heures ; 72 heures sans ligne). Ajout seul pour le rôle applicatif.
CREATE SCHEMA IF NOT EXISTS synchronisation;
CREATE TABLE synchronisation.operation (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    type         VARCHAR(30)  NOT NULL,
    auteur       VARCHAR(255) NOT NULL,
    saisie_le    TIMESTAMPTZ  NOT NULL,
    recue_le     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT operation_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT operation_type_ck CHECK (type IN ('CONSTAT_RECEPTION', 'COMPTE_INVENTAIRE'))
);
CREATE INDEX operation_recue_ix ON synchronisation.operation (locataire_id, recue_le);
CREATE TABLE synchronisation.parametres (
    locataire_id            UUID    NOT NULL,
    duree_hors_ligne_heures INTEGER NOT NULL,
    CONSTRAINT parametres_pk PRIMARY KEY (locataire_id),
    CONSTRAINT parametres_duree_ck CHECK (duree_hors_ligne_heures BETWEEN 1 AND 720)
);
ALTER TABLE synchronisation.operation ENABLE ROW LEVEL SECURITY;
ALTER TABLE synchronisation.operation FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON synchronisation.operation
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE synchronisation.parametres ENABLE ROW LEVEL SECURITY;
ALTER TABLE synchronisation.parametres FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON synchronisation.parametres
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT USAGE ON SCHEMA synchronisation TO ${role_application};
GRANT SELECT, INSERT ON synchronisation.operation TO ${role_application};
GRANT SELECT ON synchronisation.parametres TO ${role_application};
--rollback DROP SCHEMA synchronisation CASCADE;
