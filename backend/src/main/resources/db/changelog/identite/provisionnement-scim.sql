--liquibase formatted sql
-- VF-26 : provisionnement SCIM 2.0 par tenant, groupes provisionnés → rôles, protection de l'administration (ADR 0111).

--changeset vinafood:identite:vf26-provisionnement-scim
-- Jeton SCIM : au plus un par tenant, seule l'empreinte SHA-256 du secret est conservée.
CREATE TABLE identite.jeton_scim (
    locataire_id UUID        NOT NULL,
    empreinte    CHAR(64)    NOT NULL,
    emis_le      TIMESTAMPTZ NOT NULL,
    CONSTRAINT jeton_scim_pk PRIMARY KEY (locataire_id),
    CONSTRAINT jeton_scim_empreinte_ck CHECK (empreinte ~ '^[0-9a-f]{64}$')
);
-- Compte provisionné : l'utilisateur créé par SCIM, son nom d'utilisateur (peut changer) et son identifiant externe.
CREATE TABLE identite.compte_provisionne (
    locataire_id        UUID         NOT NULL,
    utilisateur_id      UUID         NOT NULL,
    nom_utilisateur     VARCHAR(200) NOT NULL,
    identifiant_externe VARCHAR(200) NOT NULL,
    CONSTRAINT compte_provisionne_pk PRIMARY KEY (locataire_id, utilisateur_id),
    CONSTRAINT compte_provisionne_utilisateur_fk FOREIGN KEY (locataire_id, utilisateur_id)
        REFERENCES identite.utilisateur (locataire_id, id),
    CONSTRAINT compte_provisionne_externe_uk UNIQUE (locataire_id, identifiant_externe)
);
-- userName SCIM : unique sans égard à la casse (RFC 7643 §4.1.1, caseExact = false).
CREATE UNIQUE INDEX compte_provisionne_nom_uk ON identite.compte_provisionne (locataire_id, lower(nom_utilisateur));
CREATE TABLE identite.groupe_provisionne (
    locataire_id        UUID         NOT NULL,
    id                  UUID         NOT NULL,
    nom                 VARCHAR(256) NOT NULL,
    identifiant_externe VARCHAR(200),
    CONSTRAINT groupe_provisionne_pk PRIMARY KEY (locataire_id, id)
);
CREATE UNIQUE INDEX groupe_provisionne_nom_uk ON identite.groupe_provisionne (locataire_id, lower(nom));
CREATE TABLE identite.membre_groupe_provisionne (
    locataire_id   UUID NOT NULL,
    groupe_id      UUID NOT NULL,
    utilisateur_id UUID NOT NULL,
    CONSTRAINT membre_groupe_provisionne_pk PRIMARY KEY (locataire_id, groupe_id, utilisateur_id),
    CONSTRAINT membre_groupe_provisionne_groupe_fk FOREIGN KEY (locataire_id, groupe_id)
        REFERENCES identite.groupe_provisionne (locataire_id, id) ON DELETE CASCADE,
    CONSTRAINT membre_groupe_provisionne_compte_fk FOREIGN KEY (locataire_id, utilisateur_id)
        REFERENCES identite.compte_provisionne (locataire_id, utilisateur_id)
);
CREATE INDEX membre_groupe_provisionne_utilisateur_ix ON identite.membre_groupe_provisionne (locataire_id, utilisateur_id);
CREATE TABLE identite.role_groupe_provisionne (
    locataire_id UUID NOT NULL,
    groupe_id    UUID NOT NULL,
    role_id      UUID NOT NULL,
    CONSTRAINT role_groupe_provisionne_pk PRIMARY KEY (locataire_id, groupe_id, role_id),
    CONSTRAINT role_groupe_provisionne_groupe_fk FOREIGN KEY (locataire_id, groupe_id)
        REFERENCES identite.groupe_provisionne (locataire_id, id) ON DELETE CASCADE,
    CONSTRAINT role_groupe_provisionne_role_fk FOREIGN KEY (locataire_id, role_id) REFERENCES identite.role (locataire_id, id)
);
-- Protection de l'administration : second facteur exigé pour les permissions « administrer », preuve attendue du fournisseur.
CREATE TABLE identite.protection_administration (
    locataire_id         UUID        NOT NULL,
    second_facteur_exige BOOLEAN     NOT NULL,
    preuve               VARCHAR(64) NOT NULL,
    CONSTRAINT protection_administration_pk PRIMARY KEY (locataire_id),
    CONSTRAINT protection_administration_preuve_ck CHECK (preuve ~ '^[A-Za-z0-9._:-]{1,64}$')
);
-- Les attributions posées par les groupes provisionnés ont leur propre source : elles seules sont recalculées.
ALTER TABLE identite.attribution DROP CONSTRAINT attribution_source_ck;
ALTER TABLE identite.attribution ADD CONSTRAINT attribution_source_ck CHECK (source IN ('manuelle', 'annuaire', 'federation'));
ALTER TABLE identite.jeton_scim ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.jeton_scim FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.jeton_scim
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.compte_provisionne ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.compte_provisionne FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.compte_provisionne
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.groupe_provisionne ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.groupe_provisionne FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.groupe_provisionne
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.membre_groupe_provisionne ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.membre_groupe_provisionne FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.membre_groupe_provisionne
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.role_groupe_provisionne ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.role_groupe_provisionne FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.role_groupe_provisionne
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE identite.protection_administration ENABLE ROW LEVEL SECURITY;
ALTER TABLE identite.protection_administration FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON identite.protection_administration
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE, DELETE ON identite.jeton_scim TO ${role_application};
GRANT SELECT, INSERT, DELETE ON identite.compte_provisionne TO ${role_application};
GRANT UPDATE (nom_utilisateur) ON identite.compte_provisionne TO ${role_application};
GRANT SELECT, INSERT, DELETE ON identite.groupe_provisionne TO ${role_application};
GRANT UPDATE (nom, identifiant_externe) ON identite.groupe_provisionne TO ${role_application};
GRANT SELECT, INSERT, DELETE ON identite.membre_groupe_provisionne, identite.role_groupe_provisionne TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON identite.protection_administration TO ${role_application};
--rollback ALTER TABLE identite.attribution DROP CONSTRAINT attribution_source_ck;
--rollback ALTER TABLE identite.attribution ADD CONSTRAINT attribution_source_ck CHECK (source IN ('manuelle', 'annuaire'));
--rollback DROP TABLE identite.protection_administration;
--rollback DROP TABLE identite.role_groupe_provisionne;
--rollback DROP TABLE identite.membre_groupe_provisionne;
--rollback DROP TABLE identite.groupe_provisionne;
--rollback DROP TABLE identite.compte_provisionne;
--rollback DROP TABLE identite.jeton_scim;
