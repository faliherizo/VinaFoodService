package ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;

/**
 * Le gabarit configuré n'existe pas : erreur de configuration de la plateforme, jamais une saisie de l'utilisateur. Elle annule
 * l'inscription en cours (VF-00b, CA-3) ; aucun gestionnaire HTTP ne lui est dédié, elle se rend donc en erreur serveur.
 */
public class GabaritIntrouvable extends ExceptionMetier {

    public static final String CODE = "referentiel.gabarit-introuvable";

    public GabaritIntrouvable() {
        super(CODE);
    }
}
