package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Le second facteur est déjà actif : l'administrateur doit le réinitialiser avant un nouvel enrôlement.
 */
public class SecondFacteurDejaActif extends ConflitMetier {

    public static final String CODE = "identite.second-facteur.deja-actif";

    public SecondFacteurDejaActif() {
        super(CODE);
    }
}
