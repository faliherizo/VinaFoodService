--liquibase formatted sql

--changeset vinafood:inventaire:volume-001-permissions-journal context:volume
-- Jeu « volume » (VF-11, données FICTIVES) : permissions du module inventaire au rôle d'administration fictif des trois tenants
-- de mesure, et une entrée par denrée (2 000) à l'installation 1 de chacun, pour le plan JMeter vf11 (inventaire théorique,
-- valeur par site et journal paginé à pleine charge). Identifiant d'un mouvement = md5(denrée || 'VF11-E').
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('inventaire.lire'), ('inventaire.ecrire'), ('inventaire.configurer')) AS p(permission);
INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur, auteur,
                                  survenu_le)
SELECT d.locataire_id, md5(d.id::text || 'VF11-E')::uuid, md5(d.locataire_id::text || 'I' || 1)::uuid, d.id, 'ENTREE',
       10 + abs(hashtext(d.id::text)) % 90, d.unite_principale_id, 2.500000, (10 + abs(hashtext(d.id::text)) % 90) * 2.5, 'volume',
       TIMESTAMPTZ '2026-11-02 08:00:00-05'
FROM catalogue.denree d
WHERE d.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM inventaire.mouvement WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'inventaire.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');

--changeset vinafood:inventaire:volume-002-lots-congelation context:volume
-- Jeu « volume » (VF-12, données FICTIVES ; EF-34, EF-44) : catalogue « Durées de conservation » désigné pour les trois tenants de
-- mesure ; à l'installation 1 de chacun, un lot par denrée (2 000, péremptions étalées sur 60 jours, la moitié de l'entrée de
-- volume-001) et, pour une denrée sur dix, un lot congelé de 1 kg inscrit au registre (environ 200), pour le plan JMeter vf12 (lots
-- paginés, lots à échéance, registre de congélation et références de congélation à pleine charge).
-- Identifiants : catalogue = md5(tenant || 'VF12-K'), valeur = md5(tenant || 'VF12-D' || code), lot = md5(denrée || 'VF12-L'),
-- lot congelé = md5(denrée || 'VF12-G'), congélation = md5(denrée || 'VF12-C').
INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles)
SELECT t.id::uuid, md5(t.id || 'VF12-K')::uuid, 'duree-conservation', '{"fr-CA": "Durées de conservation", "en-CA": "Storage times"}'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du)
SELECT t.id::uuid, md5(t.id || 'VF12-D' || v.code)::uuid, md5(t.id || 'VF12-K')::uuid, v.code, v.libelles::jsonb, v.ordre,
       DATE '2020-01-01'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('P14D', '{"fr-CA": "14 jours", "en-CA": "14 days"}', 10),
                   ('P3M', '{"fr-CA": "3 mois", "en-CA": "3 months"}', 20)) AS v(code, libelles, ordre);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, 'inventaire.durees-conservation', md5(t.id || 'VF12-K')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO inventaire.lot (locataire_id, id, site_id, denree_id, unite_id, numero, peremption, lieu_id, congele_le, parent_id,
                            cree_par, cree_le)
SELECT d.locataire_id, md5(d.id::text || 'VF12-L')::uuid, md5(d.locataire_id::text || 'I' || 1)::uuid, d.id, d.unite_principale_id,
       'V-' || left(d.id::text, 8), DATE '2026-11-20' + abs(hashtext(d.id::text)) % 60, NULL, NULL, NULL, 'volume',
       TIMESTAMPTZ '2026-11-02 08:00:00-05'
FROM catalogue.denree d
WHERE d.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO inventaire.imputation_lot (locataire_id, lot_id, quantite, raison, mouvement_id, auteur, survenu_le)
SELECT d.locataire_id, md5(d.id::text || 'VF12-L')::uuid, (10 + abs(hashtext(d.id::text)) % 90) / 2.0, 'CREATION',
       md5(d.id::text || 'VF11-E')::uuid, 'volume', TIMESTAMPTZ '2026-11-02 08:00:00-05'
FROM catalogue.denree d
WHERE d.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO inventaire.lot (locataire_id, id, site_id, denree_id, unite_id, numero, peremption, lieu_id, congele_le, parent_id,
                            cree_par, cree_le)
SELECT d.locataire_id, md5(d.id::text || 'VF12-G')::uuid, md5(d.locataire_id::text || 'I' || 1)::uuid, d.id, d.unite_principale_id,
       NULL, DATE '2027-02-02', NULL, DATE '2026-11-02', md5(d.id::text || 'VF12-L')::uuid, 'volume', TIMESTAMPTZ '2026-11-02 09:00:00-05'
FROM catalogue.denree d
WHERE d.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND abs(hashtext(d.id::text)) % 10 = 0;
INSERT INTO inventaire.imputation_lot (locataire_id, lot_id, quantite, raison, mouvement_id, auteur, survenu_le)
SELECT d.locataire_id, l.lot, l.quantite, 'CONGELATION', NULL, 'volume', TIMESTAMPTZ '2026-11-02 09:00:00-05'
FROM catalogue.denree d
CROSS JOIN LATERAL (VALUES (md5(d.id::text || 'VF12-L')::uuid, -1.000), (md5(d.id::text || 'VF12-G')::uuid, 1.000)) AS l(lot, quantite)
WHERE d.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND abs(hashtext(d.id::text)) % 10 = 0;
INSERT INTO inventaire.congelation (locataire_id, id, site_id, type_produit, nom_produit, denree_id, lot_id, surplus_id, quantite,
                                    unite_id, congele_le, duree_id, duree_code, lieu_id, nom_lieu, precision_emplacement,
                                    utiliser_au_plus_tard, auteur, enregistre_le)
SELECT d.locataire_id, md5(d.id::text || 'VF12-C')::uuid, md5(d.locataire_id::text || 'I' || 1)::uuid, 'DENREE', d.nom, d.id,
       md5(d.id::text || 'VF12-G')::uuid, NULL, 1.000, d.unite_principale_id, DATE '2026-11-02',
       md5(d.locataire_id::text || 'VF12-D' || 'P3M')::uuid, 'P3M', s.id, s.nom, NULL, DATE '2027-02-02', 'volume',
       TIMESTAMPTZ '2026-11-02 09:00:00-05'
FROM catalogue.denree d
JOIN organisation.lieu_stockage s ON s.locataire_id = d.locataire_id
     AND s.installation_id = md5(d.locataire_id::text || 'I' || 1)::uuid AND s.code = 'U-01'
WHERE d.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND abs(hashtext(d.id::text)) % 10 = 0;
--rollback DELETE FROM inventaire.congelation WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM inventaire.imputation_lot WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM inventaire.lot WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND parent_id IS NOT NULL;
--rollback DELETE FROM inventaire.lot WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'inventaire.durees-conservation' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM referentiel.valeur_catalogue WHERE catalogue_id IN (SELECT id FROM referentiel.catalogue WHERE code = 'duree-conservation' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%');
--rollback DELETE FROM referentiel.catalogue WHERE code = 'duree-conservation' AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
