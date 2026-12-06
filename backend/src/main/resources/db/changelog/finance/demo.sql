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
