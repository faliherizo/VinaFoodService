package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.stream.IntStream;

/**
 * Demi-largeur de la saison, en jours (7 à 91) : un jour observé est de la même saison que le jour de référence s'il en est à au
 * plus cet écart, quelle que soit l'année (VF-17, ADR 0126). La saison suit le calendrier du site, sans table mois → saison figée.
 */
public record EcartSaison(Integer valeur) {

    static final int MINIMUM = 7;
    static final int MAXIMUM = 91;
    static final String INVALIDE = "prevision.popularite.parametres.ecart-saison-invalide";

    public EcartSaison {
        BornesEntieres.verifier(valeur, new BornesEntieres.Bornes(MINIMUM, MAXIMUM), "ecartSaisonJours", INVALIDE);
    }

    /** Le jour observé tombe-t-il dans la saison du jour de référence (même époque, à l'année près) ? */
    public boolean memeSaison(LocalDate reference, LocalDate observe) {
        return IntStream.rangeClosed(-1, 1).mapToObj(decalage -> reference.withYear(observe.getYear() + decalage))
                .anyMatch(epoque -> Math.abs(ChronoUnit.DAYS.between(epoque, observe)) <= valeur);
    }

    public LocalDate debut(LocalDate reference) {
        return reference.minusDays(valeur);
    }

    public LocalDate fin(LocalDate reference) {
        return reference.plusDays(valeur);
    }
}
