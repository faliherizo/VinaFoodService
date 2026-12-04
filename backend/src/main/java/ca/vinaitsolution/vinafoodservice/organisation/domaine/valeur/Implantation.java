package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Où et quand un site sert des repas : période d'activité, fuseau horaire, région facultative, capacité facultative. */
public record Implantation(PeriodeActivite periode, FuseauHoraire fuseau, Optional<RegionId> region, Optional<Capacite> capacite) {

    public Implantation {
        Objects.requireNonNull(periode, "periode");
        Objects.requireNonNull(fuseau, "fuseau");
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(capacite, "capacite");
    }

    /** Site sans région ni capacité, ouvert le jour donné. */
    public static Implantation ouverteLe(LocalDate debut, FuseauHoraire fuseau) {
        return new Implantation(PeriodeActivite.ouverteLe(debut), fuseau, Optional.empty(), Optional.empty());
    }

    public Implantation fermeeLe(LocalDate date) {
        return new Implantation(new PeriodeActivite(periode.activeDu(), Optional.of(date)), fuseau, region, capacite);
    }
}
