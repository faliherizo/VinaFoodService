package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Noms des rôles que portent des personnes du tenant (EF-62, EF-63) : ce qu'un journal ou une anomalie publie de son auteur quand
 * le lecteur n'est pas autorisé à le connaître nommément — l'auteur réduit à son rôle, sans donnée personnelle (module identite).
 */
public interface RolesActeurs {

    /** Personnes lues au plus par appel. */
    int ACTEURS_MAX = 500;

    /**
     * Rôles de chaque personne, triés par nom ; une personne sans compte ou sans rôle est absente.
     *
     * @throws IllegalArgumentException au-delà de {@value #ACTEURS_MAX} personnes (jamais une lecture tronquée)
     */
    Map<Acteur, List<String>> roles(LocataireId locataire, Set<Acteur> acteurs);
}
