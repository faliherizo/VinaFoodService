package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Système émetteur d'un code (ex. {@code SIL-P}) ; deviendra la référence au connecteur avec ST-01. */
public record SystemeSource(String valeur) {

    static final String INVALIDE = "referentiel.correspondance.systeme-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9_-]{0,29}");

    public SystemeSource {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("systemeSource", INVALIDE);
        }
    }
}
