--liquibase formatted sql

--changeset vinafood:tarification:volume-001-listes-prix context:volume
-- Jeu « volume » VF-03 : 52 listes de prix appliquées par tenant de mesure, une par semaine de 2026, chacune pour tous les articles
-- de l'un des fournisseurs du jeu (catalogue/volume.sql, P4 à P8, environ 400 articles), avec leurs prix ; pour le plan JMeter vf03
-- (listes, fiche, lignes, prix en vigueur au chargement).
INSERT INTO tarification.liste_prix (locataire_id, id, fournisseur_id, en_vigueur_le, source, etat, nombre_lignes, en_quarantaine,
                                     en_erreur, charge_par, charge_le, version, modifie_par, modifie_le)
SELECT l.locataire::uuid, md5(l.locataire || 'liste-prix' || n)::uuid, md5(l.locataire || 'P' || (4 + n % 5))::uuid,
       DATE '2026-01-05' + 7 * (n - 1), 'FICHIER', 'APPLIQUEE',
       (SELECT count(*) FROM catalogue.article_fournisseur a WHERE a.locataire_id = l.locataire::uuid
                                                              AND a.fournisseur_id = md5(l.locataire || 'P' || (4 + n % 5))::uuid),
       0, 0, 'volume', TIMESTAMPTZ '2026-01-02 08:00:00-05' + (n - 1) * INTERVAL '7 days', 0, 'volume',
       TIMESTAMPTZ '2026-01-02 08:00:00-05' + (n - 1) * INTERVAL '7 days'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'),
             ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS l(locataire)
CROSS JOIN generate_series(1, 52) AS n;
INSERT INTO tarification.ligne_liste_prix (locataire_id, liste_id, numero, code_produit, prix_saisi, article_id, denree_id, designation,
                                           format, prix, statut)
SELECT l.locataire_id, l.id, 1 + row_number() OVER (PARTITION BY l.id ORDER BY a.code_produit), a.code_produit,
       round(10 + abs(hashtext(a.id::text || l.id::text)) % 9000 / 100.0, 2)::text, a.id, a.denree_id, d.nom, a.format,
       round(10 + abs(hashtext(a.id::text || l.id::text)) % 9000 / 100.0, 2), 'APPLIQUEE'
FROM tarification.liste_prix l
JOIN catalogue.article_fournisseur a ON a.locataire_id = l.locataire_id AND a.fournisseur_id = l.fournisseur_id
JOIN catalogue.denree d ON d.locataire_id = a.locataire_id AND d.id = a.denree_id
WHERE l.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO tarification.prix (locataire_id, id, article_id, fournisseur_id, denree_id, montant, en_vigueur_le, source, liste_id,
                               numero_ligne, cree_par, cree_le)
SELECT g.locataire_id, md5(g.liste_id::text || 'prix' || g.numero)::uuid, g.article_id, l.fournisseur_id, g.denree_id, g.prix,
       l.en_vigueur_le, l.source, g.liste_id, g.numero, 'volume', l.charge_le
FROM tarification.ligne_liste_prix g
JOIN tarification.liste_prix l ON l.locataire_id = g.locataire_id AND l.id = g.liste_id
WHERE g.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%'
ORDER BY l.en_vigueur_le, g.numero;
--rollback DELETE FROM tarification.prix WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM tarification.ligne_liste_prix WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM tarification.liste_prix WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';

--changeset vinafood:tarification:volume-002-permissions context:volume
-- Jeu « volume » (VF-03) : le rôle d'administration fictif des trois tenants de mesure reçoit les permissions du module
-- tarification, pour le plan JMeter vf03.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('tarification.lire'), ('tarification.charger'), ('tarification.ecrire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('tarification.lire', 'tarification.charger', 'tarification.ecrire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
