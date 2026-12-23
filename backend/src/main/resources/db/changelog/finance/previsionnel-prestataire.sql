--liquibase formatted sql

--changeset vinafood:finance:vf75-previsionnel-prestataire
-- VF-75 (EF-52, ENF-24 ; ADR 0195) : chaque prévisionnel saisi porte le prestataire de la personne qui l'a écrit, rempli par le serveur
-- à partir de sa portée, jamais d'un paramètre du client ; nul pour le donneur d'ordre. Un prestataire ne relit que ses saisies, le
-- donneur d'ordre les voit toutes. Aucune reprise : les saisies antérieures restent nulles (non attribuées), visibles du seul donneur
-- d'ordre ; le prestataire qui les avait écrites les ressaisit au besoin. Aucune clé étrangère : le prestataire est une organisation
-- partenaire du module organisation, lue par sa couche anticorruption (comme finance.budget.prestataire_id).
ALTER TABLE finance.previsionnel_saisi ADD COLUMN prestataire_id UUID;
--rollback ALTER TABLE finance.previsionnel_saisi DROP COLUMN prestataire_id;
