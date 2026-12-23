--liquibase formatted sql

--changeset vinafood:referentiel:volume-vf78-catalogue-articles context:volume
-- VF-78 : le jeu « volume » des catalogues (MT-04, volume-002) mesurait la traduction des codes sur un catalogue « pathogene »
-- de 300 valeurs et 5 000 correspondances SIL-P (codes d'un laboratoire). Il devient un catalogue d'articles de fournisseur de
-- même taille : 300 valeurs « Article n » (A001…A300) et 5 000 correspondances du système FOURN-P (SRC-00001…SRC-05000), qui
-- traduisent les codes d'articles reçus d'un fournisseur. Identifiants : catalogue = md5(tenant || 'K' || 'article-fournisseur'),
-- valeur = md5(tenant || 'V' || n) et correspondance = md5(tenant || 'C' || n), ceux de l'ancien jeu, libérés d'abord ;
-- perf/outils/generer-donnees les recalcule sans lire la base. Retrait dans l'ordre des clés étrangères, puis insertion :
-- idempotent ; volume-002 reste intact (somme de contrôle). Le catalogue « type-installation » est inchangé.
-- Retour arrière fidèle : le catalogue d'articles est retiré, puis « pathogene » est recréé comme volume-002 l'avait fait
-- (mêmes identifiants, 300 valeurs, 5 000 correspondances SIL-P), pour les seuls tenants où volume-002 a joué (catalogue
-- « type-installation » présent).
DELETE FROM referentiel.correspondance_code c USING referentiel.catalogue k
WHERE c.locataire_id = k.locataire_id AND c.catalogue_id = k.id
  AND k.code = 'pathogene' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
DELETE FROM referentiel.designation_catalogue d USING referentiel.catalogue k
WHERE d.locataire_id = k.locataire_id AND d.catalogue_id = k.id
  AND k.code = 'pathogene' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
DELETE FROM referentiel.valeur_catalogue v USING referentiel.catalogue k
WHERE v.locataire_id = k.locataire_id AND v.catalogue_id = k.id
  AND k.code = 'pathogene' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
DELETE FROM referentiel.catalogue WHERE code = 'pathogene' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT l.locataire::uuid, md5(l.locataire || 'K' || 'article-fournisseur')::uuid, 'article-fournisseur',
       '{"fr-CA": "Articles du fournisseur"}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
ON CONFLICT DO NOTHING;
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT k.locataire_id, md5(k.locataire_id::text || 'V' || n)::uuid, k.id, 'A' || lpad(n::text, 3, '0'),
       jsonb_build_object('fr-CA', 'Article ' || n), n, DATE '2020-01-01'
FROM referentiel.catalogue k CROSS JOIN generate_series(1, 300) AS n
WHERE k.code = 'article-fournisseur' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%'
ON CONFLICT DO NOTHING;
INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id,
                                             effet_du)
SELECT k.locataire_id, md5(k.locataire_id::text || 'C' || n)::uuid, k.id, 'FOURN-P', 'SRC-' || lpad(n::text, 5, '0'),
       md5(k.locataire_id::text || 'V' || (n % 300 + 1))::uuid, DATE '2020-01-01'
FROM referentiel.catalogue k CROSS JOIN generate_series(1, 5000) AS n
WHERE k.code = 'article-fournisseur' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%'
ON CONFLICT DO NOTHING;
--rollback DELETE FROM referentiel.correspondance_code c USING referentiel.catalogue k WHERE c.locataire_id = k.locataire_id AND c.catalogue_id = k.id AND k.code = 'article-fournisseur' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.valeur_catalogue v USING referentiel.catalogue k WHERE v.locataire_id = k.locataire_id AND v.catalogue_id = k.id AND k.code = 'article-fournisseur' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.catalogue WHERE code = 'article-fournisseur' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) SELECT k.locataire_id, md5(k.locataire_id::text || 'K' || 'pathogene')::uuid, 'pathogene', '{"fr-CA": "Pathogènes"}'::jsonb FROM referentiel.catalogue k WHERE k.code = 'type-installation' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' ON CONFLICT DO NOTHING;
--rollback INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) SELECT k.locataire_id, md5(k.locataire_id::text || 'V' || n)::uuid, k.id, 'P' || lpad(n::text, 3, '0'), jsonb_build_object('fr-CA', 'Pathogène ' || n), n, DATE '2020-01-01' FROM referentiel.catalogue k CROSS JOIN generate_series(1, 300) AS n WHERE k.code = 'pathogene' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' ON CONFLICT DO NOTHING;
--rollback INSERT INTO referentiel.correspondance_code (locataire_id, id, catalogue_id, systeme_source, code_source, valeur_catalogue_id, effet_du) SELECT k.locataire_id, md5(k.locataire_id::text || 'C' || n)::uuid, k.id, 'SIL-P', 'SRC-' || lpad(n::text, 5, '0'), md5(k.locataire_id::text || 'V' || (n % 300 + 1))::uuid, DATE '2020-01-01' FROM referentiel.catalogue k CROSS JOIN generate_series(1, 5000) AS n WHERE k.code = 'pathogene' AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' ON CONFLICT DO NOTHING;
