--liquibase formatted sql
-- VF-85 (ADR 0201) : l'appartenance aux organisations devient un historique daté [debut, fin), et le donneur d'ordre un
-- rattachement positif (donneur_ordre) au lieu de l'absence d'organisation partenaire.

--changeset vinafood:identite:vf85-appartenance-datee splitStatements:false
-- Les lignes existantes (une par utilisateur, VF-01c) deviennent des périodes en cours : identifiant déterministe, début au jour UTC
-- de leur dernière modification, seul fait connu. La RLS est forcée, y compris pour un propriétaire qui n'est pas
-- superutilisateur : le registre est lu sous la portée de la plateforme, puis chaque tenant sous sa propre portée.
-- Les défauts gardent valides les jeux publiés qui écrivent la table sans ces colonnes (tarification/volume.sql) ; celui de
-- donneur_ordre est du côté fermé.
ALTER TABLE identite.appartenance_organisation
    ADD COLUMN id            UUID,
    ADD COLUMN donneur_ordre BOOLEAN NOT NULL DEFAULT false,
    ADD COLUMN debut         DATE,
    ADD COLUMN fin           DATE;
ALTER TABLE identite.appartenance_organisation ALTER COLUMN partenaire_id DROP NOT NULL;
DO $$
DECLARE
    v_locataire UUID;
BEGIN
    PERFORM set_config('app.portee', 'plateforme', true);
    FOR v_locataire IN SELECT locataire_id FROM locataire.locataire LOOP
        PERFORM set_config('app.locataire_id', v_locataire::text, true);
        UPDATE identite.appartenance_organisation
        SET id = md5(locataire_id::text || utilisateur_id::text || 'vf85-appartenance')::uuid,
            debut = (modifie_le AT TIME ZONE 'UTC')::date
        WHERE locataire_id = v_locataire AND id IS NULL;
    END LOOP;
    PERFORM set_config('app.locataire_id', '', true);
    PERFORM set_config('app.portee', '', true);
END;
$$;
ALTER TABLE identite.appartenance_organisation DROP CONSTRAINT appartenance_organisation_pk;
ALTER TABLE identite.appartenance_organisation
    ALTER COLUMN id SET DEFAULT gen_random_uuid(),
    ALTER COLUMN id SET NOT NULL,
    ALTER COLUMN debut SET DEFAULT CURRENT_DATE,
    ALTER COLUMN debut SET NOT NULL,
    ADD CONSTRAINT appartenance_organisation_pk PRIMARY KEY (locataire_id, id),
    ADD CONSTRAINT appartenance_organisation_cible_ck CHECK ((donneur_ordre AND partenaire_id IS NULL)
        OR (NOT donneur_ordre AND partenaire_id IS NOT NULL)),
    ADD CONSTRAINT appartenance_organisation_periode_ck CHECK (fin IS NULL OR fin > debut);
-- Au plus une période en cours par utilisateur : deux changements simultanés ne peuvent pas en ouvrir deux.
CREATE UNIQUE INDEX appartenance_organisation_en_cours_uk ON identite.appartenance_organisation (locataire_id, utilisateur_id)
    WHERE fin IS NULL;
-- Résolution de chaque requête (période en vigueur du sujet) et historique d'un utilisateur.
CREATE INDEX appartenance_organisation_utilisateur_ix ON identite.appartenance_organisation (locataire_id, utilisateur_id, debut DESC);
GRANT UPDATE (fin, donneur_ordre) ON identite.appartenance_organisation TO ${role_application};
--rollback ALTER TABLE identite.appartenance_organisation NO FORCE ROW LEVEL SECURITY;
--rollback DELETE FROM identite.appartenance_organisation WHERE donneur_ordre OR fin IS NOT NULL;
--rollback ALTER TABLE identite.appartenance_organisation FORCE ROW LEVEL SECURITY;
--rollback REVOKE UPDATE (fin, donneur_ordre) ON identite.appartenance_organisation FROM ${role_application};
--rollback DROP INDEX identite.appartenance_organisation_utilisateur_ix;
--rollback DROP INDEX identite.appartenance_organisation_en_cours_uk;
--rollback ALTER TABLE identite.appartenance_organisation DROP CONSTRAINT appartenance_organisation_periode_ck, DROP CONSTRAINT appartenance_organisation_cible_ck, DROP CONSTRAINT appartenance_organisation_pk;
--rollback ALTER TABLE identite.appartenance_organisation ADD CONSTRAINT appartenance_organisation_pk PRIMARY KEY (locataire_id, utilisateur_id), ALTER COLUMN partenaire_id SET NOT NULL;
--rollback ALTER TABLE identite.appartenance_organisation DROP COLUMN fin, DROP COLUMN debut, DROP COLUMN donneur_ordre, DROP COLUMN id;

--changeset vinafood:identite:vf85-reprise-donneur-ordre splitStatements:false
-- Chaque utilisateur qui n'appartient à aucune organisation relevait implicitement du donneur d'ordre : cet état est désormais
-- écrit, positivement (début : jour UTC de son inscription). Tenant par tenant sous la RLS forcée ; idempotent. Le retour arrière
-- ne retire que les lignes créées ici (identifiant déterministe). Liquibase découpe le retour arrière d'un SQL formaté à chaque
-- point-virgule, bloc DO compris : il lève donc le temps de sa transaction la RLS forcée, que le propriétaire de la table contourne
-- alors, au lieu de boucler sur les tenants.
DO $$
DECLARE
    v_locataire UUID;
BEGIN
    PERFORM set_config('app.portee', 'plateforme', true);
    FOR v_locataire IN SELECT locataire_id FROM locataire.locataire LOOP
        PERFORM set_config('app.locataire_id', v_locataire::text, true);
        INSERT INTO identite.appartenance_organisation (locataire_id, id, utilisateur_id, donneur_ordre, partenaire_id, debut)
        SELECT u.locataire_id, md5(u.locataire_id::text || u.id::text || 'vf85-donneur-ordre')::uuid, u.id, true, NULL,
               (u.cree_le AT TIME ZONE 'UTC')::date
        FROM identite.utilisateur u
        WHERE u.locataire_id = v_locataire
          AND NOT EXISTS (SELECT 1 FROM identite.appartenance_organisation a
                          WHERE a.locataire_id = u.locataire_id AND a.utilisateur_id = u.id);
    END LOOP;
    PERFORM set_config('app.locataire_id', '', true);
    PERFORM set_config('app.portee', '', true);
END;
$$;
--rollback ALTER TABLE identite.appartenance_organisation NO FORCE ROW LEVEL SECURITY;
--rollback DELETE FROM identite.appartenance_organisation WHERE id = md5(locataire_id::text || utilisateur_id::text || 'vf85-donneur-ordre')::uuid;
--rollback ALTER TABLE identite.appartenance_organisation FORCE ROW LEVEL SECURITY;
