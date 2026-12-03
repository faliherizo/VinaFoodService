package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Code de taxe déjà présent. */
public class CodeTaxeDejaUtilise extends ConflitMetier {

    public static final String CODE = "locataire.taxe.code-deja-utilise";

    public CodeTaxeDejaUtilise() {
        super(CODE);
    }
}
