--liquibase formatted sql

--changeset vinafood:tarification:demo-001-listes-contrat context:demo
-- Démonstration VF-03 (données FICTIVES) : deux listes de prix du fournisseur de démonstration (VF-01b) pour les deux articles du
-- catalogue de démonstration (VF-02) — une appliquée, une en examen dont la ligne du poulet varie de +27,3 % (au-delà du seuil par
-- défaut de 25 %) — et un contrat qui dessert le camp de démonstration, avec un prix convenu.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO tarification.liste_prix (locataire_id, id, fournisseur_id, en_vigueur_le, source, etat, nombre_lignes, en_quarantaine,
                                     en_erreur, charge_par, charge_le, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000003a1', '6b2e0d7c-0000-4000-8000-0000000000e2',
        DATE '2026-11-02', 'FICHIER', 'APPLIQUEE', 2, 0, 0, 'demonstration', TIMESTAMPTZ '2026-11-01 14:00:00-04', 0, 'demonstration',
        TIMESTAMPTZ '2026-11-01 14:00:00-04'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000003a2', '6b2e0d7c-0000-4000-8000-0000000000e2',
        DATE '2026-11-30', 'FICHIER', 'EN_EXAMEN', 2, 1, 0, 'demonstration', TIMESTAMPTZ '2026-11-29 09:30:00-05', 0, 'demonstration',
        TIMESTAMPTZ '2026-11-29 09:30:00-05');
INSERT INTO tarification.ligne_liste_prix (locataire_id, liste_id, numero, code_produit, prix_saisi, article_id, denree_id, designation,
                                           format, prix, ancien_prix, variation, statut)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, l.liste::uuid, l.numero, l.code, l.saisi, l.article::uuid, l.denree::uuid,
       l.designation, l.format, l.prix, l.ancien, l.variation, l.statut
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000003a1', 2, 'DN-44120', '89.50', '6b2e0d7c-0000-4000-8000-0000000002b1',
              '6b2e0d7c-0000-4000-8000-0000000002a1', 'Poitrine de poulet désossée', 'Caisse de 4 × 4,5 kg', 89.5, NULL::numeric,
              NULL::numeric, 'APPLIQUEE'),
             ('6b2e0d7c-0000-4000-8000-0000000003a1', 3, 'DN-20410', '21.40', '6b2e0d7c-0000-4000-8000-0000000002b2',
              '6b2e0d7c-0000-4000-8000-0000000002a2', 'Lait 2 %', 'Caisse de 4 × 4 l', 21.4, NULL, NULL, 'APPLIQUEE'),
             ('6b2e0d7c-0000-4000-8000-0000000003a2', 2, 'DN-44120', '113.90', '6b2e0d7c-0000-4000-8000-0000000002b1',
              '6b2e0d7c-0000-4000-8000-0000000002a1', 'Poitrine de poulet désossée', 'Caisse de 4 × 4,5 kg', 113.9, 89.5, 27.3,
              'EN_QUARANTAINE'),
             ('6b2e0d7c-0000-4000-8000-0000000003a2', 3, 'DN-20410', '21.90', '6b2e0d7c-0000-4000-8000-0000000002b2',
              '6b2e0d7c-0000-4000-8000-0000000002a2', 'Lait 2 %', 'Caisse de 4 × 4 l', 21.9, 21.4, 2.3, 'APPLIQUEE'))
         AS l(liste, numero, code, saisi, article, denree, designation, format, prix, ancien, variation, statut);
INSERT INTO tarification.prix (locataire_id, id, article_id, fournisseur_id, denree_id, montant, en_vigueur_le, source, liste_id,
                               numero_ligne, cree_par, cree_le)
SELECT g.locataire_id, md5(g.liste_id::text || 'prix' || g.numero)::uuid, g.article_id, l.fournisseur_id, g.denree_id, g.prix,
       l.en_vigueur_le, l.source, g.liste_id, g.numero, 'demonstration', l.charge_le
FROM tarification.ligne_liste_prix g
JOIN tarification.liste_prix l ON l.locataire_id = g.locataire_id AND l.id = g.liste_id
WHERE g.locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND g.statut = 'APPLIQUEE'
ORDER BY l.en_vigueur_le, g.numero;
INSERT INTO tarification.contrat (locataire_id, id, fournisseur_id, numero, debut, fin, version, cree_par, cree_le, modifie_par,
                                  modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000003c1', '6b2e0d7c-0000-4000-8000-0000000000e2',
        'CA-2026-014', DATE '2026-01-01', DATE '2027-12-31', 1, 'demonstration', TIMESTAMPTZ '2025-12-15 10:00:00-05',
        'demonstration', TIMESTAMPTZ '2025-12-15 10:05:00-05');
INSERT INTO tarification.site_contrat (locataire_id, contrat_id, site_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000003c1', '6b2e0d7c-0000-4000-8000-0000000000b1');
INSERT INTO tarification.prix_convenu (locataire_id, contrat_id, article_id, rang, denree_id, code_produit, designation, format, prix,
                                       tolerance)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000003c1', '6b2e0d7c-0000-4000-8000-0000000002b1', 1,
        '6b2e0d7c-0000-4000-8000-0000000002a1', 'DN-44120', 'Poitrine de poulet désossée', 'Caisse de 4 × 4,5 kg', 88, 2);
--rollback DELETE FROM tarification.prix_convenu WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM tarification.site_contrat WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM tarification.contrat WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM tarification.prix WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM tarification.ligne_liste_prix WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM tarification.liste_prix WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:tarification:demo-002-permissions context:demo
-- Démonstration VF-03 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration reçoit les
-- permissions du module tarification. Déclarées ici plutôt que dans le module identite pour ne pas toucher son journal.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('tarification.lire'), ('tarification.charger'), ('tarification.ecrire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('tarification.lire', 'tarification.charger', 'tarification.ecrire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:tarification:demo-003-role-fournisseur context:demo
-- Démonstration VF-03b (données FICTIVES) : le rôle « Fournisseur (portail) », à attribuer à un utilisateur rattaché au fournisseur
-- de démonstration ; il charge et consulte ses seules listes de prix (ADR 0139).
INSERT INTO identite.role (locataire_id, id, code, nom)
SELECT t.id::uuid, md5(t.id || 'role-fournisseur-portail')::uuid, 'fournisseur-portail', 'Fournisseur (portail)'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-fournisseur-portail')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('tarification.lire'), ('tarification.charger')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE role_id IN (SELECT md5(t.id || 'role-fournisseur-portail')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));
--rollback DELETE FROM identite.role WHERE id IN (SELECT md5(t.id || 'role-fournisseur-portail')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));
