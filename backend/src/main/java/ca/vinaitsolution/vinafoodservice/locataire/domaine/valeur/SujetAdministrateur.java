package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Sujet ({@code sub}) de l'administrateur initial chez le fournisseur d'identité du tenant ; MT-07 le dotera de ses droits. */
public record SujetAdministrateur(String valeur) {

    static final String INVALIDE = "locataire.administrateur-invalide";
    private static final Pattern FORMAT = Pattern.compile("[!-~]{1,200}");

    public SujetAdministrateur {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("administrateurInitial", INVALIDE);
        }
    }
}
