--liquibase formatted sql

--changeset vinafood:recette:demo-001-recettes context:demo
-- Démonstration VF-04 (données FICTIVES) : trois recettes du tenant fictif, faites des denrées de la démonstration du catalogue
-- (VF-02) et des valeurs du gabarit (VF-00b) désignées dans referentiel/designation-recette.sql.
-- « Poulet à la crème » : version 1 remplacée, version 2 active (cuisson, maintien, ustensile, pertes 5 % et 10 %) ;
-- « Pouding aux biscuits » : version 1 active, version 2 en brouillon ; « Crêpes » : un brouillon, jamais activé.
-- Les lignes ne s'écrivent que dans un brouillon (changeset 002) : chaque version naît brouillon, puis passe à son état.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO recette.recette (locataire_id, id, nom, nom_normalise, type_plat_id, version, modifie_par, modifie_le, cree_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, r.id::uuid, r.nom, r.normalise,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-plat' || '/' || r.type_plat)::uuid, 0, 'demonstration',
       r.le::timestamptz, r.le::timestamptz
FROM (VALUES ('7c3f1e2a-0000-4000-8000-0000000004a1', 'Poulet à la crème', 'poulet à la crème', 'CASSEROLE', '2026-10-05 09:00:00-04'),
             ('7c3f1e2a-0000-4000-8000-0000000004a2', 'Pouding aux biscuits', 'pouding aux biscuits', 'VEGETARIEN',
              '2026-10-06 10:00:00-04'),
             ('7c3f1e2a-0000-4000-8000-0000000004a3', 'Crêpes', 'crêpes', 'VEGETARIEN', '2026-11-20 14:00:00-05'))
         AS r(id, nom, normalise, type_plat, le);
INSERT INTO recette.version_recette (locataire_id, recette_id, numero, etat, portions_base, portion_valeur, portion_unite_id,
                                     perte_preparation, perte_cuisson, mode_cuisson_id, temps_preparation, temps_cuisson,
                                     temperature_cuisson, consigne_maintien, temperature_maintien, duree_maintien, creee_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, v.recette::uuid, v.numero, 'BROUILLON', v.portions, v.portion,
       CASE WHEN v.portion IS NULL THEN NULL
            ELSE md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'KG')::uuid END,
       v.perte_preparation, v.perte_cuisson,
       CASE WHEN v.cuisson IS NULL THEN NULL
            ELSE md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'mode-cuisson' || '/' || v.cuisson)::uuid END,
       v.temps_preparation, v.temps_cuisson, v.temperature_cuisson, v.consigne, v.temperature_maintien, v.duree_maintien,
       v.le::timestamptz
FROM (VALUES ('7c3f1e2a-0000-4000-8000-0000000004a1', 1, 10, NULL::numeric, 5.0, 0.0, 'FOUR', 20, 40, 180.0, NULL, NULL::numeric,
              NULL::integer, '2026-10-05 09:00:00-04'),
             ('7c3f1e2a-0000-4000-8000-0000000004a1', 2, 10, 0.2, 5.0, 10.0, 'FOUR', 20, 35, 180.0, 'Garder à 60 °C ou plus', 60.0,
              120, '2026-11-02 08:30:00-05'),
             ('7c3f1e2a-0000-4000-8000-0000000004a2', 1, 12, NULL, 0.0, 0.0, NULL, 15, NULL, NULL, NULL, NULL, NULL,
              '2026-10-06 10:00:00-04'),
             ('7c3f1e2a-0000-4000-8000-0000000004a2', 2, 12, NULL, 0.0, 0.0, NULL, 20, NULL, NULL, NULL, NULL, NULL,
              '2026-11-25 11:00:00-05'),
             ('7c3f1e2a-0000-4000-8000-0000000004a3', 1, 8, NULL, 0.0, 0.0, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
              '2026-11-20 14:00:00-05'))
         AS v(recette, numero, portions, portion, perte_preparation, perte_cuisson, cuisson, temps_preparation, temps_cuisson,
              temperature_cuisson, consigne, temperature_maintien, duree_maintien, le);
INSERT INTO recette.ingredient (locataire_id, recette_id, numero_version, rang, denree_id, quantite, unite_id, precision_saisie)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, i.recette::uuid, i.numero, i.rang, i.denree::uuid, i.quantite,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || i.unite)::uuid, i.precision_saisie
FROM (VALUES ('7c3f1e2a-0000-4000-8000-0000000004a1', 1, 1, '6b2e0d7c-0000-4000-8000-0000000002a1', 1.6, 'KG', 'en cubes'),
             ('7c3f1e2a-0000-4000-8000-0000000004a1', 1, 2, '6b2e0d7c-0000-4000-8000-0000000002a2', 500, 'ML', NULL),
             ('7c3f1e2a-0000-4000-8000-0000000004a1', 2, 1, '6b2e0d7c-0000-4000-8000-0000000002a1', 1.5, 'KG', 'en cubes'),
             ('7c3f1e2a-0000-4000-8000-0000000004a1', 2, 2, '6b2e0d7c-0000-4000-8000-0000000002a2', 500, 'ML', NULL),
             ('7c3f1e2a-0000-4000-8000-0000000004a1', 2, 3, '6b2e0d7c-0000-4000-8000-0000000002a3', 0.06, 'KG', 'tamisée'),
             ('7c3f1e2a-0000-4000-8000-0000000004a2', 1, 1, '6b2e0d7c-0000-4000-8000-0000000002a4', 24, 'UNITE', 'émiettés'),
             ('7c3f1e2a-0000-4000-8000-0000000004a2', 1, 2, '6b2e0d7c-0000-4000-8000-0000000002a2', 1, 'L', NULL),
             ('7c3f1e2a-0000-4000-8000-0000000004a2', 2, 1, '6b2e0d7c-0000-4000-8000-0000000002a4', 24, 'UNITE', 'émiettés'),
             ('7c3f1e2a-0000-4000-8000-0000000004a2', 2, 2, '6b2e0d7c-0000-4000-8000-0000000002a2', 1, 'L', NULL),
             ('7c3f1e2a-0000-4000-8000-0000000004a3', 1, 1, '6b2e0d7c-0000-4000-8000-0000000002a3', 0.25, 'KG', NULL),
             ('7c3f1e2a-0000-4000-8000-0000000004a3', 1, 2, '6b2e0d7c-0000-4000-8000-0000000002a2', 500, 'ML', NULL))
         AS i(recette, numero, rang, denree, quantite, unite, precision_saisie);
INSERT INTO recette.etape (locataire_id, recette_id, numero_version, numero, texte)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, e.recette::uuid, e.version, e.numero, e.texte
FROM (VALUES ('7c3f1e2a-0000-4000-8000-0000000004a1', 1, 1, 'Saisir le poulet en cubes.'),
             ('7c3f1e2a-0000-4000-8000-0000000004a1', 1, 2, 'Ajouter le lait et cuire au four.'),
             ('7c3f1e2a-0000-4000-8000-0000000004a1', 2, 1, 'Saisir le poulet en cubes à feu vif.'),
             ('7c3f1e2a-0000-4000-8000-0000000004a1', 2, 2, 'Lier le lait avec la farine et napper le poulet.'),
             ('7c3f1e2a-0000-4000-8000-0000000004a1', 2, 3, 'Cuire au four et vérifier la cuisson à cœur.'),
             ('7c3f1e2a-0000-4000-8000-0000000004a2', 1, 1, 'Émietter les biscuits dans le lait chaud.'),
             ('7c3f1e2a-0000-4000-8000-0000000004a2', 1, 2, 'Laisser prendre au froid.'),
             ('7c3f1e2a-0000-4000-8000-0000000004a2', 2, 1, 'Émietter les biscuits dans le lait chaud.'),
             ('7c3f1e2a-0000-4000-8000-0000000004a2', 2, 2, 'Laisser prendre au froid deux heures.'))
         AS e(recette, version, numero, texte);
INSERT INTO recette.ustensile_version (locataire_id, recette_id, numero_version, rang, ustensile_id, nombre)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e2a-0000-4000-8000-0000000004a1', 2, 1,
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'ustensile-service' || '/' || 'LOUCHE_6')::uuid, 1);
UPDATE recette.version_recette SET etat = 'ACTIVE', activee_le = creee_le + INTERVAL '1 hour'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0'
  AND (recette_id, numero) IN (('7c3f1e2a-0000-4000-8000-0000000004a1', 1), ('7c3f1e2a-0000-4000-8000-0000000004a2', 1));
UPDATE recette.version_recette SET etat = 'REMPLACEE', remplacee_le = TIMESTAMPTZ '2026-11-02 09:30:00-05'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND recette_id = '7c3f1e2a-0000-4000-8000-0000000004a1' AND numero = 1;
UPDATE recette.version_recette SET etat = 'ACTIVE', activee_le = TIMESTAMPTZ '2026-11-02 09:30:00-05'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND recette_id = '7c3f1e2a-0000-4000-8000-0000000004a1' AND numero = 2;
--rollback DELETE FROM recette.ustensile_version WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM recette.etape WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM recette.ingredient WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM recette.version_recette WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM recette.recette WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:recette:demo-002-permissions context:demo
-- Démonstration VF-04 (données FICTIVES) : le rôle d'administration fictif des deux tenants reçoit les quatre permissions du
-- module ; le rôle « chef de cuisine » fictif lit le bottin et propose des versions, sans les activer. Déclarées ici plutôt
-- que dans le module identite pour ne pas toucher son journal.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('recette.lire'), ('recette.ecrire'), ('recette.proposer'), ('recette.approuver')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid,
       p.permission
FROM (VALUES ('recette.lire'), ('recette.proposer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'recette.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:recette:demo-003-gabarit context:demo
-- Démonstration VF-05 (données FICTIVES) : « Sauté de protéines », gabarit actif de 10 portions dont la protéine (1,5 kg de
-- poitrine de poulet) se remplace par 1,2 kg de tofu ferme ou 1,5 kg de dinde hachée (catalogue demo-002). Les lignes ne s'écrivent
-- que dans un brouillon : la version naît brouillon, puis est activée.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO recette.recette (locataire_id, id, nom, nom_normalise, type_plat_id, version, modifie_par, modifie_le, cree_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e2a-0000-4000-8000-0000000004a4', 'Sauté de protéines', 'sauté de protéines',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-plat' || '/' || 'CASSEROLE')::uuid, 0, 'demonstration',
        TIMESTAMPTZ '2026-12-01 09:00:00-05', TIMESTAMPTZ '2026-12-01 09:00:00-05');
INSERT INTO recette.version_recette (locataire_id, recette_id, numero, etat, portions_base, perte_preparation, perte_cuisson,
                                     temps_preparation, temps_cuisson, creee_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e2a-0000-4000-8000-0000000004a4', 1, 'BROUILLON', 10, 0.0, 5.0, 15, 12,
        TIMESTAMPTZ '2026-12-01 09:00:00-05');
INSERT INTO recette.ingredient (locataire_id, recette_id, numero_version, rang, denree_id, quantite, unite_id, precision_saisie)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, '7c3f1e2a-0000-4000-8000-0000000004a4'::uuid, 1, i.rang, i.denree::uuid,
       i.quantite, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || i.unite)::uuid, i.precision_saisie
FROM (VALUES (1, '6b2e0d7c-0000-4000-8000-0000000002a1', 1.5, 'KG', 'en lanières'),
             (2, '6b2e0d7c-0000-4000-8000-0000000002a2', 300, 'ML', NULL)) AS i(rang, denree, quantite, unite, precision_saisie);
INSERT INTO recette.substitut (locataire_id, recette_id, numero_version, rang, ordre, denree_id, quantite, unite_id)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, '7c3f1e2a-0000-4000-8000-0000000004a4'::uuid, 1, 1, s.ordre, s.denree::uuid,
       s.quantite, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'KG')::uuid
FROM (VALUES (1, '6b2e0d7c-0000-4000-8000-0000000002a5', 1.2),
             (2, '6b2e0d7c-0000-4000-8000-0000000002a6', 1.5)) AS s(ordre, denree, quantite);
INSERT INTO recette.etape (locataire_id, recette_id, numero_version, numero, texte)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e2a-0000-4000-8000-0000000004a4', 1, 1, 'Saisir la protéine à feu vif.'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '7c3f1e2a-0000-4000-8000-0000000004a4', 1, 2, 'Lier au lait et laisser mijoter.');
UPDATE recette.version_recette SET etat = 'ACTIVE', activee_le = TIMESTAMPTZ '2026-12-01 10:00:00-05'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND recette_id = '7c3f1e2a-0000-4000-8000-0000000004a4' AND numero = 1;
--rollback DELETE FROM recette.substitut WHERE recette_id = '7c3f1e2a-0000-4000-8000-0000000004a4';
--rollback DELETE FROM recette.etape WHERE recette_id = '7c3f1e2a-0000-4000-8000-0000000004a4';
--rollback DELETE FROM recette.ingredient WHERE recette_id = '7c3f1e2a-0000-4000-8000-0000000004a4';
--rollback DELETE FROM recette.version_recette WHERE recette_id = '7c3f1e2a-0000-4000-8000-0000000004a4';
--rollback DELETE FROM recette.recette WHERE id = '7c3f1e2a-0000-4000-8000-0000000004a4';

--changeset vinafood:recette:demo-004-unite-gramme context:demo
-- Démonstration VF-05b (données FICTIVES) : l'unité « g » du gabarit est l'unité « gramme » du tenant (ADR 0118).
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO recette.parametres_nutrition (locataire_id, unite_masse_id, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'G')::uuid, 1, 'demonstration',
        TIMESTAMPTZ '2026-12-05 09:00:00-05');
--rollback DELETE FROM recette.parametres_nutrition WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
