package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.regex.Pattern;

/** Clé d'aide d'un écran (MT-11, règle 5) : lettre puis lettres, chiffres, points ou traits d'union, 60 caractères au plus. */
public record CleEcran(String valeur) {

    public static final String INVALIDE = "configuration.aide.cle-invalide";
    private static final Pattern MOTIF = Pattern.compile("[a-zA-Z][a-zA-Z0-9.-]{0,59}");

    public CleEcran {
        Objects.requireNonNull(valeur, "valeur");
        if (!MOTIF.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("cle", INVALIDE);
        }
    }
}
