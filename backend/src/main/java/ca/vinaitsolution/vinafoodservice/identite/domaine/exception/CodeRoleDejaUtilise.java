package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Code de rôle déjà pris dans le tenant. */
public class CodeRoleDejaUtilise extends ConflitMetier {

    public static final String CODE = "identite.role.code-deja-utilise";

    public CodeRoleDejaUtilise() {
        super(CODE);
    }
}
