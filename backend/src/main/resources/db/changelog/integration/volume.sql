--liquibase formatted sql

--changeset vinafood:integration:volume-001-permissions context:volume
--validCheckSum: ANY
-- integration.lire est déjà accordée au rôle d'administration par identite (demo-… et volume-…) : ce changeset échouait
-- sur une base vierge ; seule la permission manquante est ajoutée, et le retour arrière ne retire que integration.reprendre.
-- Jeu « volume » (VF-29, données FICTIVES) : le rôle d'administration fictif des trois tenants de mesure consulte et applique les
-- lots de reprise ; les lots sont déposés par le plan de charge (fichiers de denrées générés à chaque tir).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('integration.lire'), ('integration.reprendre')) AS p(permission)
ON CONFLICT DO NOTHING;
--rollback DELETE FROM identite.permission_role WHERE permission = 'integration.reprendre' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');


--changeset vinafood:integration:volume-002-echanges-fournisseurs context:volume
-- Jeu « volume » (VF-28, données FICTIVES) : le rôle d'administration fictif des trois tenants de mesure règle et exploite les
-- connecteurs fournisseurs et lit les avis de livraison ; connecteurs, journal et avis sont produits par le plan de charge.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('integration.connecter'), ('integration.avis.lire')) AS p(permission)
ON CONFLICT DO NOTHING;
--rollback DELETE FROM identite.permission_role WHERE permission IN ('integration.connecter', 'integration.avis.lire') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
