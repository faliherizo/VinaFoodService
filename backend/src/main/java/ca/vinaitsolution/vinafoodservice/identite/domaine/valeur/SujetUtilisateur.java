package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Sujet ({@code sub}) de l'utilisateur chez le fournisseur d'identité du tenant, unique dans le tenant. {@value #CLIENT_SCIM} est
 * réservé : c'est l'acteur des journaux pour le client de provisionnement (ADR 0111), jamais une personne.
 */
public record SujetUtilisateur(String valeur) {

    public static final String CLIENT_SCIM = "scim";
    static final String INVALIDE = "identite.utilisateur.sujet-invalide";
    private static final Pattern FORMAT = Pattern.compile("[!-~]{1,200}");

    public SujetUtilisateur {
        if (valeur == null || !FORMAT.matcher(valeur).matches() || CLIENT_SCIM.equalsIgnoreCase(valeur)) {
            throw ValidationEchouee.surLeChamp("sujet", INVALIDE);
        }
    }
}
