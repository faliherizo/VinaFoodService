--liquibase formatted sql

--changeset vinafood:finance:007-budget-periode-de-service
-- VF-45 (EF-51 à EF-53 ; ADR 0173, amende 0159) : un budget par site, exercice ET prestataire, borné à sa période de service dans
-- l'exercice. Tous les budgets existants couvrent l'exercice entier (un seul prestataire par site et exercice jusqu'ici) : la reprise
-- remplit leur période du 1er janvier au 31 décembre, puis la rend obligatoire. Le chevauchement de deux périodes d'un même site et
-- exercice est refusé par l'application (finance.budget.periodes-chevauchantes). Inclus après les jeux de démonstration et de volume.
ALTER TABLE finance.budget ADD COLUMN periode_du DATE;
ALTER TABLE finance.budget ADD COLUMN periode_au DATE;
UPDATE finance.budget SET periode_du = make_date(exercice, 1, 1), periode_au = make_date(exercice, 12, 31);
ALTER TABLE finance.budget ALTER COLUMN periode_du SET NOT NULL;
ALTER TABLE finance.budget ALTER COLUMN periode_au SET NOT NULL;
ALTER TABLE finance.budget ADD CONSTRAINT budget_periode_ck CHECK (periode_du <= periode_au
    AND EXTRACT(YEAR FROM periode_du) = exercice AND EXTRACT(YEAR FROM periode_au) = exercice);
ALTER TABLE finance.budget DROP CONSTRAINT budget_site_exercice_uk;
-- Un budget par site, exercice et prestataire : deux saisies simultanées pour le même prestataire, la seconde est refusée.
ALTER TABLE finance.budget ADD CONSTRAINT budget_site_exercice_prestataire_uk UNIQUE (locataire_id, site_id, exercice, prestataire_id);
--rollback ALTER TABLE finance.budget DROP CONSTRAINT budget_site_exercice_prestataire_uk;
--rollback ALTER TABLE finance.budget ADD CONSTRAINT budget_site_exercice_uk UNIQUE (locataire_id, site_id, exercice);
--rollback ALTER TABLE finance.budget DROP CONSTRAINT budget_periode_ck;
--rollback ALTER TABLE finance.budget DROP COLUMN periode_au;
--rollback ALTER TABLE finance.budget DROP COLUMN periode_du;
