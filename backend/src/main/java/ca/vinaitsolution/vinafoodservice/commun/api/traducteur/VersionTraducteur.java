package ca.vinaitsolution.vinafoodservice.commun.api.traducteur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.VersionRequise;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Version d'un agrégat ⇄ étiquette d'entité HTTP (RFC 9110 §8.8.3) : {@code ETag} à la lecture, {@code If-Match} exigé à la
 * modification (ADR 0040). Seule l'étiquette forte d'une version précise est admise : {@code *} (« n'importe quelle version »)
 * est une écriture aveugle, refusée comme l'absence d'en-tête (428) ; {@code W/} ou une liste est illisible (400).
 */
public final class VersionTraducteur {

    public static final String SI_CORRESPOND = "If-Match";
    static final String FORMAT_INVALIDE = "commun.validation.format-invalide";
    private static final Pattern ETIQUETTE = Pattern.compile("^\"(\\d{1,18})\"$");
    private static final String TOUTE_VERSION = "*";

    private VersionTraducteur() {
    }

    public static String etiquette(VersionAgregat version) {
        return "\"" + version.numero() + "\"";
    }

    /**
     * @throws VersionRequise    si l'en-tête est absent, vide ou {@code *} (428)
     * @throws ValidationEchouee si l'en-tête n'est pas l'étiquette forte d'une version (400)
     */
    public static VersionAgregat versionLue(Optional<String> siCorrespond) {
        String valeur = siCorrespond.map(String::strip).filter(texte -> !texte.isEmpty() && !texte.equals(TOUTE_VERSION))
                .orElseThrow(VersionRequise::new);
        Matcher lue = ETIQUETTE.matcher(valeur);
        if (!lue.matches()) {
            throw ValidationEchouee.surLeChamp(SI_CORRESPOND, FORMAT_INVALIDE);
        }
        return new VersionAgregat(Long.parseLong(lue.group(1)));
    }
}
