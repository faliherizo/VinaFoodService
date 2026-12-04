--liquibase formatted sql

--changeset vinafood:recette:volume-001-recettes context:volume
-- Jeu « volume » VF-04 : 1 500 recettes par tenant de mesure, chacune avec une version active de 8 ingrédients pris parmi les
-- 2 000 denrées du jeu (catalogue/volume.sql, dans leur unité principale) et 5 étapes, et une recette sur dix avec un brouillon ;
-- pour le plan JMeter vf04 (bottin filtré, fiche, version mise à l'échelle). Types de plat : identifiants stables propres au jeu
-- (aucun catalogue désigné n'est lu en lecture). Les lignes s'écrivent dans un brouillon, activé ensuite (changeset 002).
INSERT INTO recette.recette (locataire_id, id, nom, nom_normalise, type_plat_id, version, modifie_par)
SELECT l.locataire::uuid, md5(l.locataire || 'recette' || n)::uuid, 'Recette ' || n, 'recette ' || n,
       md5(l.locataire || 'type-plat' || (n % 4))::uuid, 0, 'volume'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 1500) AS n;
INSERT INTO recette.version_recette (locataire_id, recette_id, numero, etat, portions_base, perte_preparation, perte_cuisson,
                                     temps_preparation, temps_cuisson, creee_le)
SELECT r.locataire_id, r.id, v.numero, 'BROUILLON', 10 + right(r.nom, 2)::int % 40, 5, 10, 20, 45,
       TIMESTAMPTZ '2026-01-05 08:00:00-05' + v.numero * INTERVAL '1 day'
FROM recette.recette r
CROSS JOIN (VALUES (1), (2)) AS v(numero)
WHERE r.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%'
  AND (v.numero = 1 OR right(r.nom, 1) = '0');
INSERT INTO recette.ingredient (locataire_id, recette_id, numero_version, rang, denree_id, quantite, unite_id)
SELECT v.locataire_id, v.recette_id, v.numero, k, md5(v.locataire_id::text || 'denree' || d.n)::uuid,
       round(0.1 + abs(hashtext(v.recette_id::text || k)) % 5000 / 1000.0, 3), md5(v.locataire_id::text || 'unite' || (d.n % 4))::uuid
FROM recette.version_recette v
JOIN recette.recette r ON r.locataire_id = v.locataire_id AND r.id = v.recette_id
CROSS JOIN generate_series(1, 8) AS k
CROSS JOIN LATERAL (SELECT 1 + (substr(r.nom, 9)::int * 7 + k * 251) % 2000 AS n) AS d
WHERE v.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO recette.etape (locataire_id, recette_id, numero_version, numero, texte)
SELECT v.locataire_id, v.recette_id, v.numero, k, 'Étape ' || k || ' de la préparation.'
FROM recette.version_recette v
CROSS JOIN generate_series(1, 5) AS k
WHERE v.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
UPDATE recette.version_recette SET etat = 'ACTIVE', activee_le = creee_le + INTERVAL '1 hour'
WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND numero = 1;
--rollback DELETE FROM recette.etape WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM recette.ingredient WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM recette.version_recette WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM recette.recette WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';

--changeset vinafood:recette:volume-002-permissions context:volume
-- Jeu « volume » (VF-04) : le rôle d'administration fictif des trois tenants de mesure reçoit les permissions du module recette,
-- pour le plan JMeter vf04.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('recette.lire'), ('recette.ecrire'), ('recette.proposer'), ('recette.approuver')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'recette.%' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
