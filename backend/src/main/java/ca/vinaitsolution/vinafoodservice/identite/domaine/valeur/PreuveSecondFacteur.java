package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Preuve de second facteur attendue du fournisseur fédéré : une méthode {@code amr} ({@code mfa}) ou un contexte d'authentification
 * {@code acrs} de l'accès conditionnel ({@code c1}…), donnée du tenant (ADR 0111).
 */
public record PreuveSecondFacteur(String valeur) {

    public static final String CHAMP = "preuve";
    static final String INVALIDE = "identite.protection.preuve-invalide";
    /** Déclaré avant {@link #PAR_DEFAUT}, dont la construction le lit. */
    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9._:-]{1,64}");
    public static final PreuveSecondFacteur PAR_DEFAUT = new PreuveSecondFacteur("mfa");

    public PreuveSecondFacteur {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
    }
}
