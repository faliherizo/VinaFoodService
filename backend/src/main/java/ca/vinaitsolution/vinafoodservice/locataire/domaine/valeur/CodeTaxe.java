package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Code d'une taxe, unique sur la plateforme (ex. {@code TPS}, {@code TVQ}). */
public record CodeTaxe(String valeur) {

    static final String INVALIDE = "locataire.taxe.code-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9-]{2,20}");

    public CodeTaxe {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("code", INVALIDE);
        }
    }
}
