--liquibase formatted sql

--changeset vinafood:identite:vf76-journal-acces-sujet-index
-- VF-76 (ADR 0196) : la détection d'accès anormaux compte les entrées d'un sujet depuis le début de la fenêtre
-- (locataire_id = ? AND sujet = ? AND horodatage >= ? AND nature IN (…)). Égalités d'abord, plage ensuite : l'index ne lit que
-- les entrées du sujet dans la fenêtre. Partiel : les refus sans sujet (identifiant inconnu) ne sont jamais comptés.
CREATE INDEX journal_acces_sujet_ix ON identite.journal_acces (locataire_id, sujet, horodatage DESC) WHERE sujet IS NOT NULL;
--rollback DROP INDEX identite.journal_acces_sujet_ix;
