--liquibase formatted sql

--changeset vinafood:identite:demo-001-administrateur context:demo
-- Rôle d'administration complet et utilisateur « developpeur-local » (sujet des jetons de outils/jeton-dev.sh) pour les
-- tenants FICTIFS ; les permissions viennent désormais des rôles du tenant, plus du jeton (MT-07).
INSERT INTO identite.role (locataire_id, id, code, nom)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'administrateur-complet', 'Administrateur complet (fictif)'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('patient.lire'), ('patient.creer'), ('patient.identifiant.demasquer'), ('referentiel.lire'),
                   ('referentiel.administrer'), ('organisation.lire'), ('organisation.administrer'), ('identite.lire'),
                   ('identite.administrer')) AS p(permission);
INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif)
SELECT t.id::uuid, md5(t.id || 'developpeur-local')::uuid, 'developpeur-local', 'Développeur local', true
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id)
SELECT t.id::uuid, md5(t.id || 'attribution-administrateur')::uuid, md5(t.id || 'developpeur-local')::uuid,
       md5(t.id || 'role-administrateur')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.attribution WHERE locataire_id IN (SELECT id::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:identite:demo-002-integration context:demo
-- ST-01 : le rôle d'administration fictif reçoit les permissions des modules integration et parcours. La réception
-- (integration.recevoir) y figure pour les essais locaux ; en exploitation, elle n'est attribuée qu'au compte de service du
-- moteur d'interface du tenant.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('integration.lire'), ('integration.administrer'), ('integration.recevoir'), ('parcours.lire')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('integration.lire', 'integration.administrer', 'integration.recevoir', 'parcours.lire') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:identite:demo-003-laboratoire context:demo
-- ST-01 bis : le rôle d'administration fictif reçoit les permissions du module laboratoire.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('laboratoire.lire'), ('laboratoire.administrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('laboratoire.lire', 'laboratoire.administrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:identite:demo-006-approbateur-formulaires context:demo
-- MT-06 b : un formulaire est publié par une autre personne que son auteur (séparation des tâches). Utilisateur FICTIF
-- « approbateur-surveillance » (sujet des jetons SUJET=approbateur-surveillance outils/jeton-dev.sh), doté d'un rôle d'approbation
-- dont la seule permission (configuration.formulaire.publier) est accordée par demo-014.
INSERT INTO identite.role (locataire_id, id, code, nom)
SELECT t.id::uuid, md5(t.id || 'role-approbation-surveillance')::uuid, 'approbation-formulaires', 'Approbation des formulaires (fictif)'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif)
SELECT t.id::uuid, md5(t.id || 'approbateur-surveillance')::uuid, 'approbateur-surveillance', 'Approbateur (fictif)', true
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id)
SELECT t.id::uuid, md5(t.id || 'attribution-approbation')::uuid, md5(t.id || 'approbateur-surveillance')::uuid,
       md5(t.id || 'role-approbation-surveillance')::uuid
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.attribution WHERE id IN (SELECT md5(t.id || 'attribution-approbation')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));
--rollback DELETE FROM identite.utilisateur WHERE id IN (SELECT md5(t.id || 'approbateur-surveillance')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));
--rollback DELETE FROM identite.role WHERE id IN (SELECT md5(t.id || 'role-approbation-surveillance')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:identite:demo-012-journal-configuration context:demo
-- MT-05 : le rôle d'administration fictif consulte, vérifie et exporte le journal de configuration.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('audit.configuration.lire'), ('audit.configuration.exporter')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission LIKE 'audit.configuration.%' AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:identite:demo-013-configuration context:demo
-- MT-06 a : le rôle d'administration fictif compose le tableau de bord du tenant.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'configuration.administrer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'configuration.administrer';

--changeset vinafood:identite:demo-014-formulaires-evenements context:demo
-- MT-06 b : le rôle d'administration fictif publie les formulaires, consulte et saisit les événements de la fiche ; l'approbateur
-- fictif (ST-03) publie aussi les formulaires rédigés par un autre (séparation des tâches).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('configuration.formulaire.publier')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-approbation-surveillance')::uuid, 'configuration.formulaire.publier'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('configuration.formulaire.publier');

--changeset vinafood:identite:demo-015-notifications context:demo
-- MT-08 a : le rôle d'administration fictif désigne les destinataires des notifications et consulte la boîte d'envoi.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'notification.administrer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'notification.administrer';

--changeset vinafood:identite:demo-016-retention context:demo
-- MT-08 b : le rôle d'administration fictif fixe les durées de conservation et consulte le registre des purges.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'retention.administrer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'retention.administrer';

--changeset vinafood:identite:demo-017-portabilite context:demo
-- MT-09 a : le rôle d'administration fictif demande l'export complet du tenant et consulte le registre des exports.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'portabilite.exporter'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'portabilite.exporter';

--changeset vinafood:identite:demo-018-preuves context:demo
-- MT-09 c : le rôle d'administration fictif consulte le journal des consultations sensibles et produit le dossier de preuves.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('audit.consultations.lire'), ('audit.preuves.exporter')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('audit.consultations.lire', 'audit.preuves.exporter');

--changeset vinafood:identite:demo-019-securite context:demo
-- ST-12 a : le rôle d'administration fictif fixe les seuils de détection et gère les événements de sécurité.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'securite.evenements.gerer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'securite.evenements.gerer';

--changeset vinafood:identite:demo-021-migration context:demo
-- ST-10 : le rôle d'administration fictif charge les lots de migration et consulte leurs rapports.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'integration.migrer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'integration.migrer';

--changeset vinafood:identite:demo-022-parametres-patient context:demo
-- ST-13 bis : le rôle d'administration fictif désigne le catalogue des sexes.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'patient.administrer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'patient.administrer';

--changeset vinafood:identite:demo-023-retrait-parametres-patient context:demo
-- ST-13 bis : la désignation du catalogue des sexes relève de referentiel.administrer ; la permission patient.administrer n'existe plus.
DELETE FROM identite.permission_role WHERE permission = 'patient.administrer';
--rollback SELECT 1;

--changeset vinafood:identite:demo-025-archives context:demo
-- MT-08 c : le rôle d'administration fictif consulte l'archive (permission distincte, ADR 0031).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'retention.archives.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'retention.archives.lire';

--changeset vinafood:identite:demo-026-pharmacie context:demo
-- VM-01 : le rôle d'administration fictif reçoit les permissions du référentiel des antimicrobiens.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('pharmacie.lire'), ('pharmacie.administrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('pharmacie.lire', 'pharmacie.administrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:identite:demo-028-administrations context:demo
-- VM-04 : le rôle d'administration fictif consulte les antibiotiques administrés aux usagers.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'pharmacie.administration.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'pharmacie.administration.lire';
--changeset vinafood:identite:demo-027-microbiologie context:demo
-- VM-05 : le rôle d'administration fictif reçoit la consultation des antibiogrammes.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'microbiologie.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'microbiologie.lire' AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:identite:demo-030-antibiogramme-cumule context:demo
-- VM-14 : le rôle d'administration fictif reçoit les permissions de l'antibiogramme cumulé (lecture, export, paramétrage).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('microbiologie.cumul.lire'), ('microbiologie.cumul.exporter'), ('microbiologie.cumul.parametrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('microbiologie.cumul.lire', 'microbiologie.cumul.exporter', 'microbiologie.cumul.parametrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));
--changeset vinafood:identite:demo-031-consommation context:demo
-- VM-07 : le rôle d'administration fictif consulte les indicateurs de consommation, les antibiotiques d'un usager autour d'un
-- épisode infectieux, et définit les conversions d'unités (écran /consommation, e2e vm07).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('consommation.lire'), ('consommation.usager.lire'), ('consommation.parametrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('consommation.lire', 'consommation.usager.lire', 'consommation.parametrer') AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));

--changeset vinafood:identite:demo-033-ligne-du-temps context:demo
-- VM-08 : le rôle d'administration fictif consulte la ligne du temps des usagers (consultation consignée, EF-34).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'suivi.ligne-temps.lire'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'suivi.ligne-temps.lire' AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id));


--changeset vinafood:identite:demo-032-decision context:demo
-- VM-10 : le rôle d'administration fictif rédige les règles de dépistage et traite les alertes ; le rôle d'approbation fictif
-- (demo-006) approuve les versions de règle, par une autre personne que leur auteur (quatre yeux).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('decision.alertes.lire'), ('decision.alertes.traiter'), ('decision.regles.administrer')) AS p(permission);
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-approbation-surveillance')::uuid, 'decision.regles.approuver'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('decision.alertes.lire', 'decision.alertes.traiter', 'decision.regles.administrer', 'decision.regles.approuver') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');


--changeset vinafood:identite:demo-vm12-intervention context:demo
-- VM-12 : le rôle d'administration fictif lit, consigne, suit et corrige les interventions (tenants de démonstration et d'e2e).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('intervention.lire'), ('intervention.creer'), ('intervention.modifier')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('intervention.lire', 'intervention.creer', 'intervention.modifier') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:identite:demo-vm13-notes context:demo
-- VM-13 : le rôle d'administration fictif administre les modèles, rédige, signe et imprime les notes évolutives (tenants de
-- démonstration et d'e2e). Signer exige en plus la ressaisie du mot de passe (ADR 0054).
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('intervention.modele.administrer'), ('intervention.note.rediger'), ('intervention.note.signer'),
                   ('intervention.note.imprimer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('intervention.modele.administrer', 'intervention.note.rediger', 'intervention.note.signer', 'intervention.note.imprimer') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:identite:demo-vm15-rapports context:demo
-- VM-15 : le rôle d'administration fictif exécute les rapports et administre les rapports préconfigurés.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, p.permission
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id)
CROSS JOIN (VALUES ('rapport.executer'), ('rapport.modeles.administrer')) AS p(permission);
--rollback DELETE FROM identite.permission_role WHERE permission IN ('rapport.executer', 'rapport.modeles.administrer') AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');

--changeset vinafood:identite:demo-vm13c-depots context:demo
-- VM-13c (ADR 0060) : le rôle d'administration fictif administre le dépôt des notes au dossier de l'usager (tenants de
-- démonstration et d'e2e). La récupération (intervention.depot.recuperer) revient au compte de service du système de dossier de
-- l'établissement : aucune personne de démonstration ne la reçoit.
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'intervention.depot.administrer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0'), ('0f3c2b1a-0000-4000-8000-00000000e2e9')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'intervention.depot.administrer' AND locataire_id IN ('0f3c2b1a-0000-4000-8000-00000000d3a0', '0f3c2b1a-0000-4000-8000-00000000e2e9');
