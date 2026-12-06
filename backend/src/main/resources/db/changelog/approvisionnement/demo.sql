--liquibase formatted sql

--changeset vinafood:approvisionnement:demo-001-permissions-canal-commande context:demo
-- Démonstration VF-09 (données FICTIVES) : permissions du module approvisionnement au rôle d'administration fictif des deux tenants
-- de démonstration (préparer, valider, régler les canaux) ; le rôle « chef de cuisine » fictif prépare et soumet les commandes de
-- ses sites ; le rôle « Fournisseur (portail) » lit les commandes envoyées à son fournisseur. Canal du fournisseur de démonstration :
-- une adresse fictive (domaine réservé .example). Un brouillon préparé par « cheffe-boreale » pour le camp, à valider par une autre
-- personne ; une commande soumise par elle, à valider ou à retourner ; une commande validée et envoyée par une autre personne, dont
-- le bon se télécharge. Déclarées ici plutôt que dans le module identite pour ne pas toucher son journal.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('approvisionnement.lire'), ('approvisionnement.ecrire'), ('approvisionnement.valider'),
                   ('approvisionnement.configurer')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid, p.permission
FROM (VALUES ('approvisionnement.lire'), ('approvisionnement.ecrire')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-fournisseur-portail')::uuid, 'approvisionnement.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO approvisionnement.canal_fournisseur (locataire_id, fournisseur_id, courriel, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000000e2', 'commandes@fournisseur-fictif.example', 1, 'demonstration',
        TIMESTAMPTZ '2026-12-01 09:00:00-05');
INSERT INTO approvisionnement.compteur_commande (locataire_id, annee, dernier) VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 2026, 3);
INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au, livraison_le, etat,
                                        version, prepare_par, prepare_le, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000009c1', 'C-2026-0001', '6b2e0d7c-0000-4000-8000-0000000000b1',
        '6b2e0d7c-0000-4000-8000-0000000000e2', DATE '2026-12-07', DATE '2026-12-13', DATE '2026-12-06', 'BROUILLON', 0,
        'cheffe-boreale', TIMESTAMPTZ '2026-12-02 08:30:00-05', 'cheffe-boreale', TIMESTAMPTZ '2026-12-02 08:30:00-05');
INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, denree_nom, unite_id, article_id, code_produit,
                                              format, facteur, besoin_menus, stock, en_attente, proposee, commandee, prix)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000009c1', '6b2e0d7c-0000-4000-8000-0000000002a1', 'Poitrine de poulet désossée',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'KG')::uuid, '6b2e0d7c-0000-4000-8000-0000000002b1', 'DN-44120',
        'Caisse de 4 × 4,5 kg', 18, 55.5, 0, 0, 4, 4, 88);
INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au, livraison_le, etat,
                                        version, prepare_par, prepare_le, modifie_par, modifie_le, soumis_par, soumis_le, decide_par,
                                        decide_le, envoyee_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000009c2', 'C-2026-0002', '6b2e0d7c-0000-4000-8000-0000000000b1',
        '6b2e0d7c-0000-4000-8000-0000000000e2', DATE '2026-12-14', DATE '2026-12-20', DATE '2026-12-13', 'A_VALIDER', 1,
        'cheffe-boreale', TIMESTAMPTZ '2026-12-03 08:30:00-05', 'cheffe-boreale', TIMESTAMPTZ '2026-12-03 09:00:00-05', 'cheffe-boreale',
        TIMESTAMPTZ '2026-12-03 09:00:00-05', NULL, NULL, NULL),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000009c3', 'C-2026-0003', '6b2e0d7c-0000-4000-8000-0000000000b1',
        '6b2e0d7c-0000-4000-8000-0000000000e2', DATE '2026-11-30', DATE '2026-12-06', DATE '2026-11-29', 'ENVOYEE', 2,
        'cheffe-boreale', TIMESTAMPTZ '2026-11-25 08:30:00-05', 'conseiller-boreal', TIMESTAMPTZ '2026-11-26 10:00:00-05', 'cheffe-boreale',
        TIMESTAMPTZ '2026-11-25 09:00:00-05', 'conseiller-boreal', TIMESTAMPTZ '2026-11-26 10:00:00-05', TIMESTAMPTZ '2026-11-26 10:00:00-05');
INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, denree_nom, unite_id, article_id, code_produit,
                                              format, facteur, besoin_menus, stock, en_attente, proposee, commandee, prix)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0', c.id::uuid, '6b2e0d7c-0000-4000-8000-0000000002a1', 'Poitrine de poulet désossée',
       md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'KG')::uuid, '6b2e0d7c-0000-4000-8000-0000000002b1',
       'DN-44120', 'Caisse de 4 × 4,5 kg', 18, c.besoin, 0, 0, c.proposee, c.commandee, 88
FROM (VALUES ('6b2e0d7c-0000-4000-8000-0000000009c2', 50.4, 3, 3), ('6b2e0d7c-0000-4000-8000-0000000009c3', 61.2, 4, 3))
    AS c(id, besoin, proposee, commandee);
--rollback DELETE FROM approvisionnement.ligne_commande WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM approvisionnement.commande WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM approvisionnement.compteur_commande WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM approvisionnement.canal_fournisseur WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'approvisionnement.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:approvisionnement:demo-002-receptions context:demo
-- Démonstration VF-10 (données FICTIVES) : permission approvisionnement.recevoir au rôle d'administration fictif des deux tenants
-- de démonstration et au rôle « chef de cuisine » fictif (constater et attester les réceptions de ses sites) ; désignation du
-- catalogue « Motifs de retour » du gabarit (VF-00b) pour le rôle approvisionnement.motifs-retour. La commande envoyée C-2026-0003 du
-- camp de démonstration reste à réceptionner.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'approvisionnement.recevoir'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid,
        'approvisionnement.recevoir');
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, 'approvisionnement.motifs-retour', md5(t.id || 'gabarit' || 'motif-retour')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'approvisionnement.motifs-retour' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM identite.permission_role WHERE permission = 'approvisionnement.recevoir' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
