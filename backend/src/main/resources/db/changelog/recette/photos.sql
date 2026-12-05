--liquibase formatted sql

--changeset vinafood:recette:005-photos
-- VF-04b (EF-07, ADR 0117) : photographies d'une recette. Seules les métadonnées sont ici ; le binaire réencodé est dans le
-- stockage (fichiers ou objet) sous photos/{tenant}/{recette}/{photo}. Le rang suit l'ordre d'ajout et ne se renumérote pas ;
-- son unicité refuse un ajout concurrent qui viserait le même rang. Seul le texte de remplacement se modifie (ADR 0040).
CREATE TABLE recette.photo (
    locataire_id       UUID         NOT NULL,
    id                 UUID         NOT NULL,
    recette_id         UUID         NOT NULL,
    rang               INTEGER      NOT NULL,
    texte_remplacement VARCHAR(250) NOT NULL,
    type_media         VARCHAR(20)  NOT NULL,
    largeur            INTEGER      NOT NULL,
    hauteur            INTEGER      NOT NULL,
    octets             INTEGER      NOT NULL,
    version            BIGINT       NOT NULL,
    ajoutee_par        VARCHAR(255) NOT NULL,
    ajoutee_le         TIMESTAMPTZ  NOT NULL,
    modifie_par        VARCHAR(255) NOT NULL,
    modifie_le         TIMESTAMPTZ  NOT NULL,
    CONSTRAINT photo_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT photo_recette_fk FOREIGN KEY (locataire_id, recette_id) REFERENCES recette.recette (locataire_id, id),
    CONSTRAINT photo_rang_uk UNIQUE (locataire_id, recette_id, rang),
    CONSTRAINT photo_rang_ck CHECK (rang >= 1),
    CONSTRAINT photo_texte_ck CHECK (char_length(btrim(texte_remplacement)) >= 1),
    CONSTRAINT photo_type_ck CHECK (type_media IN ('image/jpeg', 'image/png')),
    CONSTRAINT photo_dimensions_ck CHECK (largeur BETWEEN 1 AND 2048 AND hauteur BETWEEN 1 AND 2048),
    CONSTRAINT photo_octets_ck CHECK (octets >= 1),
    CONSTRAINT photo_version_ck CHECK (version >= 0)
);
ALTER TABLE recette.photo ENABLE ROW LEVEL SECURITY;
ALTER TABLE recette.photo FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON recette.photo
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, DELETE ON recette.photo TO ${role_application};
GRANT UPDATE (texte_remplacement, version, modifie_par, modifie_le) ON recette.photo TO ${role_application};
--rollback DROP TABLE recette.photo;
