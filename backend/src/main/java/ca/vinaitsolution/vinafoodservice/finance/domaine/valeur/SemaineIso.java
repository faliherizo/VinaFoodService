package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Semaine ISO 8601 du contrôle hebdomadaire des prix facturés (EF-43) : du lundi au dimanche, écrite {@code AAAA-Wss}. Une facture
 * appartient à la semaine de sa date.
 */
public record SemaineIso(int annee, int semaine) {

    public static final String INVALIDE = "finance.controle.semaine-invalide";
    private static final Pattern FORME = Pattern.compile("(\\d{4})-W(\\d{2})");
    private static final int ANNEE_MIN = 2000;
    private static final int ANNEE_MAX = 2100;

    /** @throws ValidationEchouee sur {@code semaine} hors des bornes ou au-delà de la dernière semaine de l'année */
    public SemaineIso {
        if (annee < ANNEE_MIN || annee > ANNEE_MAX || semaine < 1
                || semaine > LocalDate.of(annee, 6, 1).range(IsoFields.WEEK_OF_WEEK_BASED_YEAR).getMaximum()) {
            throw ValidationEchouee.surLeChamp("semaine", INVALIDE);
        }
    }

    /** @throws ValidationEchouee sur {@code semaine} si le texte manque ou n'a pas la forme {@code AAAA-Wss} */
    public static SemaineIso lire(String texte) {
        Matcher forme = FORME.matcher(texte == null ? "" : texte.strip());
        if (!forme.matches()) {
            throw ValidationEchouee.surLeChamp("semaine", INVALIDE);
        }
        return new SemaineIso(Integer.parseInt(forme.group(1)), Integer.parseInt(forme.group(2)));
    }

    public static SemaineIso de(LocalDate jour) {
        return new SemaineIso(jour.get(IsoFields.WEEK_BASED_YEAR), jour.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
    }

    /** Lundi de la semaine. */
    public LocalDate du() {
        return LocalDate.of(annee, 6, 1).with(IsoFields.WEEK_OF_WEEK_BASED_YEAR, semaine).with(DayOfWeek.MONDAY);
    }

    /** Dimanche de la semaine. */
    public LocalDate au() {
        return du().plusDays(6);
    }

    @Override
    public String toString() {
        return String.format("%04d-W%02d", annee, semaine);
    }
}
