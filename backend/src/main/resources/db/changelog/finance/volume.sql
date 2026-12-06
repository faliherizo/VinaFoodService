--liquibase formatted sql

--changeset vinafood:finance:volume-001-permissions-designation context:volume
-- Jeu « volume » (VF-23, données FICTIVES) : le rôle d'administration fictif des trois tenants de mesure reçoit les quatre
-- permissions du module finance ; chaque tenant désigne son catalogue « Types de charges internes » (gabarit VF-00b). Les
-- transferts du tir JMeter vf23 sont créés par le tir lui-même, sur le stock du jeu VF-11.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('finance.lire'), ('finance.transferer'), ('finance.approuver'), ('finance.parametrer')) AS p(permission);
INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id)
SELECT t.id::uuid, 'finance.types-charge-interne', md5(t.id || 'gabarit' || 'type-charge-interne')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
WHERE EXISTS (SELECT 1 FROM referentiel.catalogue c WHERE c.locataire_id = t.id::uuid AND c.id = md5(t.id || 'gabarit' || 'type-charge-interne')::uuid);
--rollback DELETE FROM referentiel.designation_catalogue WHERE role = 'finance.types-charge-interne' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'finance.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');

--changeset vinafood:finance:volume-002-permissions-controle-prix context:volume
-- Jeu « volume » (VF-21, données FICTIVES) : le rôle d'administration fictif des trois tenants de mesure reçoit les trois permissions
-- du contrôle des prix facturés. Le tir JMeter vf21 lit le contrôle d'une semaine, les demandes et les paramètres.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('finance.controle.lire'), ('finance.controle.saisir'), ('finance.controle.emettre')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'finance.controle.%' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-0000000001f0', '0f3c2b1a-0000-4000-8000-0000000001f1', '0f3c2b1a-0000-4000-8000-0000000001f2');

--changeset vinafood:finance:volume-003-budgets context:volume
-- Jeu « volume » (VF-22, données FICTIVES) : le rôle d'administration fictif des trois tenants de mesure reçoit les quatre permissions
-- des budgets ; chaque installation a un budget 2026 approuvé (montants mensuels de 8 000 $ à 12 000 $) servi par son prestataire, et
-- un engagement par semaine écoulée. Le tir JMeter vf22 lit les références, la consommation, le prévisionnel, les budgets et le
-- journal.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('finance.budget.lire'), ('finance.budget.saisir'), ('finance.budget.approuver'), ('finance.previsionnel.saisir'))
    AS p(permission);
INSERT INTO finance.budget (locataire_id, id, site_id, prestataire_id, prestataire_nom, exercice, devise, revision_courante, version,
                            modifie_par, modifie_le)
SELECT a.locataire_id, md5(a.installation_id::text || 'budget-2026')::uuid, a.installation_id, p.id, p.nom, 2026, 'CAD', 1, 1,
       'mesure-approbation', TIMESTAMPTZ '2026-01-08 10:00:00-05'
FROM organisation.affectation_site a
JOIN organisation.partenaire p ON p.locataire_id = a.locataire_id AND p.id = a.partenaire_id
WHERE a.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%' AND a.fin IS NULL;
INSERT INTO finance.revision_budget (locataire_id, budget_id, numero, montant_annuel, saisie_par, saisie_le, approuvee_par, approuvee_le)
SELECT b.locataire_id, b.id, 1, 12 * (8000 + (get_byte(decode(md5(b.id::text), 'hex'), 0) % 5) * 1000), 'mesure-saisie',
       TIMESTAMPTZ '2026-01-06 09:00:00-05', 'mesure-approbation', TIMESTAMPTZ '2026-01-08 10:00:00-05'
FROM finance.budget b
WHERE b.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO finance.montant_budget (locataire_id, budget_id, revision, mois, montant)
SELECT r.locataire_id, r.budget_id, 1, m, r.montant_annuel / 12
FROM finance.revision_budget r CROSS JOIN generate_series(1, 12) AS m
WHERE r.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
INSERT INTO finance.ecriture (locataire_id, id, site_id, date_effet, nature, montant, devise, source, fait_id, reference, inscrite_par,
                              inscrite_le)
SELECT b.locataire_id, md5(b.id::text || 'ecriture' || s)::uuid, b.site_id, DATE '2026-01-05' + 7 * s, 'ENGAGEMENT',
       1500 + (get_byte(decode(md5(b.id::text || s), 'hex'), 0) * 4), 'CAD', 'COMMANDE', md5(b.id::text || 'commande' || s)::uuid,
       'V-' || lpad(s::text, 4, '0'), 'finance.imputation', TIMESTAMPTZ '2026-01-05 10:00:00-05' + 7 * s * INTERVAL '1 day'
FROM finance.budget b CROSS JOIN generate_series(0, 47) AS s
WHERE b.locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM finance.ecriture WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM finance.montant_budget WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM finance.revision_budget WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM finance.budget WHERE locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
--rollback DELETE FROM identite.permission_role WHERE (permission LIKE 'finance.budget.%' OR permission = 'finance.previsionnel.saisir') AND locataire_id::text LIKE '0f3c2b1a-0000-4000-8000-0000000001f%';
