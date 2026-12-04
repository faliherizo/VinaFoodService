--liquibase formatted sql

--changeset vinafood:identite:volume-001-administrateur context:volume
-- Rôle d'administration complet et utilisateur « developpeur-local » (sujet des jetons de outils/jeton-dev.sh) pour les
-- tenants FICTIFS ; les permissions viennent désormais des rôles du tenant, plus du jeton (MT-07).
INSERT INTO identite.role (locataire_id, id, code, nom)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'administrateur-complet', 'Administrateur complet (fictif)'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('patient.lire'), ('patient.creer'), ('patient.identifiant.demasquer'), ('referentiel.lire'),
                   ('referentiel.administrer'), ('organisation.lire'), ('organisation.administrer'), ('identite.lire'),
                   ('identite.administrer')) AS p(permission);
INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif)
SELECT t.id::uuid, md5(t.id || 'developpeur-local')::uuid, 'developpeur-local', 'Développeur local', true
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id)
SELECT t.id::uuid, md5(t.id || 'attribution-administrateur')::uuid, md5(t.id || 'developpeur-local')::uuid,
       md5(t.id || 'role-administrateur')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.attribution WHERE locataire_id IN (SELECT id::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:volume-002-integration context:volume
-- ST-01 : le rôle d'administration fictif reçoit les permissions des modules integration et parcours. La réception
-- (integration.recevoir) y figure pour les essais locaux ; en exploitation, elle n'est attribuée qu'au compte de service du
-- moteur d'interface du tenant.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('integration.lire'), ('integration.administrer'), ('integration.recevoir'), ('parcours.lire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('integration.lire', 'integration.administrer', 'integration.recevoir', 'parcours.lire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:volume-003-laboratoire context:volume
-- ST-01 bis : le rôle d'administration fictif reçoit les permissions du module laboratoire.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('laboratoire.lire'), ('laboratoire.administrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('laboratoire.lire', 'laboratoire.administrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:volume-012-journal-configuration context:volume
-- MT-05 : le rôle d'administration fictif consulte, vérifie et exporte le journal de configuration.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('audit.configuration.lire'), ('audit.configuration.exporter')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'audit.configuration.%' AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:volume-013-configuration context:volume
-- MT-06 a : le rôle d'administration fictif compose le tableau de bord du tenant.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'configuration.administrer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'configuration.administrer';

--changeset vinafood:identite:volume-014-formulaires-evenements context:volume
-- MT-06 b : le rôle d'administration fictif publie les formulaires, consulte et saisit les événements de la fiche.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('configuration.formulaire.publier')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('configuration.formulaire.publier');

--changeset vinafood:identite:volume-015-notifications context:volume
-- MT-08 a : le rôle d'administration fictif désigne les destinataires des notifications et consulte la boîte d'envoi.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'notification.administrer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'notification.administrer';

--changeset vinafood:identite:volume-016-retention context:volume
-- MT-08 b : le rôle d'administration fictif fixe les durées de conservation et consulte le registre des purges.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'retention.administrer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'retention.administrer';

--changeset vinafood:identite:volume-017-portabilite context:volume
-- MT-09 a : le rôle d'administration fictif demande l'export complet du tenant et consulte le registre des exports.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'portabilite.exporter'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'portabilite.exporter';

--changeset vinafood:identite:volume-018-preuves context:volume
-- MT-09 c : le rôle d'administration fictif consulte le journal des consultations sensibles et produit le dossier de preuves.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('audit.consultations.lire'), ('audit.preuves.exporter')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('audit.consultations.lire', 'audit.preuves.exporter');

--changeset vinafood:identite:volume-019-securite context:volume
-- ST-12 a : le rôle d'administration fictif fixe les seuils de détection et gère les événements de sécurité.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'securite.evenements.gerer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'securite.evenements.gerer';

--changeset vinafood:identite:volume-022-archives context:volume
-- MT-08 c : le rôle d'administration fictif consulte l'archive (permission distincte, ADR 0031).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'retention.archives.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'retention.archives.lire';

--changeset vinafood:identite:volume-023-pharmacie context:volume
-- VM-01 : le rôle d'administration fictif reçoit les permissions du référentiel des antimicrobiens.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('pharmacie.lire'), ('pharmacie.administrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('pharmacie.lire', 'pharmacie.administrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:volume-025-administrations context:volume
-- VM-04 : le rôle d'administration fictif consulte les antibiotiques administrés aux usagers (tir vm04).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'pharmacie.administration.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'pharmacie.administration.lire';
--changeset vinafood:identite:volume-024-microbiologie context:volume
-- VM-05 : le rôle d'administration fictif reçoit la consultation des antibiogrammes (tir JMeter vm05).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'microbiologie.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'microbiologie.lire' AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:volume-027-antibiogramme-cumule context:volume
-- VM-14 : le rôle d'administration fictif reçoit les permissions de l'antibiogramme cumulé (tir JMeter vm14).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('microbiologie.cumul.lire'), ('microbiologie.cumul.exporter'), ('microbiologie.cumul.parametrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('microbiologie.cumul.lire', 'microbiologie.cumul.exporter', 'microbiologie.cumul.parametrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
--changeset vinafood:identite:volume-028-consommation context:volume
-- VM-07 : le rôle d'administration fictif consulte la consommation des antimicrobiens (tir JMeter vm07).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('consommation.lire'), ('consommation.usager.lire'), ('consommation.parametrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('consommation.lire', 'consommation.usager.lire', 'consommation.parametrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:volume-030-ligne-du-temps context:volume
-- VM-08 : le rôle d'administration fictif consulte la ligne du temps des usagers (tir JMeter vm08).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'suivi.ligne-temps.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'suivi.ligne-temps.lire' AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));


--changeset vinafood:identite:volume-029-decision context:volume
-- VM-10 : le rôle d'administration fictif lit et traite les alertes et lit les règles de dépistage (tir JMeter vm10).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('decision.alertes.lire'), ('decision.alertes.traiter'), ('decision.regles.administrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('decision.alertes.lire', 'decision.alertes.traiter', 'decision.regles.administrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:volume-031-decision-approbation context:volume
-- VM-10 : approbatrice fictive « perf-approbateur » (jeton du plan JMeter vm10, SUJET=perf-approbateur), autre personne que le
-- rédacteur des règles (quatre yeux, EF-23) : rôle d'approbation des règles de dépistage et lecture des alertes.
INSERT INTO identite.role (locataire_id, id, code, nom)
SELECT t.id::uuid, md5(t.id || 'role-approbation-depistage')::uuid, 'approbation-depistage', 'Approbation du dépistage (fictif)'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-approbation-depistage')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('decision.regles.approuver'), ('decision.alertes.lire')) AS p(permission);
INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif)
SELECT t.id::uuid, md5(t.id || 'perf-approbateur')::uuid, 'perf-approbateur', 'Approbatrice de mesure', true
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id)
SELECT t.id::uuid, md5(t.id || 'attribution-approbation-depistage')::uuid, md5(t.id || 'perf-approbateur')::uuid,
       md5(t.id || 'role-approbation-depistage')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.attribution WHERE id IN (SELECT md5(t.id || 'attribution-approbation-depistage')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
--rollback DELETE FROM identite.utilisateur WHERE id IN (SELECT md5(t.id || 'perf-approbateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
--rollback DELETE FROM identite.permission_role WHERE role_id IN (SELECT md5(t.id || 'role-approbation-depistage')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
--rollback DELETE FROM identite.role WHERE id IN (SELECT md5(t.id || 'role-approbation-depistage')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));


--changeset vinafood:identite:volume-vm12-intervention context:volume
-- VM-12 : le rôle d'administration fictif lit les interventions (tir JMeter vm12).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('intervention.lire'), ('intervention.creer'), ('intervention.modifier')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('intervention.lire', 'intervention.creer', 'intervention.modifier') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:volume-vm13-notes context:volume
-- VM-13 : le rôle d'administration fictif rédige, lit et imprime les notes évolutives (tir JMeter vm13). La signature n'est pas
-- tirée : elle exige un compte local à mot de passe pour le sujet du jeton de mesure (dette notée dans la fiche VM-13).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('intervention.modele.administrer'), ('intervention.note.rediger'), ('intervention.note.imprimer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('intervention.modele.administrer', 'intervention.note.rediger', 'intervention.note.imprimer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:volume-vm15-rapports context:volume
-- VM-15 : le rôle d'administration fictif exécute et exporte les rapports (tir JMeter vm15).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('rapport.executer'), ('rapport.modeles.administrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('rapport.executer', 'rapport.modeles.administrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));

--changeset vinafood:identite:volume-vm13b-signature context:volume
-- VM-13b : tirer la signature des notes (plan JMeter vm13). Pour les tenants FICTIFS de mesure : connexion locale active, compte
-- local de « developpeur-local » (sujet des jetons de mesure) au mot de passe DE DÉMONSTRATION public et documenté
-- (Demo-VinaFoodService-2026!, docs/connexion-demonstration.md ; même empreinte Argon2id que le contexte demo), réseaux internes de la
-- machine de tir (boucle locale, réseau des conteneurs) pour que la ressaisie ne demande pas de second facteur, et permission de
-- signer. Contexte volume seulement : jamais chargé hors du profil perf ; aucune donnée client.
INSERT INTO identite.parametres_connexion_locale (locataire_id, est_active, essais_maximum, verrouillage_minutes,
                                                  validite_lien_minutes, longueur_minimale)
SELECT t.id::uuid, true, 10, 15, 15, 8
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
ON CONFLICT (locataire_id) DO NOTHING;
INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel, empreinte_mot_de_passe)
SELECT t.id::uuid, md5(t.id || 'developpeur-local')::uuid, 'developpeur-local@volume.vinafood.invalid',
       '$argon2id$v=19$m=19456,t=2,p=1$fTUPYRmzVxCtVe++oj/iLw$HBi2NQEi3nMF/zCXiO2ojzNVzbVdrOAPLBHzYaKJzyY'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
ON CONFLICT (locataire_id, utilisateur_id) DO NOTHING;
INSERT INTO identite.plage_reseau_interne (locataire_id, id, plage, libelle)
SELECT t.id::uuid, md5(t.id || 'reseau-tir-' || r.plage)::uuid, r.plage, r.libelle
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('127.0.0.0/8', 'Machine de tir (fictif)'), ('172.16.0.0/12', 'Conteneurs de tir (fictif)')) AS r(plage, libelle)
ON CONFLICT (locataire_id, plage) DO NOTHING;
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'intervention.note.signer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'intervention.note.signer' AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
--rollback DELETE FROM identite.plage_reseau_interne WHERE id IN (SELECT md5(t.id || 'reseau-tir-' || r.plage)::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id) CROSS JOIN (VALUES ('127.0.0.0/8'), ('172.16.0.0/12')) AS r(plage));
--rollback DELETE FROM identite.compte_local WHERE courriel = 'developpeur-local@volume.vinafood.invalid';

--changeset vinafood:identite:volume-vf26-comptes-provisionnes context:volume
-- VF-26 (plan JMeter vf26) : 10 000 comptes provisionnés FICTIFS du tenant de mesure, membres du PATCH d'un groupe au volume maximal.
-- Sujet opaque (l'identifiant du compte, ADR 0111) ; inactifs, pour ne consommer aucune licence. Contexte volume seulement.
INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif)
SELECT '0f3c2b1a-0000-4000-8000-0000000001f0'::uuid, md5('0f3c2b1a-0000-4000-8000-0000000001f0' || 'scim-compte' || n)::uuid, md5('0f3c2b1a-0000-4000-8000-0000000001f0' || 'scim-compte' || n)::uuid::text,
       'Compte SCIM de mesure ' || n, false
FROM generate_series(1, 10000) AS n;
INSERT INTO identite.compte_provisionne (locataire_id, utilisateur_id, nom_utilisateur, identifiant_externe)
SELECT '0f3c2b1a-0000-4000-8000-0000000001f0'::uuid, md5('0f3c2b1a-0000-4000-8000-0000000001f0' || 'scim-compte' || n)::uuid, 'perf-scim-' || lpad(n::text, 5, '0'), 'oid-perf-scim-' || n
FROM generate_series(1, 10000) AS n;
--rollback DELETE FROM identite.membre_groupe_provisionne WHERE locataire_id = '0f3c2b1a-0000-4000-8000-0000000001f0' AND utilisateur_id IN (SELECT md5('0f3c2b1a-0000-4000-8000-0000000001f0' || 'scim-compte' || n)::uuid FROM generate_series(1, 10000) AS n);
--rollback DELETE FROM identite.compte_provisionne WHERE locataire_id = '0f3c2b1a-0000-4000-8000-0000000001f0' AND nom_utilisateur LIKE 'perf-scim-%';
--rollback DELETE FROM identite.utilisateur WHERE locataire_id = '0f3c2b1a-0000-4000-8000-0000000001f0' AND nom_affiche LIKE 'Compte SCIM de mesure %';
