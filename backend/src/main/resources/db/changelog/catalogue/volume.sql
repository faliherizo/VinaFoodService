--liquibase formatted sql

--changeset vinafood:catalogue:volume-001-denrees context:volume
-- Jeu « volume » VF-02 : 2 000 denrées par tenant de mesure, chacune avec un allergène sur trois, deux nutriments et un article
-- d'un des fournisseurs du jeu (organisation/partenaires.sql, P4 à P8), pour le plan JMeter vf02 (liste filtrée, recherche par
-- code fournisseur, fiche). Catégories et unités : identifiants stables propres au jeu (aucun catalogue désigné n'est lu en lecture).
INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id, base_nutritive, modifie_par)
SELECT l.locataire::uuid, md5(l.locataire || 'denree' || n)::uuid, 'DEN-' || lpad(n::text, 5, '0'), 'Denrée ' || n,
       md5(l.locataire || 'categorie' || (n % 8))::uuid, md5(l.locataire || 'unite' || (n % 4))::uuid, 'CENT_GRAMMES', 'volume'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 2000) AS n;
INSERT INTO catalogue.nutriment_denree (locataire_id, denree_id, nutriment, quantite)
SELECT d.locataire_id, d.id, x.nutriment, 10 + (abs(hashtext(d.id::text)) % 400)
FROM catalogue.denree d CROSS JOIN (VALUES ('ENERGIE'), ('SODIUM')) AS x(nutriment)
WHERE d.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO catalogue.allergene_denree (locataire_id, denree_id, allergene_id, presence)
SELECT d.locataire_id, d.id, md5(d.locataire_id::text || 'allergene' || (right(d.code, 2)::int % 12))::uuid, 'CONTIENT'
FROM catalogue.denree d
WHERE d.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND right(d.code, 5)::int % 3 = 0;
INSERT INTO catalogue.article_fournisseur (locataire_id, id, denree_id, fournisseur_id, code_produit, format, unite_commande_id,
                                          facteur, est_actif)
SELECT d.locataire_id, md5(d.id::text || 'article')::uuid, d.id, md5(d.locataire_id::text || 'P' || (4 + right(d.code, 5)::int % 5))::uuid,
       'F-' || right(d.code, 5), 'Caisse de 12', md5(d.locataire_id::text || 'unite' || 'caisse')::uuid, 12, TRUE
FROM catalogue.denree d
WHERE d.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM catalogue.article_fournisseur WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM catalogue.allergene_denree WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM catalogue.nutriment_denree WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM catalogue.denree WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
