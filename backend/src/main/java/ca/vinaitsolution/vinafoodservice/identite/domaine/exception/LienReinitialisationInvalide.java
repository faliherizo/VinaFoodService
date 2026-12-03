package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Lien de réinitialisation inconnu, expiré, déjà utilisé ou d'un autre tenant : même réponse (VM-02, CA-6). */
public class LienReinitialisationInvalide extends RegleMetierViolee {

    public static final String CODE = "identite.reinitialisation.lien-invalide";

    public LienReinitialisationInvalide() {
        super(CODE);
    }
}
