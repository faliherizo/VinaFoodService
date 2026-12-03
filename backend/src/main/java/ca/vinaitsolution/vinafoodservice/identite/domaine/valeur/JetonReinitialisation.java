package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Jeton du lien de réinitialisation (256 bits, Base64 URL) : remis par courriel, seule son empreinte est conservée. Ce n'est pas un
 * record, pour qu'aucune sérialisation ni journal ne le divulgue.
 */
public final class JetonReinitialisation {

    static final String INVALIDE = "identite.reinitialisation.jeton-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final String secret;

    public JetonReinitialisation(String secret) {
        if (secret == null || !FORMAT.matcher(secret).matches()) {
            throw ValidationEchouee.surLeChamp("jeton", INVALIDE);
        }
        this.secret = secret;
    }

    /** À ne remettre qu'au courriel de la personne et au calcul d'empreinte. */
    public String reveler() {
        return secret;
    }

    @Override
    public String toString() {
        return "JetonReinitialisation[***]";
    }
}
