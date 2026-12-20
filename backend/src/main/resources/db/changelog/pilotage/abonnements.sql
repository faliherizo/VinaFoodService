--liquibase formatted sql

--changeset vinafood:pilotage:004-abonnements-avis-alertes
-- VF-50 (EF-47 ; ADR 0178) : abonnements aux alertes métier et avis dans l'application. Un abonné est une personne (son sujet,
-- jamais son nom) ou un rôle du tenant (référence logique vers identite, sans clé étrangère entre modules) ; une cible est un type
-- d'alerte pour un site ou pour tous les sites (site nul). Un avis par alerte et par destinataire : la clé unique rend l'émission
-- idempotente (INSERT … ON CONFLICT DO NOTHING), sans verrou distribué. Seule la lecture d'un avis se modifie (droit de colonne).
CREATE TABLE pilotage.abonnement_alerte (
    locataire_id  UUID         NOT NULL,
    id            UUID         NOT NULL,
    abonne_nature VARCHAR(12)  NOT NULL,
    abonne        VARCHAR(255) NOT NULL,
    site_id       UUID,
    type          VARCHAR(30)  NOT NULL,
    modifie_par   VARCHAR(255) NOT NULL,
    modifie_le    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT abonnement_alerte_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT abonnement_alerte_nature_ck CHECK (abonne_nature IN ('UTILISATEUR', 'ROLE'))
);
CREATE UNIQUE INDEX abonnement_alerte_cible_uk ON pilotage.abonnement_alerte
    (locataire_id, abonne_nature, abonne, type, COALESCE(site_id, '00000000-0000-0000-0000-000000000000'::uuid));
CREATE TABLE pilotage.avis_alerte (
    locataire_id UUID         NOT NULL,
    id           UUID         NOT NULL,
    destinataire VARCHAR(255) NOT NULL,
    cle          VARCHAR(300) NOT NULL,
    type         VARCHAR(30)  NOT NULL,
    site_id      UUID         NOT NULL,
    emis_le      TIMESTAMPTZ  NOT NULL,
    lu_le        TIMESTAMPTZ,
    CONSTRAINT avis_alerte_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT avis_alerte_cle_destinataire_uk UNIQUE (locataire_id, cle, destinataire)
);
CREATE INDEX avis_alerte_destinataire_ix ON pilotage.avis_alerte (locataire_id, destinataire, emis_le DESC, id);
ALTER TABLE pilotage.abonnement_alerte ENABLE ROW LEVEL SECURITY;
ALTER TABLE pilotage.abonnement_alerte FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pilotage.abonnement_alerte
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE pilotage.avis_alerte ENABLE ROW LEVEL SECURITY;
ALTER TABLE pilotage.avis_alerte FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON pilotage.avis_alerte
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, DELETE ON pilotage.abonnement_alerte TO ${role_application};
GRANT SELECT, INSERT ON pilotage.avis_alerte TO ${role_application};
GRANT UPDATE (lu_le) ON pilotage.avis_alerte TO ${role_application};
--rollback DROP TABLE pilotage.avis_alerte, pilotage.abonnement_alerte;
