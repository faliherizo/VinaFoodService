package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Code choisi par le tenant pour un catalogue (ex. {@code famille-aliments}) ; aucun code n'est attendu par le logiciel. */
public record CodeCatalogue(String valeur) {

    static final String INVALIDE = "referentiel.catalogue.code-invalide";
    private static final Pattern FORMAT = Pattern.compile("[a-z0-9][a-z0-9-]{0,39}");

    public CodeCatalogue {
        exigerConforme("code", valeur);
    }

    /** Même validation, rapportée sur le champ de la demande qui porte ce code (ex. le paramètre {@code catalogue}). */
    public static CodeCatalogue duChamp(String champ, String valeur) {
        exigerConforme(champ, valeur);
        return new CodeCatalogue(valeur);
    }

    private static void exigerConforme(String champ, String valeur) {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
    }
}
