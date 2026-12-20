--liquibase formatted sql

--changeset vinafood:identite:demo-vf57-mot-de-passe-demonstration context:demo
-- VF-57 : l'empreinte Argon2id du compte local de démonstration (changeset demo-005-connexion-locale) est restée celle du mot de
-- passe du socle (ADR 0100), alors que le mot de passe DE DÉMONSTRATION documenté, public, est Demo-VinaFoodService-2026!
-- (docs/connexion-demonstration.md). Remplacement de cette seule empreinte : un mot de passe déjà changé sur la base est conservé.
-- Le changeset d'origine reste intact (somme de contrôle des bases existantes). Contexte demo seulement ; aucune donnée client.
UPDATE identite.compte_local
SET empreinte_mot_de_passe = '$argon2id$v=19$m=19456,t=2,p=1$qVx1tSd+X5QPGbGPJa1odA$gTCQuPLrITv/Y9GWgHgz/aOOE+mYAjioNX5PmI8BJ9Q'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0'
  AND empreinte_mot_de_passe = '$argon2id$v=19$m=19456,t=2,p=1$fTUPYRmzVxCtVe++oj/iLw$HBi2NQEi3nMF/zCXiO2ojzNVzbVdrOAPLBHzYaKJzyY';
--rollback SELECT 1;

--changeset vinafood:identite:volume-vf57-mot-de-passe-demonstration context:volume
-- VF-57 : même remplacement pour les comptes locaux des tenants FICTIFS de mesure (changeset volume-vm13b-signature, plan JMeter vm13).
UPDATE identite.compte_local
SET empreinte_mot_de_passe = '$argon2id$v=19$m=19456,t=2,p=1$qVx1tSd+X5QPGbGPJa1odA$gTCQuPLrITv/Y9GWgHgz/aOOE+mYAjioNX5PmI8BJ9Q'
WHERE courriel = 'developpeur-local@volume.vinafood.invalid'
  AND empreinte_mot_de_passe = '$argon2id$v=19$m=19456,t=2,p=1$fTUPYRmzVxCtVe++oj/iLw$HBi2NQEi3nMF/zCXiO2ojzNVzbVdrOAPLBHzYaKJzyY';
--rollback SELECT 1;
