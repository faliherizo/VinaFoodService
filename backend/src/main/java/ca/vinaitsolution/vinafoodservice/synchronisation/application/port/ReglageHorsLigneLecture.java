package ca.vinaitsolution.vinafoodservice.synchronisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.ParametresSynchronisationVue;

import java.util.Optional;

/** Réglage de la synchronisation du tenant avec sa version (CQRS, VF-40) ; vide s'il n'en a enregistré aucun. */
public interface ReglageHorsLigneLecture {

    Optional<ParametresSynchronisationVue> reglage(LocataireId locataire);
}
