package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le reliquat ne peut rester attendu : tout ce qui était attendu est livré (VF-91) : 409. */
public class SansReliquat extends ConflitMetier {

    public static final String CODE = "approvisionnement.reception.sans-reliquat";

    public SansReliquat() {
        super(CODE);
    }
}
