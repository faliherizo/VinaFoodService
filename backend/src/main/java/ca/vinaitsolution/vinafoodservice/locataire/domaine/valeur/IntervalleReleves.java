package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Jours consultés de l'historique des licences, bornes incluses et chacune facultative ; le début ne suit jamais la fin. */
public record IntervalleReleves(Optional<LocalDate> du, Optional<LocalDate> au) {

    static final String INVERSE = "licences.intervalle.inverse";

    public IntervalleReleves {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        if (du.isPresent() && au.isPresent() && du.get().isAfter(au.get())) {
            throw ValidationEchouee.surLeChamp("du", INVERSE);
        }
    }

    public static IntervalleReleves saisi(LocalDate du, LocalDate au) {
        return new IntervalleReleves(Optional.ofNullable(du), Optional.ofNullable(au));
    }
}
