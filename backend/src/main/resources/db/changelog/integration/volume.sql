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


--changeset vinafood:integration:volume-003-connecteur-financier context:volume
-- Jeu « volume » (VF-27, données FICTIVES) : chacun des trois tenants de mesure a un connecteur financier « demonstration » (aucun
-- appel réseau, aucun secret), chargé à la demande seulement ; le tir JMeter vf27 lit le connecteur, les correspondances, la boîte
-- d'envoi et les chargements, et déclenche des chargements de budgets (lignes en quarantaine faute de correspondance).
INSERT INTO integration.connecteur_comptable (locataire_id, protocole, adresse, jeton, secret_reference, capacites, frequence_budgets_heures,
                                              frequence_factures_heures, actif, version, modifie_par, modifie_le, echecs_consecutifs)
SELECT t.id::uuid, 'demonstration', NULL, NULL, NULL, 'BUDGETS,FACTURES,PAIEMENTS,ENGAGEMENTS,DEMANDES', 0, 0, true, 1, 'volume',
       TIMESTAMPTZ '2026-12-01 09:00:00-05', 0
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
ON CONFLICT DO NOTHING;
--rollback DELETE FROM integration.connecteur_comptable WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
