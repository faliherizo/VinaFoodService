package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Code stable choisi par le tenant (ex. {@code NAS}, {@code MATRICULE}, {@code SITE-HULL}) ; unique dans le tenant. */
public record CodeTypeIdentifiant(String valeur) {

    static final String INVALIDE = "referentiel.type-identifiant.code-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z][A-Z0-9_-]{1,29}");

    public CodeTypeIdentifiant {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("code", INVALIDE);
        }
    }
}
