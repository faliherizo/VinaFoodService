--liquibase formatted sql

--changeset vinafood:integration:vf53-avis-livraison-par-commande
-- VF-53 (EF-41) : la réception lit l'avis de livraison le plus récent de sa commande ; index par commande, du plus récent au plus
-- ancien. Le lot et la date de péremption annoncés par ligne restent dans le JSON des lignes (aucune colonne nouvelle).
CREATE INDEX avis_livraison_par_commande_ix ON integration.avis_livraison (locataire_id, commande_id, recu_le DESC, id DESC);
--rollback DROP INDEX integration.avis_livraison_par_commande_ix;


--changeset vinafood:integration:vf53-demo-avis-lots context:demo
-- Démonstration VF-53 (données FICTIVES) : l'avis fictif ASN-DEMO-0001 de la commande C-2026-0003 annonce un lot et une date de
-- péremption pour l'article livré en quantité moindre, que la réception propose à la saisie.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
UPDATE integration.avis_livraison
SET lignes = '[{"code":"DN-44120","quantite":2,"remplace":null,"lot":"LOT-DEMO-2611","peremption":"2027-01-15"},{"code":"DN-20410","quantite":1,"remplace":null,"lot":null,"peremption":null}]'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = md5('VF28-A1')::uuid;
--rollback UPDATE integration.avis_livraison SET lignes = '[{"code":"DN-44120","quantite":2,"remplace":null},{"code":"DN-20410","quantite":1,"remplace":null}]' WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = md5('VF28-A1')::uuid;
