package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Code stable d'une valeur, unique dans son catalogue (ex. {@code SARM}, {@code CONTACT}). */
public record CodeValeur(String valeur) {

    static final String INVALIDE = "referentiel.valeur.code-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_.-]{0,39}");

    public CodeValeur {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("code", INVALIDE);
        }
    }
}
