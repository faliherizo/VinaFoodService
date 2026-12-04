package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Nom d'utilisateur SCIM ({@code userName}, ex. le nom d'utilisateur principal Entra), unique dans le tenant ; il devient le sujet du
 * compte à sa création (ADR 0111) : mêmes caractères qu'un sujet.
 */
public record NomUtilisateurScim(String valeur) {

    public static final String CHAMP = "userName";
    static final String INVALIDE = "identite.scim.nom-utilisateur-invalide";
    private static final Pattern FORMAT = Pattern.compile("[!-~]{1,200}");

    public NomUtilisateurScim {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
    }

    public SujetUtilisateur sujet() {
        return new SujetUtilisateur(valeur);
    }
}
