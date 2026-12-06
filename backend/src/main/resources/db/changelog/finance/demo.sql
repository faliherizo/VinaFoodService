--liquibase formatted sql

--changeset vinafood:finance:demo-001-permissions-designation-seuil context:demo
-- Démonstration VF-23 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration reçoit les quatre
-- permissions du module finance, le rôle « chef de cuisine » fictif la lecture et l'envoi des transferts ; chaque tenant désigne son
-- catalogue « Types de charges internes » (gabarit VF-00b) pour le rôle finance.types-charge-interne et fixe un seuil d'approbation
-- de 500 $. Déclarées ici plutôt que dans les modules referentiel et identite pour ne pas toucher leur journal.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('finance.lire'), ('finance.transferer'), ('finance.approuver'), ('finance.parametrer')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid, p.permission
FROM (VALUES ('finance.lire'), ('finance.transferer')) AS p(permission);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, 'finance.types-charge-interne', md5(t.id || 'gabarit' || 'type-charge-interne')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO finance.parametres (locataire_id, seuil_approbation, version, modifie_par, modifie_le)
SELECT t.id::uuid, 500.00, 1, 'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback SET LOCAL app.portee = 'plateforme';
--rollback DELETE FROM finance.parametres WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'finance.types-charge-interne' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'finance.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:finance:demo-002-transferts context:demo
-- Démonstration VF-23 (données FICTIVES) : le camp de démonstration a transféré 5 kg de farine à la cafétéria, reçus le lendemain
-- (sortie et entrée de nature TRANSFERT au coût moyen pondéré du camp, 1,80 $/kg = 9,00 $ ; charge interne de 9,00 $ à la
-- cafétéria) ; il a aussi envoyé 300 portions de poulet à la crème (production centralisée estimée à 630,00 $), au-delà du seuil :
-- le transfert attend l'approbation.
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO finance.compteur_transfert (locataire_id, annee, dernier) VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 2026, 2);
INSERT INTO finance.transfert (locataire_id, id, numero, nature, site_emetteur_id, site_beneficiaire_id, type_charge_id, etat, version,
                               envoye_par, envoye_le, modifie_par, modifie_le, expedie_le, recu_par, recu_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002301', 'T-2026-0001', 'DENREES',
        '6b2e0d7c-0000-4000-8000-0000000000b1', '6b2e0d7c-0000-4000-8000-0000000000b2',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-charge-interne/TRANSFERT_DENREES')::uuid, 'RECU', 1,
        'demonstration', TIMESTAMPTZ '2026-11-30 09:00:00-05', 'demonstration', TIMESTAMPTZ '2026-12-01 08:00:00-05',
        TIMESTAMPTZ '2026-11-30 09:00:00-05', 'demonstration', TIMESTAMPTZ '2026-12-01 08:00:00-05');
INSERT INTO finance.transfert (locataire_id, id, numero, nature, site_emetteur_id, site_beneficiaire_id, type_charge_id, etat, version,
                               envoye_par, envoye_le, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002302', 'T-2026-0002', 'PRODUCTION_CENTRALISEE',
        '6b2e0d7c-0000-4000-8000-0000000000b1', '6b2e0d7c-0000-4000-8000-0000000000b2',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-charge-interne/PRODUCTION_CENTRALISEE')::uuid, 'A_APPROUVER',
        0, 'demonstration', TIMESTAMPTZ '2026-12-02 10:00:00-05', 'demonstration', TIMESTAMPTZ '2026-12-02 10:00:00-05');
INSERT INTO finance.ligne_transfert (locataire_id, transfert_id, rang, objet_id, objet_nom, unite_id, quantite, cout_unitaire, valeur,
                                     quantite_recue)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002301', 1, '6b2e0d7c-0000-4000-8000-0000000002a3',
        'Farine tout usage', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'KG')::uuid, 5.000,
        1.800000, 9.00, 5.000),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002302', 1, '7c3f1e2a-0000-4000-8000-0000000004a1',
        'Poulet à la crème', NULL, 300.000, 2.100000, 630.00, NULL);
INSERT INTO finance.charge_interne (locataire_id, id, transfert_id, site_id, site_origine_id, type_charge_id, montant, inscrite_par,
                                    inscrite_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002311', '6b2e0d7c-0000-4000-8000-000000002301',
        '6b2e0d7c-0000-4000-8000-0000000000b2', '6b2e0d7c-0000-4000-8000-0000000000b1',
        md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'type-charge-interne/TRANSFERT_DENREES')::uuid, 9.00,
        'demonstration', TIMESTAMPTZ '2026-12-01 08:00:00-05');
INSERT INTO inventaire.mouvement (locataire_id, id, site_id, denree_id, nature, quantite, unite_id, cout_unitaire, valeur,
                                  origine_type, origine_id, auteur, survenu_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, m.id::uuid, m.site::uuid, '6b2e0d7c-0000-4000-8000-0000000002a3'::uuid,
       'TRANSFERT', m.quantite, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'KG')::uuid,
       1.800000, m.valeur, 'TRANSFERT', '6b2e0d7c-0000-4000-8000-000000002301'::uuid, 'demonstration', m.le::timestamptz
FROM (VALUES ('6b2e0d7c-0000-4000-8000-000000001106', '6b2e0d7c-0000-4000-8000-0000000000b1', -5.000, -9.0000,
              '2026-11-30 09:00:00-05'),
             ('6b2e0d7c-0000-4000-8000-000000001107', '6b2e0d7c-0000-4000-8000-0000000000b2', 5.000, 9.0000,
              '2026-12-01 08:00:00-05')) AS m(id, site, quantite, valeur, le);
--rollback SET LOCAL app.portee = 'plateforme';
--rollback DELETE FROM inventaire.mouvement WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND origine_type = 'TRANSFERT';
--rollback DELETE FROM finance.charge_interne WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM finance.ligne_transfert WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM finance.transfert WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM finance.compteur_transfert WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';

--changeset vinafood:finance:demo-003-controle-prix-factures context:demo
-- Démonstration VF-21 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration reçoit les trois
-- permissions du contrôle des prix facturés, le rôle « chef de cuisine » fictif la lecture, le rôle « fournisseur (portail) » fictif
-- la lecture seule (ses factures et ses demandes émises). Le camp de démonstration a reçu le 30 novembre la commande C-2026-0004
-- (3 caisses de poitrine de poulet à 88,00 $, prix convenu du contrat CA-2026-014) et attesté sa réception ; la facture F-2026-0001
-- du fournisseur la facture à 92,00 $ : écart de prix de 12,00 $ au-delà des tolérances (1 % et 5,00 $ pour le tenant, 2 % au
-- contrat), porté par la demande de crédit CR-2026-0001, émise. C-2026-0003 reste à réceptionner (VF-10).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('finance.controle.lire'), ('finance.controle.saisir'), ('finance.controle.emettre')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0'::uuid, md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || r.role)::uuid, 'finance.controle.lire'
FROM (VALUES ('role-chef-cuisine'), ('role-fournisseur-portail')) AS r(role);
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
UPDATE approvisionnement.compteur_commande SET dernier = 4
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND annee = 2026 AND dernier = 3;
INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au, livraison_le, etat,
                                        version, prepare_par, prepare_le, modifie_par, modifie_le, soumis_par, soumis_le, decide_par,
                                        decide_le, envoyee_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000009c4', 'C-2026-0004', '6b2e0d7c-0000-4000-8000-0000000000b1',
        '6b2e0d7c-0000-4000-8000-0000000000e2', DATE '2026-11-30', DATE '2026-12-06', DATE '2026-11-30', 'ENVOYEE', 2,
        'cheffe-boreale', TIMESTAMPTZ '2026-11-24 08:30:00-05', 'conseiller-boreal', TIMESTAMPTZ '2026-11-25 10:00:00-05', 'cheffe-boreale',
        TIMESTAMPTZ '2026-11-24 09:00:00-05', 'conseiller-boreal', TIMESTAMPTZ '2026-11-25 10:00:00-05', TIMESTAMPTZ '2026-11-25 10:00:00-05');
INSERT INTO approvisionnement.ligne_commande (locataire_id, commande_id, denree_id, denree_nom, unite_id, article_id, code_produit,
                                              format, facteur, besoin_menus, stock, en_attente, proposee, commandee, prix)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-0000000009c4', '6b2e0d7c-0000-4000-8000-0000000002a1',
        'Poitrine de poulet désossée', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'gabarit' || 'unite-mesure' || '/' || 'KG')::uuid,
        '6b2e0d7c-0000-4000-8000-0000000002b1', 'DN-44120', 'Caisse de 4 × 4,5 kg', 18, 50.4, 0, 0, 3, 3, 88);
INSERT INTO approvisionnement.reception (locataire_id, id, commande_id, bon_livraison, livree_le, etat, version, commencee_par,
                                         commencee_le, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002101', '6b2e0d7c-0000-4000-8000-0000000009c4', 'BL-55870',
        DATE '2026-11-30', 'EN_COURS', 1, 'cheffe-boreale', TIMESTAMPTZ '2026-11-30 07:30:00-05', 'cheffe-boreale',
        TIMESTAMPTZ '2026-11-30 07:40:00-05');
INSERT INTO approvisionnement.constat_reception (locataire_id, reception_id, denree_id, rang, quantite_livree, quantite_retournee,
                                                 saisi_par, saisi_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002101', '6b2e0d7c-0000-4000-8000-0000000002a1', 1, 3, 0,
        'cheffe-boreale', TIMESTAMPTZ '2026-11-30 07:40:00-05');
-- Le constat ne s'ajoute qu'à une réception en cours (déclencheur de l'ADR 0130) : l'attestation vient après.
UPDATE approvisionnement.reception
SET etat = 'ATTESTEE', version = 2, modifie_le = TIMESTAMPTZ '2026-11-30 07:45:00-05', attestee_par = 'cheffe-boreale',
    attestee_le = TIMESTAMPTZ '2026-11-30 07:45:00-05'
WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-000000002101';
INSERT INTO finance.parametres_controle (locataire_id, tolerance_pourcentage, tolerance_montant, seuil_double_controle, version,
                                         modifie_par, modifie_le)
SELECT t.id::uuid, 1.00, 5.00, 1000.00, 1, 'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO finance.facture (locataire_id, id, numero, date_facture, fournisseur_id, fournisseur_nom, site_id, commande_id,
                             commande_numero, devise, saisie_par, saisie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002111', 'F-2026-0001', DATE '2026-11-30',
        '6b2e0d7c-0000-4000-8000-0000000000e2', 'Distribution Nord (démonstration)', '6b2e0d7c-0000-4000-8000-0000000000b1',
        '6b2e0d7c-0000-4000-8000-0000000009c4', 'C-2026-0004', 'CAD', 'demonstration', TIMESTAMPTZ '2026-12-01 10:00:00-05');
INSERT INTO finance.ligne_facture (locataire_id, facture_id, rang, denree_id, designation, quantite, prix)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002111', 1, '6b2e0d7c-0000-4000-8000-0000000002a1',
        'Poitrine de poulet désossée', 3, 92.00);
INSERT INTO finance.compteur_demande (locataire_id, nature, annee, dernier)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', 'CREDIT', 2026, 1);
INSERT INTO finance.demande_ajustement (locataire_id, id, numero, nature, facture_id, fournisseur_id, site_id, devise, montant, motif, etat,
                                        version, preparee_par, preparee_le, modifie_par, modifie_le, emise_par, emise_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002121', 'CR-2026-0001', 'CREDIT',
        '6b2e0d7c-0000-4000-8000-000000002111', '6b2e0d7c-0000-4000-8000-0000000000e2', '6b2e0d7c-0000-4000-8000-0000000000b1', 'CAD',
        12.00, 'Prix facturé au-dessus du prix convenu au contrat CA-2026-014', 'EMISE', 1, 'demonstration',
        TIMESTAMPTZ '2026-12-01 11:00:00-05', 'demonstration', TIMESTAMPTZ '2026-12-01 11:30:00-05', 'demonstration',
        TIMESTAMPTZ '2026-12-01 11:30:00-05');
INSERT INTO finance.ligne_ajustement (locataire_id, demande_id, rang, denree_id, designation, ecart, prix_convenu, source_prix,
                                      prix_facture, quantite_facturee, quantite_recue, ecart_prix, ecart_quantite)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002121', 1, '6b2e0d7c-0000-4000-8000-0000000002a1',
        'Poitrine de poulet désossée', 12.00, 88.0000, 'CONTRAT', 92.0000, 3, 3, 12.00, 0.00);
--rollback SET LOCAL app.portee = 'plateforme';
--rollback DELETE FROM finance.ligne_ajustement WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM finance.demande_ajustement WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM finance.compteur_demande WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM finance.ligne_facture WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM finance.facture WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM finance.parametres_controle WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM approvisionnement.constat_reception WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND reception_id = '6b2e0d7c-0000-4000-8000-000000002101';
--rollback DELETE FROM approvisionnement.reception WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-000000002101';
--rollback DELETE FROM approvisionnement.ligne_commande WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND commande_id = '6b2e0d7c-0000-4000-8000-0000000009c4';
--rollback DELETE FROM approvisionnement.commande WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '6b2e0d7c-0000-4000-8000-0000000009c4';
--rollback UPDATE approvisionnement.compteur_commande SET dernier = 3 WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND annee = 2026;
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'finance.controle.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:finance:demo-004-budgets context:demo
-- Démonstration VF-22 (données FICTIVES) : le rôle d'administration fictif des deux tenants de démonstration reçoit les quatre
-- permissions des budgets, le rôle « chef de cuisine » fictif la lecture. Le camp de démonstration, servi par « Cuisine boréale
-- (démonstration) », a un budget 2026 de 120 000 $ (10 000 $ par mois) saisi par « demonstration » et approuvé par
-- « conseiller-boreal », et un budget 2027 de 126 000 $ en brouillon. Le journal porte ce que les abonnés auraient inscrit à partir
-- des données des démonstrations précédentes : l'engagement des commandes envoyées C-2026-0003 et C-2026-0004 (264,00 $ chacune),
-- la réception attestée de C-2026-0004 qui lève son engagement et constate 264,00 $ à payer, la facture F-2026-0001 qui le porte à
-- 276,00 $, la demande de crédit CR-2026-0001 émise (−12,00 $), la charge interne du transfert T-2026-0001 (9,00 $ à la cafétéria,
-- −9,00 $ au camp) et un débours de 100,00 $ sur F-2026-0001. Seuils d'alerte : 5 % et 10 %.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('finance.budget.lire'), ('finance.budget.saisir'), ('finance.budget.approuver'), ('finance.previsionnel.saisir'))
    AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', md5('0f3c2b1a-0000-4000-8000-00000000d3a0' || 'role-chef-cuisine')::uuid,
        'finance.budget.lire');
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO finance.budget (locataire_id, id, site_id, prestataire_id, prestataire_nom, exercice, devise, revision_courante, version,
                            modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002201', '6b2e0d7c-0000-4000-8000-0000000000b1',
        '6b2e0d7c-0000-4000-8000-0000000000e1', 'Cuisine boréale (démonstration)', 2026, 'CAD', 1, 1, 'conseiller-boreal',
        TIMESTAMPTZ '2026-01-08 10:00:00-05'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002202', '6b2e0d7c-0000-4000-8000-0000000000b1',
        '6b2e0d7c-0000-4000-8000-0000000000e1', 'Cuisine boréale (démonstration)', 2027, 'CAD', 1, 0, 'demonstration',
        TIMESTAMPTZ '2026-12-02 14:00:00-05');
INSERT INTO finance.revision_budget (locataire_id, budget_id, numero, montant_annuel, saisie_par, saisie_le, approuvee_par, approuvee_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002201', 1, 120000.00, 'demonstration',
        TIMESTAMPTZ '2026-01-06 09:00:00-05', 'conseiller-boreal', TIMESTAMPTZ '2026-01-08 10:00:00-05'),
       ('0f3c2b1a-0000-4000-8000-00000000d3a0', '6b2e0d7c-0000-4000-8000-000000002202', 1, 126000.00, 'demonstration',
        TIMESTAMPTZ '2026-12-02 14:00:00-05', NULL, NULL);
INSERT INTO finance.montant_budget (locataire_id, budget_id, revision, mois, montant)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0', b.id::uuid, 1, m, b.montant
FROM (VALUES ('6b2e0d7c-0000-4000-8000-000000002201', 10000.00), ('6b2e0d7c-0000-4000-8000-000000002202', 10500.00)) AS b(id, montant)
CROSS JOIN generate_series(1, 12) AS m;
INSERT INTO finance.ecriture (locataire_id, id, site_id, date_effet, nature, montant, devise, source, fait_id, reference, commande_id,
                              facture_id, inscrite_par, inscrite_le)
SELECT '0f3c2b1a-0000-4000-8000-00000000d3a0', e.id::uuid, e.site::uuid, e.jour::date, e.nature, e.montant, 'CAD', e.source,
       e.fait::uuid, e.reference, e.commande::uuid, e.facture::uuid, 'finance.imputation', e.le::timestamptz
FROM (VALUES
    ('6b2e0d7c-0000-4000-8000-000000002401', '6b2e0d7c-0000-4000-8000-0000000000b1', '2026-11-25', 'ENGAGEMENT', 264.00, 'COMMANDE',
     '6b2e0d7c-0000-4000-8000-0000000009c4', 'C-2026-0004', '6b2e0d7c-0000-4000-8000-0000000009c4', NULL, '2026-11-25 10:00:01-05'),
    ('6b2e0d7c-0000-4000-8000-000000002402', '6b2e0d7c-0000-4000-8000-0000000000b1', '2026-11-26', 'ENGAGEMENT', 264.00, 'COMMANDE',
     '6b2e0d7c-0000-4000-8000-0000000009c3', 'C-2026-0003', '6b2e0d7c-0000-4000-8000-0000000009c3', NULL, '2026-11-26 10:00:01-05'),
    ('6b2e0d7c-0000-4000-8000-000000002403', '6b2e0d7c-0000-4000-8000-0000000000b1', '2026-11-30', 'ENGAGEMENT', -264.00, 'RECEPTION',
     '6b2e0d7c-0000-4000-8000-000000002101', 'C-2026-0004', '6b2e0d7c-0000-4000-8000-0000000009c4', NULL, '2026-11-30 07:45:01-05'),
    ('6b2e0d7c-0000-4000-8000-000000002404', '6b2e0d7c-0000-4000-8000-0000000000b1', '2026-11-30', 'COMPTE_A_PAYER', 264.00, 'RECEPTION',
     '6b2e0d7c-0000-4000-8000-000000002101', 'C-2026-0004', '6b2e0d7c-0000-4000-8000-0000000009c4', NULL, '2026-11-30 07:45:01-05'),
    ('6b2e0d7c-0000-4000-8000-000000002405', '6b2e0d7c-0000-4000-8000-0000000000b1', '2026-11-30', 'COMPTE_A_PAYER', 12.00, 'FACTURE',
     '6b2e0d7c-0000-4000-8000-000000002111', 'F-2026-0001', '6b2e0d7c-0000-4000-8000-0000000009c4',
     '6b2e0d7c-0000-4000-8000-000000002111', '2026-12-01 10:00:01-05'),
    ('6b2e0d7c-0000-4000-8000-000000002406', '6b2e0d7c-0000-4000-8000-0000000000b2', '2026-12-01', 'CHARGE_INTERNE', 9.00, 'TRANSFERT',
     '6b2e0d7c-0000-4000-8000-000000002301', 'T-2026-0001', NULL, NULL, '2026-12-01 08:00:01-05'),
    ('6b2e0d7c-0000-4000-8000-000000002407', '6b2e0d7c-0000-4000-8000-0000000000b1', '2026-12-01', 'CHARGE_INTERNE', -9.00, 'TRANSFERT',
     '6b2e0d7c-0000-4000-8000-000000002301', 'T-2026-0001', NULL, NULL, '2026-12-01 08:00:01-05'),
    ('6b2e0d7c-0000-4000-8000-000000002408', '6b2e0d7c-0000-4000-8000-0000000000b1', '2026-12-01', 'AJUSTEMENT', -12.00, 'DEMANDE',
     '6b2e0d7c-0000-4000-8000-000000002121', 'CR-2026-0001', NULL, NULL, '2026-12-01 11:30:01-05'),
    ('6b2e0d7c-0000-4000-8000-000000002409', '6b2e0d7c-0000-4000-8000-0000000000b1', '2026-12-02', 'DEBOURS', 100.00, 'DEBOURS',
     '6b2e0d7c-0000-4000-8000-000000002409', 'CHQ-1041', '6b2e0d7c-0000-4000-8000-0000000009c4',
     '6b2e0d7c-0000-4000-8000-000000002111', '2026-12-02 15:00:00-05'))
    AS e(id, site, jour, nature, montant, source, fait, reference, commande, facture, le);
INSERT INTO finance.parametres_budget (locataire_id, seuil_avertissement, seuil_critique, version, modifie_par, modifie_le)
SELECT t.id::uuid, 5.00, 10.00, 1, 'demonstration', TIMESTAMPTZ '2026-12-01 09:00:00-05'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback SET LOCAL app.portee = 'plateforme';
--rollback DELETE FROM finance.parametres_budget WHERE locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
--rollback DELETE FROM finance.ecriture WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM finance.montant_budget WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM finance.revision_budget WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM finance.budget WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0';
--rollback DELETE FROM identite.permission_role WHERE (permission LIKE 'finance.budget.%' OR permission = 'finance.previsionnel.saisir') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
