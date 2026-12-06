--liquibase formatted sql

--changeset vinafood:integration:demo-001-reprise context:demo
--validCheckSum: ANY
-- integration.lire est déjà accordée au rôle d'administration par identite (demo-… et volume-…) : ce changeset échouait
-- sur une base vierge ; seule la permission manquante est ajoutée, et le retour arrière ne retire que integration.reprendre.
-- Démonstration VF-29 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration consulte et applique
-- les lots de reprise ; le premier tenant a un lot de denrées validé avec une ligne rejetée (unité inconnue), prêt à appliquer.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('integration.lire'), ('integration.reprendre')) AS p(permission)
ON CONFLICT DO NOTHING;
INSERT INTO integration.lot_reprise (locataire_id, id, numero, type, activer, etat, lignes, a_appliquer, inchangees,
                                     appliquees, rejetees, depose_par, depose_le, applique_par, applique_le, applications, version)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF29-L1')::uuid, 1, 'denrees', false, 'VALIDE_AVEC_ERREURS', 2, 1, 0, 0, 1, 'demonstration', now(), NULL, NULL, 0, 0);
INSERT INTO integration.fichier_lot (locataire_id, lot_id, contenu)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF29-L1')::uuid,
        convert_to(E'code;nom;categorie;unite_principale\nREP-0001;Riz basmati;FECULENTS;KG\nREP-0002;Beurre non salé;PRODUITS_LAITIERS;LB\n',
                   'UTF8'));
INSERT INTO integration.ligne_lot (locataire_id, lot_id, numero, statut, cle)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF29-L1')::uuid, 2, 'A_APPLIQUER', 'REP-0001'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF29-L1')::uuid, 3, 'REJETEE', 'REP-0002');
INSERT INTO integration.erreur_ligne_lot (locataire_id, lot_id, numero, rang, colonne, code)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF29-L1')::uuid, 3, 0, 'unite_principale', 'catalogue.denree.unite-inconnue');
--rollback DELETE FROM integration.erreur_ligne_lot WHERE lot_id = md5('VF29-L1')::uuid; DELETE FROM integration.ligne_lot WHERE lot_id = md5('VF29-L1')::uuid; DELETE FROM integration.fichier_lot WHERE lot_id = md5('VF29-L1')::uuid; DELETE FROM integration.lot_reprise WHERE id = md5('VF29-L1')::uuid; DELETE FROM identite.permission_role WHERE permission = 'integration.reprendre' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
