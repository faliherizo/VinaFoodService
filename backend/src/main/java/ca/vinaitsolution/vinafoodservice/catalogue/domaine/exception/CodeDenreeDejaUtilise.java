package ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une autre denrée du tenant porte déjà ce code produit, retirée ou non : 409. */
public class CodeDenreeDejaUtilise extends ConflitMetier {

    public static final String CODE = "catalogue.denree.code-deja-utilise";

    public CodeDenreeDejaUtilise() {
        super(CODE);
    }
}
