package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Preuve de second facteur attendue du fournisseur fédéré : une méthode {@code amr} ({@code mfa}) ou un contexte d'authentification
 * {@code acrs} de l'accès conditionnel ({@code c1}…), donnée du tenant (ADR 0111). Une méthode RFC 8176 qui ne prouve qu'un facteur
 * est refusée : la présenter seule ouvrirait l'administration à une session au mot de passe.
 */
public record PreuveSecondFacteur(String valeur) {

    public static final String CHAMP = "preuve";
    static final String INVALIDE = "identite.protection.preuve-invalide";
    static final String FACTEUR_UNIQUE = "identite.protection.preuve-facteur-unique";
    /** Méthodes RFC 8176 §2 qui, seules, ne prouvent qu'un facteur : connaissance, possession ou inhérence, jamais deux. */
    static final Set<String> FACTEUR_UNIQUE_RFC8176 = Set.of("face", "fpt", "geo", "hwk", "iris", "kba", "pin", "pop", "pwd", "rba",
            "retina", "sc", "sms", "swk", "tel", "user", "vbm", "wia");
    /** Déclaré avant {@link #PAR_DEFAUT}, dont la construction le lit. */
    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9._:-]{1,64}");
    public static final PreuveSecondFacteur PAR_DEFAUT = new PreuveSecondFacteur("mfa");

    public PreuveSecondFacteur {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        if (FACTEUR_UNIQUE_RFC8176.contains(valeur.toLowerCase(Locale.ROOT))) {
            throw ValidationEchouee.surLeChamp(CHAMP, FACTEUR_UNIQUE);
        }
    }
}
