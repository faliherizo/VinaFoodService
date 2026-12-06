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
