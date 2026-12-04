--liquibase formatted sql

--changeset vinafood:tarification:002-variation-elargie
-- VF-03, revue : NUMERIC(9, 1) plafonnait la variation à 99 999 999,9 %, alors qu'un prix admis peut passer de 0,0001 à
-- 1 000 000 (Montant), soit près de 10^12 % : l'insertion échouait et le chargement entier tombait en erreur serveur.
-- NUMERIC(16, 1) couvre tout l'intervalle des montants admis. Changeset ajouté, le 001 n'est pas réécrit : une base déjà
-- migrée doit recevoir l'élargissement.
ALTER TABLE tarification.ligne_liste_prix ALTER COLUMN variation TYPE NUMERIC(16, 1);
--rollback ALTER TABLE tarification.ligne_liste_prix ALTER COLUMN variation TYPE NUMERIC(9, 1);
