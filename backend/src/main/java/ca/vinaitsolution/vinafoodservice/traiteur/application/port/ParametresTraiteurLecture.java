package ca.vinaitsolution.vinafoodservice.traiteur.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ParametresTraiteurVue;

import java.util.Optional;

/** Projection des paramètres du service de traiteur ; vide s'ils n'ont jamais été enregistrés. */
public interface ParametresTraiteurLecture {

    Optional<ParametresTraiteurVue> parametres(LocataireId locataire);
}
