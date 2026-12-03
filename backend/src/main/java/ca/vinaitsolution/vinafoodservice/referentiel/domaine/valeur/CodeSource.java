package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Code tel qu'émis par le système source (code local, LOINC, SNOMED CT… — Q-34), conservé à l'identique : la casse et la
 * ponctuation font partie du code. Seuls les caractères ASCII imprimables sont admis (1 à 100, sans espace aux extrémités).
 */
public record CodeSource(String valeur) {

    static final String INVALIDE = "referentiel.correspondance.code-source-invalide";
    private static final Pattern FORMAT = Pattern.compile("[!-~](?:[ -~]{0,98}[!-~])?");

    public CodeSource {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("codeSource", INVALIDE);
        }
    }
}
