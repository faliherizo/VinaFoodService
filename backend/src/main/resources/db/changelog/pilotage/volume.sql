--liquibase formatted sql

--changeset vinafood:pilotage:volume-001-permissions context:volume
-- Jeu « volume » (VF-24, données FICTIVES) : le rôle d'administration fictif des trois tenants de mesure lit les rapports de
-- coûts ; les faits sont ceux du jeu VF-13 (90 jours de production sur 22 sites).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'pilotage.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'pilotage.lire' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');

--changeset vinafood:pilotage:volume-002-composition-tableau-de-bord context:volume
-- Jeu « volume » (VF-25, données FICTIVES) : les trois tenants de mesure retiennent les huit indicateurs du tableau de bord, pour
-- que le plan JMeter vf25 mesure le cas le plus lourd (huit sources, 22 sites).
INSERT INTO configuration.tableau_de_bord (locataire_id, indicateurs)
SELECT t.id::uuid, '["COUTS_SERVIS", "PRESENCES_PREVUES", "PERTES", "COMMANDES_A_VALIDER", "COMMANDES_ENVOYEES", "VALEUR_INVENTAIRE",
  "DENREES_A_SURVEILLER", "CYCLES_EN_VALIDATION"]'::jsonb
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
ON CONFLICT (locataire_id) DO NOTHING;
--rollback DELETE FROM configuration.tableau_de_bord WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');

--changeset vinafood:pilotage:volume-003-alertes context:volume
-- Jeu « volume » (VF-14, données FICTIVES) : le rôle d'administration fictif des trois tenants de mesure configure les alertes ;
-- leurs réglages restent ceux par défaut (aucune ligne), pour que le plan JMeter vf14 mesure les alertes calculées sur 22 sites.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'pilotage.alertes.configurer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'pilotage.alertes.configurer' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
