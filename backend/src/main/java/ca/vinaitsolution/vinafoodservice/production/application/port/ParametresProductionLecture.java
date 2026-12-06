package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ParametresProductionVue;

import java.util.Optional;

/** Projection des paramètres de production du tenant ; vide s'ils n'ont jamais été enregistrés. */
public interface ParametresProductionLecture {

    Optional<ParametresProductionVue> parametres(LocataireId locataire);
}
