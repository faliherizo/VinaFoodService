package ca.vinaitsolution.vinafoodservice.pilotage.application.critere;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Des sites et des jours, du premier au dernier inclus, lus en une fois (EF-63, VF-34b). */
public record CriteresJoursSites(Set<UUID> sites, LocalDate du, LocalDate au) {

    public CriteresJoursSites {
        sites = Set.copyOf(sites);
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
    }
}
