package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Valeur d'identifiant telle que saisie ou reçue ; sa forme normalisée (sans espaces, tirets ni points, en majuscules) est
 * celle qui est validée, chiffrée et indexée, pour que « 046 454 286 » et « 046-454-286 » soient le même identifiant.
 */
public record ValeurSaisie(String brute) {

    public static final int LONGUEUR_MAXIMALE = 64;
    static final String INVALIDE = "referentiel.identifiant.valeur-invalide";
    private static final Pattern SEPARATEURS = Pattern.compile("[\\s.-]");

    public ValeurSaisie {
        if (!estAcceptable(brute)) {
            throw ValidationEchouee.surLeChamp("valeur", INVALIDE);
        }
    }

    /** Valeur vide ou trop longue : absence plutôt qu'exception, pour une vérification qui répond « invalide ». */
    public static Optional<ValeurSaisie> depuis(String brute) {
        return estAcceptable(brute) ? Optional.of(new ValeurSaisie(brute)) : Optional.empty();
    }

    private static boolean estAcceptable(String brute) {
        return brute != null && brute.length() <= LONGUEUR_MAXIMALE && !normaliser(brute).isEmpty();
    }

    public String normalisee() {
        return normaliser(brute);
    }

    private static String normaliser(String texte) {
        return SEPARATEURS.matcher(texte).replaceAll("").toUpperCase(Locale.ROOT);
    }
}
