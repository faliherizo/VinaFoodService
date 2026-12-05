--liquibase formatted sql

--changeset vinafood:catalogue:demo-001-denrees context:demo
-- Démonstration VF-02 (données FICTIVES) : quatre denrées du tenant fictif, rattachées aux valeurs du gabarit (VF-00b) des
-- catalogues désignés dans referentiel/designation-catalogue.sql, et deux articles du fournisseur de démonstration (VF-01b).
-- Valeurs nutritives par 100 g de la poitrine de poulet : ordre de grandeur indicatif, pour la démonstration seulement.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, base_nutritive, source_valeurs,
                              modifie_par)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, d.id::uuid, d.code, d.nom,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'categorie-denree' || '/' || d.categorie)::uuid,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || d.unite)::uuid,
       d.base, d.source, 'demonstration'
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000002a1', 'PRO-0001', 'Poitrine de poulet désossée', 'PROTEINES', 'KG', 'CENT_GRAMMES',
              'Fichier canadien sur les éléments nutritifs (FCEN)'),
             ('6b2e0d7c-0000-4000-8000-0000000002a2', 'LAI-0002', 'Lait 2 %', 'PRODUITS_LAITIERS', 'L', NULL, NULL),
             ('6b2e0d7c-0000-4000-8000-0000000002a3', 'EPI-0003', 'Farine tout usage', 'EPICERIE', 'KG', NULL, NULL),
             ('6b2e0d7c-0000-4000-8000-0000000002a4', 'BOU-0004', 'Biscuits à l''avoine', 'BOULANGERIE', 'UNITE', NULL, NULL))
         AS d(id, code, nom, categorie, unite, base, source);
INSERT INTO catalogue.nutriment_denree (locataire_id, denree_id, nutriment, quantite)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, '6b2e0d7c-0000-4000-8000-0000000002a1'::uuid, n.nutriment, n.quantite
FROM (VALUES ('ENERGIE', 120), ('LIPIDES', 2.6), ('LIPIDES_SATURES', 0.6), ('LIPIDES_TRANS', 0), ('CHOLESTEROL', 73),
             ('SODIUM', 70), ('GLUCIDES', 0), ('FIBRES', 0), ('SUCRES', 0), ('PROTEINES', 22.5)) AS n(nutriment, quantite);
INSERT INTO catalogue.allergene_denree (locataire_id, denree_id, allergene_id, presence)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, a.denree::uuid,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'allergene' || '/' || a.allergene)::uuid, a.presence
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000002a2', 'LAIT', 'CONTIENT'),
             ('6b2e0d7c-0000-4000-8000-0000000002a3', 'BLE_TRITICALE', 'CONTIENT'),
             ('6b2e0d7c-0000-4000-8000-0000000002a3', 'GLUTEN', 'CONTIENT'),
             ('6b2e0d7c-0000-4000-8000-0000000002a4', 'BLE_TRITICALE', 'CONTIENT'),
             ('6b2e0d7c-0000-4000-8000-0000000002a4', 'OEUFS', 'CONTIENT'),
             ('6b2e0d7c-0000-4000-8000-0000000002a4', 'NOIX', 'TRACES')) AS a(denree, allergene, presence);
INSERT INTO catalogue.conversion_unite (locataire_id, denree_id, unite_id, facteur)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000002a2',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'ML')::uuid, 0.001);
INSERT INTO catalogue.article_fournisseur (locataire_id, id, denree_id, fournisseur_id, code_produit, format, unite_commande_id,
                                          facteur, est_actif)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, a.id::uuid, a.denree::uuid, '6b2e0d7c-0000-4000-8000-0000000000e2'::uuid,
       a.code, a.format, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'CAISSE')::uuid,
       a.facteur, TRUE
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000002b1', '6b2e0d7c-0000-4000-8000-0000000002a1', 'DN-44120', 'Caisse de 4 × 4,5 kg', 18),
             ('6b2e0d7c-0000-4000-8000-0000000002b2', '6b2e0d7c-0000-4000-8000-0000000002a2', 'DN-20410', 'Caisse de 4 × 4 l', 16))
         AS a(id, denree, code, format, facteur);
--rollback DELETE FROM catalogue.article_fournisseur WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM catalogue.conversion_unite WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM catalogue.allergene_denree WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM catalogue.nutriment_denree WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM catalogue.denree WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:catalogue:demo-002-proteines-substituables context:demo
-- Démonstration VF-05 (données FICTIVES) : deux protéines de la même catégorie que la poitrine de poulet, substituts du gabarit
-- « Sauté de protéines » (recette demo-003). Le tofu contient du soja : la variante au tofu en recalcule les allergènes.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, modifie_par)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, d.id::uuid, d.code, d.nom,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'categorie-denree' || '/' || 'PROTEINES')::uuid,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'KG')::uuid, 'demonstration'
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000002a5', 'PRO-0005', 'Tofu ferme'),
             ('6b2e0d7c-0000-4000-8000-0000000002a6', 'PRO-0006', 'Dinde hachée')) AS d(id, code, nom);
INSERT INTO catalogue.allergene_denree (locataire_id, denree_id, allergene_id, presence)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000002a5',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'allergene' || '/' || 'SOJA')::uuid, 'CONTIENT');
--rollback DELETE FROM catalogue.allergene_denree WHERE denree_id = '6b2e0d7c-0000-4000-8000-0000000002a5';
--rollback DELETE FROM catalogue.denree WHERE id IN ('6b2e0d7c-0000-4000-8000-0000000002a5', '6b2e0d7c-0000-4000-8000-0000000002a6');

--changeset vinafood:catalogue:demo-003-nutrition-recettes context:demo
-- Démonstration VF-05b (données FICTIVES, ordres de grandeur indicatifs) : conversions vers le gramme pour peser les ingrédients
-- (1 g = 0,001 kg ; 1 g de lait = 0,00097 l), valeurs du lait 2 % par portion de 250 ml, de la farine et du tofu pour 100 g. La
-- dinde n'a pas de valeurs : la variante à la dinde du « Sauté de protéines » est partielle, et le dit.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO catalogue.conversion_unite (locataire_id, denree_id, unite_id, facteur)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, c.denree::uuid,
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'G')::uuid, c.facteur
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000002a1', 0.001), ('6b2e0d7c-0000-4000-8000-0000000002a2', 0.00097),
             ('6b2e0d7c-0000-4000-8000-0000000002a3', 0.001), ('6b2e0d7c-0000-4000-8000-0000000002a5', 0.001),
             ('6b2e0d7c-0000-4000-8000-0000000002a6', 0.001)) AS c(denree, facteur);
UPDATE catalogue.denree SET base_nutritive = 'PORTION', portion_valeur = 250,
       portion_unite_id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'ML')::uuid,
       source_valeurs = 'Fichier canadien sur les éléments nutritifs (FCEN)'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-0000000002a2';
UPDATE catalogue.denree SET base_nutritive = 'CENT_GRAMMES', source_valeurs = 'Fichier canadien sur les éléments nutritifs (FCEN)'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0'
  AND id IN ('6b2e0d7c-0000-4000-8000-0000000002a3', '6b2e0d7c-0000-4000-8000-0000000002a5');
INSERT INTO catalogue.nutriment_denree (locataire_id, denree_id, nutriment, quantite)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, n.denree::uuid, n.nutriment, n.quantite
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000002a2', 'ENERGIE', 130), ('6b2e0d7c-0000-4000-8000-0000000002a2', 'LIPIDES', 5),
             ('6b2e0d7c-0000-4000-8000-0000000002a2', 'LIPIDES_SATURES', 3), ('6b2e0d7c-0000-4000-8000-0000000002a2', 'LIPIDES_TRANS', 0.2),
             ('6b2e0d7c-0000-4000-8000-0000000002a2', 'CHOLESTEROL', 20), ('6b2e0d7c-0000-4000-8000-0000000002a2', 'SODIUM', 120),
             ('6b2e0d7c-0000-4000-8000-0000000002a2', 'GLUCIDES', 12), ('6b2e0d7c-0000-4000-8000-0000000002a2', 'FIBRES', 0),
             ('6b2e0d7c-0000-4000-8000-0000000002a2', 'SUCRES', 12), ('6b2e0d7c-0000-4000-8000-0000000002a2', 'PROTEINES', 9),
             ('6b2e0d7c-0000-4000-8000-0000000002a2', 'CALCIUM', 300),
             ('6b2e0d7c-0000-4000-8000-0000000002a3', 'ENERGIE', 364), ('6b2e0d7c-0000-4000-8000-0000000002a3', 'LIPIDES', 1),
             ('6b2e0d7c-0000-4000-8000-0000000002a3', 'LIPIDES_SATURES', 0.2), ('6b2e0d7c-0000-4000-8000-0000000002a3', 'LIPIDES_TRANS', 0),
             ('6b2e0d7c-0000-4000-8000-0000000002a3', 'CHOLESTEROL', 0), ('6b2e0d7c-0000-4000-8000-0000000002a3', 'SODIUM', 2),
             ('6b2e0d7c-0000-4000-8000-0000000002a3', 'GLUCIDES', 76), ('6b2e0d7c-0000-4000-8000-0000000002a3', 'FIBRES', 2.7),
             ('6b2e0d7c-0000-4000-8000-0000000002a3', 'SUCRES', 0.3), ('6b2e0d7c-0000-4000-8000-0000000002a3', 'PROTEINES', 10),
             ('6b2e0d7c-0000-4000-8000-0000000002a3', 'FER', 4.6),
             ('6b2e0d7c-0000-4000-8000-0000000002a5', 'ENERGIE', 144), ('6b2e0d7c-0000-4000-8000-0000000002a5', 'LIPIDES', 8.7),
             ('6b2e0d7c-0000-4000-8000-0000000002a5', 'LIPIDES_SATURES', 1.3), ('6b2e0d7c-0000-4000-8000-0000000002a5', 'LIPIDES_TRANS', 0),
             ('6b2e0d7c-0000-4000-8000-0000000002a5', 'CHOLESTEROL', 0), ('6b2e0d7c-0000-4000-8000-0000000002a5', 'SODIUM', 14),
             ('6b2e0d7c-0000-4000-8000-0000000002a5', 'GLUCIDES', 2.8), ('6b2e0d7c-0000-4000-8000-0000000002a5', 'FIBRES', 2.3),
             ('6b2e0d7c-0000-4000-8000-0000000002a5', 'SUCRES', 0.6), ('6b2e0d7c-0000-4000-8000-0000000002a5', 'PROTEINES', 15.8))
         AS n(denree, nutriment, quantite);
--rollback DELETE FROM catalogue.nutriment_denree WHERE denree_id IN ('6b2e0d7c-0000-4000-8000-0000000002a2', '6b2e0d7c-0000-4000-8000-0000000002a3', '6b2e0d7c-0000-4000-8000-0000000002a5');
--rollback UPDATE catalogue.denree SET base_nutritive = NULL, portion_valeur = NULL, portion_unite_id = NULL, source_valeurs = NULL WHERE id IN ('6b2e0d7c-0000-4000-8000-0000000002a2', '6b2e0d7c-0000-4000-8000-0000000002a3', '6b2e0d7c-0000-4000-8000-0000000002a5');
--rollback DELETE FROM catalogue.conversion_unite WHERE unite_id = md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'G')::uuid;
