package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Seule une imputation abandonnée se relance ; en attente ou reprise, la relance est refusée : 409. */
public class ImputationNonRelancable extends ConflitMetier {

    public static final String CODE = "finance.imputation.non-relancable";

    public ImputationNonRelancable() {
        super(CODE);
    }
}
