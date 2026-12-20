--liquibase formatted sql

--changeset vinafood:identite:demo-vf54-retrait-permissions-sante context:demo
-- VF-54 : les jeux de démonstration du socle (ADR 0100) accordaient au rôle d'administration fictif les permissions des modules de
-- santé (patient, laboratoire, pharmacie, microbiologie, parcours, suivi, décision, consommation, interventions, rapports, interfaces
-- HL7), qu'aucun module de VinaFoodService ne déclare. Retrait idempotent, après tous les changesets qui les accordent : sur une base
-- vierge, elles sont accordées puis retirées ; sur une base existante, seulement retirées. Les changesets d'origine restent intacts.
DELETE FROM identite.permission_role WHERE permission IN (
    'consommation.lire', 'consommation.parametrer', 'consommation.usager.lire', 'decision.alertes.lire', 'decision.alertes.traiter',
    'decision.regles.administrer', 'decision.regles.approuver', 'integration.administrer', 'integration.migrer', 'integration.recevoir',
    'intervention.creer', 'intervention.depot.administrer', 'intervention.lire', 'intervention.modele.administrer', 'intervention.modifier',
    'intervention.note.imprimer', 'intervention.note.rediger', 'intervention.note.signer', 'laboratoire.administrer', 'laboratoire.lire',
    'microbiologie.cumul.exporter', 'microbiologie.cumul.lire', 'microbiologie.cumul.parametrer', 'microbiologie.lire', 'parcours.lire',
    'patient.administrer', 'patient.creer', 'patient.identifiant.demasquer', 'patient.lire', 'pharmacie.administration.lire',
    'pharmacie.administrer', 'pharmacie.lire', 'pharmacie.reprendre', 'rapport.executer', 'rapport.modeles.administrer',
    'suivi.ligne-temps.lire', 'suivi.listes-travail.gerer', 'suivi.suivis.transferer');
--rollback SELECT 1;

--changeset vinafood:identite:volume-vf54-retrait-permissions-sante context:volume
-- VF-54 : même retrait pour les tenants de mesure (jeu « volume »).
DELETE FROM identite.permission_role WHERE permission IN (
    'consommation.lire', 'consommation.parametrer', 'consommation.usager.lire', 'decision.alertes.lire', 'decision.alertes.traiter',
    'decision.regles.administrer', 'decision.regles.approuver', 'integration.administrer', 'integration.migrer', 'integration.recevoir',
    'intervention.creer', 'intervention.depot.administrer', 'intervention.lire', 'intervention.modele.administrer', 'intervention.modifier',
    'intervention.note.imprimer', 'intervention.note.rediger', 'intervention.note.signer', 'laboratoire.administrer', 'laboratoire.lire',
    'microbiologie.cumul.exporter', 'microbiologie.cumul.lire', 'microbiologie.cumul.parametrer', 'microbiologie.lire', 'parcours.lire',
    'patient.administrer', 'patient.creer', 'patient.identifiant.demasquer', 'patient.lire', 'pharmacie.administration.lire',
    'pharmacie.administrer', 'pharmacie.lire', 'pharmacie.reprendre', 'rapport.executer', 'rapport.modeles.administrer',
    'suivi.ligne-temps.lire', 'suivi.listes-travail.gerer', 'suivi.suivis.transferer');
--rollback SELECT 1;
