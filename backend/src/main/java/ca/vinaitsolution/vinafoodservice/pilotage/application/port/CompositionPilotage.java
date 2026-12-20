package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CompositionPilotageVue;

/**
 * Composition du tableau de bord d'une personne (couche anticorruption vers la configuration du socle, VF-52) : celle du profil de
 * ses rôles, sinon celle du tenant, sinon celle du logiciel ; au plus 12 indicateurs, dans l'ordre.
 */
public interface CompositionPilotage {

    CompositionPilotageVue composition(LocataireId locataire, Acteur acteur);
}
