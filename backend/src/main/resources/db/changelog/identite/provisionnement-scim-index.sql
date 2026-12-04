--liquibase formatted sql

--changeset vinafood:identite:vf26-provisionnement-scim-index
-- VF-26 (ADR 0111), revue : le filtre SCIM « externalId eq » sur les groupes lit cet index plutôt que toute la table du tenant.
-- Le tri des comptes suit lower(nom_utilisateur), que sert déjà l'index d'unicité compte_provisionne_nom_uk.
CREATE INDEX groupe_provisionne_externe_ix ON identite.groupe_provisionne (locataire_id, identifiant_externe);
-- Le retour en arrière de ce changeset précède celui de vf26-provisionnement-scim, qui rétablit la contrainte de source sans
-- « federation » : les attributions posées par les groupes provisionnés sont retirées d'abord, sans toucher aux autres sources.
--rollback DELETE FROM identite.attribution WHERE source = 'federation';
--rollback DROP INDEX identite.groupe_provisionne_externe_ix;
