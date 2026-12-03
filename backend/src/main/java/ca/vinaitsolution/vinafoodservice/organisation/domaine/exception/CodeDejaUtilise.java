package ca.vinaitsolution.vinafoodservice.organisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Code d'installation déjà pris dans le tenant, ou code d'unité déjà pris dans l'installation. */
public class CodeDejaUtilise extends ConflitMetier {

    public static final String INSTALLATION = "organisation.installation.code-deja-utilise";
    public static final String UNITE = "organisation.unite.code-deja-utilise";

    public CodeDejaUtilise(String code) {
        super(code);
    }
}
