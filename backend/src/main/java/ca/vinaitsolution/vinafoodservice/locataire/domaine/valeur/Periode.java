package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.regex.Pattern;

/** Période de préfacturation : un mois civil, écrit {@code AAAA-MM} (ADR 0021). */
public record Periode(YearMonth mois) {

    static final String INVALIDE = "locataire.prefacture.periode-invalide";
    private static final Pattern FORMAT = Pattern.compile("\\d{4}-\\d{2}");

    public Periode {
        Objects.requireNonNull(mois, "mois");
    }

    public static Periode saisie(String valeur) {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("periode", INVALIDE);
        }
        try {
            return new Periode(YearMonth.parse(valeur));
        } catch (DateTimeParseException erreur) {
            throw ValidationEchouee.surLeChamp("periode", INVALIDE);
        }
    }

    public String valeur() {
        return mois.toString();
    }
}
