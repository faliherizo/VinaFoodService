package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Sujet ({@code sub}) de l'utilisateur chez le fournisseur d'identité du tenant, unique dans le tenant. */
public record SujetUtilisateur(String valeur) {

    static final String INVALIDE = "identite.utilisateur.sujet-invalide";
    private static final Pattern FORMAT = Pattern.compile("[!-~]{1,200}");

    public SujetUtilisateur {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("sujet", INVALIDE);
        }
    }
}
