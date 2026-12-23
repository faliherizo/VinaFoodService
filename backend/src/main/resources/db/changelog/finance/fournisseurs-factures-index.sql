--liquibase formatted sql

--changeset vinafood:finance:vf84-facture-fournisseur-index
-- VF-84 (ENF-12) : la liste des fournisseurs facturés (ControlePrixLectureAdaptateur.fournisseurs) garde le dernier nom saisi de
-- chaque fournisseur : row_number() over (partition by fournisseur_id order by saisie_le desc, id) sur les factures du tenant.
-- L'index rend les factures déjà dans cet ordre, et le nom inclus évite la table (parcours d'index seul) : plus de tri ni de
-- débordement sur disque. Sans le nom inclus, le planificateur ne s'en sert pas (mesure dans docs/stories/VF-84.md).
CREATE INDEX facture_fournisseur_saisie_ix ON finance.facture (locataire_id, fournisseur_id, saisie_le DESC, id)
    INCLUDE (fournisseur_nom);
--rollback DROP INDEX finance.facture_fournisseur_saisie_ix;
