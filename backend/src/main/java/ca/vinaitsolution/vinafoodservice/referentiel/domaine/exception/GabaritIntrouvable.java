package ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception;

/**
 * Le gabarit configuré n'existe pas : erreur de configuration de la plateforme, jamais une saisie de l'utilisateur. Elle annule
 * l'inscription en cours (VF-00b, CA-3) et se rend en erreur serveur.
 */
public class GabaritIntrouvable extends IllegalStateException {

    public GabaritIntrouvable(String code) {
        super("Gabarit de référentiels introuvable : " + code);
    }
}
