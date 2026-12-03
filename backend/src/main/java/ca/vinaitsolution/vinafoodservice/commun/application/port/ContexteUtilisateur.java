package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

/** Personne authentifiée de la requête en cours. */
public interface ContexteUtilisateur {

    /** @throws IllegalStateException hors d'une requête authentifiée */
    Acteur acteur();
}
