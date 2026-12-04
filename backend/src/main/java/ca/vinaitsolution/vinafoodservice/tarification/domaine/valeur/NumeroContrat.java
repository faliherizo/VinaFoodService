package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Locale;
import java.util.regex.Pattern;

/** Numéro d'un contrat d'approvisionnement (ex. {@code CA-2026-014}) : unique dans le tenant, conservé en majuscules. */
public record NumeroContrat(String valeur) {

    static final String INVALIDE = "tarification.contrat.numero-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Z0-9][A-Z0-9./_-]{0,39}");

    public NumeroContrat {
        String normalise = valeur == null ? "" : valeur.strip().toUpperCase(Locale.ROOT);
        if (!FORMAT.matcher(normalise).matches()) {
            throw ValidationEchouee.surLeChamp("numero", INVALIDE);
        }
        valeur = normalise;
    }
}
