package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Code saisi au second facteur (EF-33) : 6 chiffres d'une application d'authentification (TOTP), ou un code de secours de 16
 * caractères Base32. Espaces et tirets collés avec le code sont ignorés (WCAG 3.3.8 : collage permis). Jamais conservé ni journalisé
 * ; ce n'est pas un record, pour qu'aucune sérialisation ne le divulgue.
 */
public final class CodeVerification {

    public static final String CHAMP = "code";
    public static final String FORMAT = "identite.second-facteur.code-format";
    private static final Pattern TOTP = Pattern.compile("\\d{6}");
    private static final Pattern SECOURS = Pattern.compile("[A-Z2-7]{16}");
    private static final int LONGUEUR_SAISIE_MAXIMALE = 64;

    private final String valeur;
    private final boolean estTotp;

    public CodeVerification(String saisie) {
        if (saisie == null || saisie.length() > LONGUEUR_SAISIE_MAXIMALE) {
            throw ValidationEchouee.surLeChamp(CHAMP, FORMAT);
        }
        String nettoye = saisie.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        this.estTotp = TOTP.matcher(nettoye).matches();
        if (!estTotp && !SECOURS.matcher(nettoye).matches()) {
            throw ValidationEchouee.surLeChamp(CHAMP, FORMAT);
        }
        this.valeur = nettoye;
    }

    /** Code d'une application d'authentification (6 chiffres) ; sinon code de secours. */
    public boolean estTotp() {
        return estTotp;
    }

    /** À ne remettre qu'à la vérification. */
    public String reveler() {
        return valeur;
    }

    @Override
    public String toString() {
        return "CodeVerification[***]";
    }
}
