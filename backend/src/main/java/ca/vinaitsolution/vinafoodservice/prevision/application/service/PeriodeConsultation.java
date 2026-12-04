package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Bornes d'une période consultée : du premier au dernier jour inclus, au plus {@code jours} jours, sinon 400 sur {@code au} avec le
 * code propre à la borne (le message nomme la borne).
 */
public final class PeriodeConsultation {

    public static final String PREVISION_INVALIDE = "prevision.periode-invalide";
    public static final String FACTEURS_INVALIDE = "prevision.facteur.periode-invalide";

    private PeriodeConsultation() {
    }

    public static void verifier(LocalDate du, LocalDate au, int jours, String code) {
        if (au.isBefore(du) || ChronoUnit.DAYS.between(du, au) >= jours) {
            throw ValidationEchouee.surLeChamp("au", code);
        }
    }
}
