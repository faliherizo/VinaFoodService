--liquibase formatted sql

--changeset vinafood:recette:004-substituts
-- VF-05 (EF-02) : substituts d'une composante. Chaque ligne désigne l'ingrédient (rang) dont elle est un substitut et son ordre
-- parmi ses substituts (au plus 10). La clé étrangère vers l'ingrédient est différée à la validation : le remplacement d'un
-- brouillon réécrit ingrédients et substituts dans la même transaction, dans un ordre que l'ORM choisit.
CREATE TABLE recette.substitut (
    locataire_id   UUID          NOT NULL,
    recette_id     UUID          NOT NULL,
    numero_version INTEGER       NOT NULL,
    rang           INTEGER       NOT NULL,
    ordre          INTEGER       NOT NULL,
    denree_id      UUID          NOT NULL,
    quantite       NUMERIC(9, 3) NOT NULL,
    unite_id       UUID          NOT NULL,
    CONSTRAINT substitut_pk PRIMARY KEY (locataire_id, recette_id, numero_version, rang, ordre),
    CONSTRAINT substitut_ingredient_fk FOREIGN KEY (locataire_id, recette_id, numero_version, rang)
        REFERENCES recette.ingredient (locataire_id, recette_id, numero_version, rang) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT substitut_denree_uk UNIQUE (locataire_id, recette_id, numero_version, rang, denree_id),
    CONSTRAINT substitut_ordre_ck CHECK (ordre BETWEEN 1 AND 10),
    CONSTRAINT substitut_quantite_ck CHECK (quantite > 0 AND quantite <= 100000)
);
-- Recettes qui emploient une denrée comme substitut (coût et allergènes d'une variante, VF-06).
CREATE INDEX substitut_denree_ix ON recette.substitut (locataire_id, denree_id);
ALTER TABLE recette.substitut ENABLE ROW LEVEL SECURITY;
ALTER TABLE recette.substitut FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON recette.substitut
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
-- Comme les autres lignes d'une version : remplacées dans un brouillon, figées ailleurs (ADR 0113, déclencheur ci-dessous).
GRANT SELECT, INSERT, UPDATE, DELETE ON recette.substitut TO ${role_application};
CREATE TRIGGER substitut_immuable BEFORE INSERT OR UPDATE OR DELETE ON recette.substitut
    FOR EACH ROW EXECUTE FUNCTION recette.ligne_version_immuable();
--rollback DROP TABLE recette.substitut;
