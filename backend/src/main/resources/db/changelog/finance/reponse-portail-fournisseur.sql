--liquibase formatted sql

--changeset vinafood:finance:vf46-reponse-portail-fournisseur
-- VF-46 (EF-43 ; ADR 0174) : la réponse à une demande garde son canal, déterminé par le serveur (consignée par l'acheteur ou donnée
-- par le fournisseur dans le portail) ; les réponses antérieures ont toutes été consignées. Le tenant choisit qui répond (défaut :
-- l'un et l'autre).
ALTER TABLE finance.demande_ajustement ADD COLUMN reponse_canal VARCHAR(20);
UPDATE finance.demande_ajustement SET reponse_canal = 'CONSIGNEE' WHERE reponse_le IS NOT NULL;
ALTER TABLE finance.demande_ajustement ADD CONSTRAINT demande_ajustement_canal_ck
    CHECK (reponse_canal IN ('CONSIGNEE', 'PORTAIL_FOURNISSEUR') AND reponse_le IS NOT NULL OR reponse_canal IS NULL AND reponse_le IS NULL);
GRANT UPDATE (reponse_canal) ON finance.demande_ajustement TO ${role_application};
ALTER TABLE finance.parametres_controle ADD COLUMN reponse_demandes VARCHAR(12) NOT NULL DEFAULT 'LES_DEUX';
ALTER TABLE finance.parametres_controle ADD CONSTRAINT parametres_controle_reponse_ck
    CHECK (reponse_demandes IN ('ACHETEUR', 'FOURNISSEUR', 'LES_DEUX'));
--rollback ALTER TABLE finance.parametres_controle DROP COLUMN reponse_demandes;
--rollback ALTER TABLE finance.demande_ajustement DROP COLUMN reponse_canal;

--changeset vinafood:finance:demo-vf46-reponse-portail context:demo
-- Démonstration VF-46 (données FICTIVES) : le rôle « fournisseur (portail) » fictif répond lui-même aux demandes émises à son nom ;
-- le rôle d'administration fictif la reçoit aussi pour ouvrir l'écran « Mes crédits et charges » (liste des écrans e2e) : sans
-- rattachement, sa portée est le tenant et sa réponse est consignée (canal CONSIGNEE), jamais celle du portail.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || r.role)::uuid,
       'finance.controle.repondre'
FROM (VALUES ('role-fournisseur-portail'), ('role-administrateur')) AS r(role)
ON CONFLICT DO NOTHING;
--rollback DELETE FROM identite.permission_role WHERE permission = 'finance.controle.repondre' AND locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
