--liquibase formatted sql

--changeset vinafood:audit:005-traces-saisies
-- VF-31 (EF-62 ; ADR 0156) : journal des saisies opérationnelles, en AJOUT SEUL (SELECT, INSERT) — présences réelles, production
-- d'un repas, comptes d'inventaire. Chaque trace porte la nature (« module.saisie »), l'objet saisi (deux traces du même objet : la
-- seconde en est une correction), le site et le jour concernés, la valeur saisie, le contenu aplati de la commande (sans tenant, ni
-- auteur, ni texte libre), l'auteur (sujet stable, jamais son nom) et l'instant. Le site est une référence logique vers
-- organisation, sans clé étrangère entre modules ; une trace sans site n'est lisible que sur tout le tenant.
CREATE TABLE audit.trace_saisie (
    locataire_id UUID           NOT NULL,
    id           UUID           NOT NULL,
    nature       VARCHAR(80)    NOT NULL,
    objet        VARCHAR(300)   NOT NULL,
    site_id      UUID,
    jour         DATE,
    valeur       NUMERIC(14, 3),
    contenu      JSONB          NOT NULL,
    auteur       VARCHAR(255)   NOT NULL,
    saisie_le    TIMESTAMPTZ    NOT NULL,
    CONSTRAINT trace_saisie_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT trace_saisie_nature_ck CHECK (nature ~ '^[a-z][a-z-]*\.[a-z][a-z-]*$')
);
CREATE INDEX trace_saisie_site_ix ON audit.trace_saisie (locataire_id, site_id, saisie_le);
CREATE INDEX trace_saisie_recentes_ix ON audit.trace_saisie (locataire_id, saisie_le DESC, id DESC);
CREATE INDEX trace_saisie_objet_ix ON audit.trace_saisie (locataire_id, objet, saisie_le);
ALTER TABLE audit.trace_saisie ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit.trace_saisie FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON audit.trace_saisie
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT ON audit.trace_saisie TO ${role_application};
--rollback DROP TABLE audit.trace_saisie;
