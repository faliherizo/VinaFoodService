package ca.vinaitsolution.vinafoodservice.configuration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le code est déjà celui d'un autre formulaire du tenant (MT-06 b, règle 1). */
public class CodeFormulaireDejaUtilise extends ConflitMetier {

    public static final String CODE = "configuration.formulaire.code-deja-utilise";

    public CodeFormulaireDejaUtilise() {
        super(CODE);
    }
}
