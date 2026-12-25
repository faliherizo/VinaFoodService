package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Un fait à inscrire au journal n'est pas exprimé dans la devise de tenue du tenant (ADR 0172, 0209) : il n'est jamais additionné sans
 * conversion ; l'imputation est refusée et va à la file de reprise.
 */
public class DeviseNonTenue extends ConflitMetier {

    public static final String CODE = "finance.ecriture.devise-non-tenue";

    public DeviseNonTenue() {
        super(CODE);
    }
}
