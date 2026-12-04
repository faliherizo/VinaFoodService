package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Code choisi par le tenant pour une région, un site ou un lieu de stockage (ex. {@code NORD}, {@code CAMP-1}, {@code FROID}). */
public record CodeStructure(String valeur) {

    static final String INVALIDE = "organisation.code-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_-]{0,29}");

    public CodeStructure {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("code", INVALIDE);
        }
    }
}
