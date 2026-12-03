package ca.vinaitsolution.vinafoodservice.locataire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.Set;

/** Codes des modules désactivés d'un tenant ; vide si le tenant n'est pas inscrit. */
public interface ModulesLocataireLecture {

    Optional<Set<String>> inactifs(LocataireId locataire);
}
