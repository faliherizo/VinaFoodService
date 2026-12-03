package ca.vinaitsolution.vinafoodservice.audit.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/** Période du journal (MT-05, règle 4) : bornes facultatives ; si les deux sont données, au plus 366 jours, fin non antérieure. */
public final class PeriodeJournalValidation {

    public static final int JOURS_MAXIMUM = 366;
    static final String PERIODE_INVALIDE = "audit.journal.periode-invalide";

    private PeriodeJournalValidation() {
    }

    public static void controler(Optional<LocalDate> debut, Optional<LocalDate> fin) {
        boolean estInvalide = debut.isPresent() && fin.isPresent()
                && (fin.get().isBefore(debut.get()) || ChronoUnit.DAYS.between(debut.get(), fin.get()) >= JOURS_MAXIMUM);
        if (estInvalide) {
            throw ValidationEchouee.surLeChamp("fin", PERIODE_INVALIDE);
        }
    }
}
