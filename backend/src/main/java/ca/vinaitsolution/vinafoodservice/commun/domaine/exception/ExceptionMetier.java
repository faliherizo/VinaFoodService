package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

import java.util.Objects;

/**
 * Racine des exceptions métier. Le {@code code} est une clé stable que le client traduit ; il ne change jamais une fois publié.
 * Le message ne contient jamais de renseignement personnel ni de valeur saisie.
 */
public abstract class ExceptionMetier extends RuntimeException {

    private final String code;

    protected ExceptionMetier(String code) {
        super(Objects.requireNonNull(code, "code"));
        this.code = code;
    }

    public String code() {
        return code;
    }
}
