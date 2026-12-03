package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AuthentificationRefusee;

/**
 * Défi du second facteur inconnu, expiré, épuisé ou d'un autre tenant : la personne recommence sa connexion.
 */
public class DefiInvalide extends AuthentificationRefusee {

    public static final String CODE = "identite.second-facteur.defi-invalide";

    public DefiInvalide() {
        super(CODE);
    }
}
