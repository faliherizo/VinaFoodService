package ca.vinaitsolution.vinafoodservice.pilotage.application.critere;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Un site et des jours, du premier au dernier inclus (EF-63). */
public record CriteresJoursSite(UUID site, LocalDate du, LocalDate au) {

    public CriteresJoursSite {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
    }
}
