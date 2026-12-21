package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Port publié (VF-59, module identite) : adresse courriel nominative du compte <strong>actif</strong> d'une personne, telle que
 * l'identité la connaît (compte local) ; aucune pour un compte fédéré sans adresse, désactivé, inconnu ou d'un autre tenant. L'adresse
 * n'est jamais copiée hors de l'identité : elle est relue à chaque usage.
 */
public interface CourrielsNominatifs {

    /** Sujets lus au plus par lecture. */
    int SUJETS_MAX = 5_000;

    Optional<String> courriel(LocataireId locataire, Acteur acteur);

    /**
     * Adresses des sujets demandés qui en ont une ; les autres sont absents.
     *
     * @throws IllegalArgumentException au-delà de {@value #SUJETS_MAX} sujets
     */
    Map<String, String> courriels(LocataireId locataire, Set<String> sujets);
}
