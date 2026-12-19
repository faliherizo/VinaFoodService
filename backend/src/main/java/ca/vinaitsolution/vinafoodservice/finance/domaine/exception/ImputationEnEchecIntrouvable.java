package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Imputation en échec absente ou d'un autre tenant : 404. */
public class ImputationEnEchecIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "finance.imputation.introuvable";

    public ImputationEnEchecIntrouvable() {
        super(CODE);
    }
}
