--liquibase formatted sql

--changeset vinafood:referentiel:volume-vf54-retrait-pharmacie context:volume
-- VF-54 : le jeu « volume » du socle (VM-01, VM-04) créait, pour les tenants de mesure, les catalogues de la pharmacie (voies
-- d'administration, unités de dose, médicaments antimicrobiens), leurs correspondances du système source fictif et la désignation
-- du rôle pharmacie.medicament, qu'aucun module de VinaFoodService ne lit. Retrait idempotent, dans l'ordre des clés étrangères ;
-- les jeux d'origine restent intacts (somme de contrôle).
DELETE FROM referentiel.correspondance_code c USING referentiel.catalogue k
WHERE c.locataire_id = k.locataire_id AND c.catalogue_id = k.id
  AND k.code IN ('medicament-antimicrobien', 'voie-administration', 'unite-dose')
  AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
DELETE FROM referentiel.designation_catalogue WHERE role = 'pharmacie.medicament'
  AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
DELETE FROM referentiel.valeur_catalogue v USING referentiel.catalogue k
WHERE v.locataire_id = k.locataire_id AND v.catalogue_id = k.id
  AND k.code IN ('medicament-antimicrobien', 'voie-administration', 'unite-dose')
  AND k.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
DELETE FROM referentiel.catalogue WHERE code IN ('medicament-antimicrobien', 'voie-administration', 'unite-dose')
  AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback SELECT 1;
