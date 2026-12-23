--liquibase formatted sql

--changeset vinafood:identite:volume-vf78-retrait-role-depistage context:volume
-- VF-78 : le jeu « volume » du socle (VM-10) créait un rôle « Approbation du dépistage (fictif) » pour l'approbatrice de mesure
-- perf-approbateur. VF-54 lui a retiré ses permissions de santé : il est vide, et l'approbatrice garde son rôle de validation des
-- menus (identite permissions-planification). Le rôle, son attribution et ses éventuels rattachements (groupes d'annuaire, groupes
-- provisionnés) sont retirés des trois tenants de mesure, dans l'ordre des clés étrangères. Idempotent ; le changeset d'origine
-- (volume-031-decision-approbation) reste intact (somme de contrôle).
WITH roles AS (
    SELECT t.id::uuid AS locataire_id, md5(t.id || 'role-approbation-depistage')::uuid AS role_id
    FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
                 ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id))
DELETE FROM identite.attribution a USING roles r WHERE a.locataire_id = r.locataire_id AND a.role_id = r.role_id;
WITH roles AS (
    SELECT t.id::uuid AS locataire_id, md5(t.id || 'role-approbation-depistage')::uuid AS role_id
    FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
                 ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id))
DELETE FROM identite.correspondance_groupe c USING roles r WHERE c.locataire_id = r.locataire_id AND c.role_id = r.role_id;
WITH roles AS (
    SELECT t.id::uuid AS locataire_id, md5(t.id || 'role-approbation-depistage')::uuid AS role_id
    FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
                 ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id))
DELETE FROM identite.role_groupe_provisionne g USING roles r WHERE g.locataire_id = r.locataire_id AND g.role_id = r.role_id;
WITH roles AS (
    SELECT t.id::uuid AS locataire_id, md5(t.id || 'role-approbation-depistage')::uuid AS role_id
    FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
                 ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id))
DELETE FROM identite.permission_role p USING roles r WHERE p.locataire_id = r.locataire_id AND p.role_id = r.role_id;
WITH roles AS (
    SELECT t.id::uuid AS locataire_id, md5(t.id || 'role-approbation-depistage')::uuid AS role_id
    FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
                 ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id))
DELETE FROM identite.role o USING roles r WHERE o.locataire_id = r.locataire_id AND o.id = r.role_id;
--rollback SELECT 1;
