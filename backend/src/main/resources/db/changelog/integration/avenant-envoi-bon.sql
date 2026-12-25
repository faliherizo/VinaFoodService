--liquibase formatted sql

--changeset vinafood:integration:vf92-avenant-envoi-bon
-- VF-92 (EF-37, ADR 0206) : un avenant d'une commande envoyée est transmis par API comme un nouveau bon ; un envoi par commande et par
-- avenant (0 : bon d'origine). Écrit à l'insertion seulement : le rôle applicatif n'a pas UPDATE sur la colonne.
ALTER TABLE integration.envoi_bon ADD COLUMN avenant SMALLINT NOT NULL DEFAULT 0;
ALTER TABLE integration.envoi_bon ADD CONSTRAINT envoi_bon_avenant_ck CHECK (avenant BETWEEN 0 AND 99);
ALTER TABLE integration.envoi_bon DROP CONSTRAINT envoi_bon_commande_uk;
ALTER TABLE integration.envoi_bon ADD CONSTRAINT envoi_bon_commande_uk UNIQUE (locataire_id, commande_id, avenant);
-- Un bon remplacé par un avenant, ou d'une commande annulée, est retiré s'il n'a pas d'accusé : il ne part plus.
ALTER TABLE integration.envoi_bon DROP CONSTRAINT envoi_bon_etat_ck;
ALTER TABLE integration.envoi_bon ADD CONSTRAINT envoi_bon_etat_ck CHECK (etat IN ('EN_ATTENTE', 'ENVOYE', 'ABANDONNE', 'RETIRE')
    AND essais >= 0 AND (etat = 'EN_ATTENTE') = (prochain_essai IS NOT NULL) AND (etat = 'ENVOYE') = (envoye_le IS NOT NULL));
--rollback DELETE FROM integration.envoi_bon WHERE avenant > 0 OR etat = 'RETIRE';
--rollback ALTER TABLE integration.envoi_bon DROP CONSTRAINT envoi_bon_etat_ck;
--rollback ALTER TABLE integration.envoi_bon ADD CONSTRAINT envoi_bon_etat_ck CHECK (etat IN ('EN_ATTENTE', 'ENVOYE', 'ABANDONNE') AND essais >= 0 AND (etat = 'EN_ATTENTE') = (prochain_essai IS NOT NULL) AND (etat = 'ENVOYE') = (envoye_le IS NOT NULL));
--rollback ALTER TABLE integration.envoi_bon DROP CONSTRAINT envoi_bon_commande_uk;
--rollback ALTER TABLE integration.envoi_bon ADD CONSTRAINT envoi_bon_commande_uk UNIQUE (locataire_id, commande_id);
--rollback ALTER TABLE integration.envoi_bon DROP CONSTRAINT envoi_bon_avenant_ck;
--rollback ALTER TABLE integration.envoi_bon DROP COLUMN avenant;
