package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/**
 * Second facteur exigé hors du réseau de l'établissement, mais pas encore enrôlé (EF-33) : rendu seulement après un mot de passe
 * juste ; l'enrôlement ne se fait jamais par le seul mot de passe depuis Internet.
 */
public class EnrolementRequis extends AccesInterdit {

    public static final String CODE = "identite.second-facteur.enrolement-requis";

    public EnrolementRequis() {
        super(CODE);
    }
}
