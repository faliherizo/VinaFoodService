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


--changeset vinafood:integration:demo-002-echanges-fournisseurs context:demo
-- Démonstration VF-28 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration règle et exploite les
-- connecteurs fournisseurs ; le rôle « chef de cuisine » fictif lit les avis de livraison de ses sites (pré-remplissage de la
-- réception). Le fournisseur de démonstration a un connecteur « demonstration » (aucun appel réseau, aucun secret) qui assure les prix,
-- un hôte autorisé fictif (domaine réservé .example), un tirage réussi au journal et un avis de livraison fictif de la commande envoyée
-- C-2026-0003, avec deux écarts : une quantité moindre et un article non commandé.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('integration.connecter'), ('integration.avis.lire')) AS p(permission)
ON CONFLICT DO NOTHING;
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid,
        'integration.avis.lire')
ON CONFLICT DO NOTHING;
INSERT INTO integration.hotes_autorises (locataire_id, hotes, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'api.fournisseur-fictif.example', 1, 'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05');
INSERT INTO integration.connecteur_fournisseur (locataire_id, fournisseur_id, protocole, adresse, secret_reference, capacites,
                                                frequence_heures, actif, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000e2', 'demonstration', NULL, NULL, 'PRIX', 0, true, 1,
        'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05');
INSERT INTO integration.sante_connecteur (locataire_id, fournisseur_id, dernier_succes, dernier_echec, dernier_code, echecs_consecutifs,
                                          ouvert_jusqua, prochain_tirage)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000e2', TIMESTAMPTZ '2026-12-01 09:05:00-05', NULL, NULL, 0,
        NULL, NULL);
INSERT INTO integration.echange (locataire_id, id, fournisseur_id, type, resultat, le, duree_ms, volume, quarantaine, code, reference)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF28-E1')::uuid, '6b2e0d7c-0000-4000-8000-0000000000e2', 'PRIX', 'SUCCES',
        TIMESTAMPTZ '2026-12-01 09:05:00-05', 120, 2, 0, NULL, NULL),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF28-E2')::uuid, '6b2e0d7c-0000-4000-8000-0000000000e2', 'AVIS', 'SUCCES',
        TIMESTAMPTZ '2026-11-28 15:00:00-05', 40, 2, 0, NULL, 'ASN-DEMO-0001');
INSERT INTO integration.avis_livraison (locataire_id, id, fournisseur_id, numero, commande_id, numero_commande, site_id, livraison_prevue,
                                        nombre_lignes, lignes, recu_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF28-A1')::uuid, '6b2e0d7c-0000-4000-8000-0000000000e2', 'ASN-DEMO-0001',
        '6b2e0d7c-0000-4000-8000-0000000009c3', 'C-2026-0003', '6b2e0d7c-0000-4000-8000-0000000000b1', DATE '2026-11-29', 2,
        '[{"code":"DN-44120","quantite":2,"remplace":null},{"code":"DN-20410","quantite":1,"remplace":null}]',
        TIMESTAMPTZ '2026-11-28 15:00:00-05');
--rollback DELETE FROM integration.avis_livraison WHERE id = md5('VF28-A1')::uuid; DELETE FROM integration.echange WHERE id IN (md5('VF28-E1')::uuid, md5('VF28-E2')::uuid); DELETE FROM integration.sante_connecteur WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0'; DELETE FROM integration.connecteur_fournisseur WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0'; DELETE FROM integration.hotes_autorises WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0'; DELETE FROM identite.permission_role WHERE permission IN ('integration.connecter', 'integration.avis.lire') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');


--changeset vinafood:integration:demo-003-connecteur-financier context:demo
-- Démonstration VF-27 (données FICTIVES) : le premier tenant de démonstration a un connecteur financier « demonstration » (aucun appel
-- réseau, aucun secret) qui assure tous les échanges, chargés à la demande seulement (fréquences 0 : rien ne s'importe au démarrage) ;
-- ses correspondances relient le centre de coûts fictif CC-DEMO-01 au camp de démonstration et le fournisseur fictif FRN-DEMO-01 au
-- fournisseur de démonstration. Un chargement des budgets passé a une ligne en quarantaine (centre de coûts CC-DEMO-99 sans
-- correspondance) ; l'engagement de la commande fictive C-2026-0003 a été envoyé.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO integration.connecteur_comptable (locataire_id, protocole, adresse, jeton, secret_reference, capacites, frequence_budgets_heures,
                                              frequence_factures_heures, actif, version, modifie_par, modifie_le, dernier_succes,
                                              dernier_echec, dernier_code, echecs_consecutifs, ouvert_jusqua, prochain_budgets,
                                              prochain_factures, prochain_paiements)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'demonstration', NULL, NULL, NULL, 'BUDGETS,FACTURES,PAIEMENTS,ENGAGEMENTS,DEMANDES', 0, 0,
        true, 1, 'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05', TIMESTAMPTZ '2026-12-01 09:10:00-05', NULL, NULL, 0, NULL, NULL,
        NULL, NULL);
INSERT INTO integration.correspondance_comptable (locataire_id, type, code, interne_id)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'CENTRE_COUTS', 'CC-DEMO-01', '6b2e0d7c-0000-4000-8000-0000000000b1'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'FOURNISSEUR', 'FRN-DEMO-01', '6b2e0d7c-0000-4000-8000-0000000000e2');
INSERT INTO integration.chargement_comptable (locataire_id, id, type, declenchement, debut, fin, echec, lues, importees, deja_presentes,
                                              rejetees)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF27-C1')::uuid, 'BUDGETS', 'MANUEL', TIMESTAMPTZ '2026-12-01 09:10:00-05',
        TIMESTAMPTZ '2026-12-01 09:10:02-05', NULL, 2, 0, 1, 1);
INSERT INTO integration.ligne_rejetee_comptable (locataire_id, chargement_id, rang, reference, motif)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF27-C1')::uuid, 2, 'BUD-DEMO-X2026', 'integration.comptable.centre-couts-inconnu');
INSERT INTO integration.envoi_comptable (locataire_id, id, type, fait_id, reference, site_id, fournisseur_id, date_effet, montant, devise,
                                         etat, essais, prochain_essai, dernier_code, programme_le, envoye_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('VF27-V1')::uuid, 'ENGAGEMENT', '6b2e0d7c-0000-4000-8000-0000000009c3', 'C-2026-0003',
        '6b2e0d7c-0000-4000-8000-0000000000b1', '6b2e0d7c-0000-4000-8000-0000000000e2', DATE '2026-11-27', 412.50, 'CAD', 'ENVOYE', 1, NULL,
        NULL, TIMESTAMPTZ '2026-11-27 10:00:00-05', TIMESTAMPTZ '2026-11-27 10:00:03-05');
--rollback DELETE FROM integration.envoi_comptable WHERE id = md5('VF27-V1')::uuid; DELETE FROM integration.ligne_rejetee_comptable WHERE chargement_id = md5('VF27-C1')::uuid; DELETE FROM integration.chargement_comptable WHERE id = md5('VF27-C1')::uuid; DELETE FROM integration.correspondance_comptable WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0'; DELETE FROM integration.connecteur_comptable WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
