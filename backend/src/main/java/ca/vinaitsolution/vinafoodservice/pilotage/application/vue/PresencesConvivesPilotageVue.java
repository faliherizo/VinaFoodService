package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;

/**
 * Présences d'un site sur une période (VF-51) : présences réelles saisies, présences prévues des jours sans présence réelle et
 * nombre de ces jours (ADR 0179).
 */
public record PresencesConvivesPilotageVue(long reelles, long prevues, int joursPrevus) {

    public PresencesConvivesPilotageVue {
        if (reelles < 0 || prevues < 0 || joursPrevus < 0) {
            throw new IllegalArgumentException("Des présences ne sont jamais négatives");
        }
    }

    /** Présences comptées : réelles, et prévues à défaut. */
    public BigDecimal total() {
        return BigDecimal.valueOf(reelles + prevues);
    }

    public boolean estEstimee() {
        return joursPrevus > 0;
    }
}
