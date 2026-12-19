package ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Clôture d'une période de saisie (EF-63, VF-39, ADR 0167) : la période d'un jour est son mois civil ; elle est close au terme du
 * délai réglé par le tenant après son dernier jour. Une saisie faite après ce terme modifie une période arrêtée — rapports produits,
 * coûts imputés, inventaire de fin de mois.
 */
public final class PolitiqueCloture {

    private PolitiqueCloture() {
    }

    /** Dernier jour où la période du jour concerné accepte encore une saisie. */
    public static LocalDate cloture(LocalDate jourConcerne, int delaiJours) {
        return YearMonth.from(jourConcerne).atEndOfMonth().plusDays(delaiJours);
    }

    public static boolean estApresCloture(LocalDate jourConcerne, LocalDate jourSaisie, int delaiJours) {
        return jourSaisie.isAfter(cloture(jourConcerne, delaiJours));
    }
}
