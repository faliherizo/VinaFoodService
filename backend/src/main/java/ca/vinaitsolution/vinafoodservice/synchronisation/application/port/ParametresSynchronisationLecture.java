package ca.vinaitsolution.vinafoodservice.synchronisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;

import java.util.Optional;

/** Paramètres de la synchronisation du tenant (CQRS) ; vide s'il n'en a réglé aucun. */
public interface ParametresSynchronisationLecture {

    Optional<DureeHorsLigne> duree(LocataireId locataire);
}
