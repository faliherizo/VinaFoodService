package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Objects;

/** Jour et heure du service, à l'heure locale du site. */
public record Moment(LocalDate jour, LocalTime heure) {

    public Moment {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(heure, "heure");
    }

    /** Le service a-t-il lieu au moins {@code delai} après {@code maintenant}, dans le fuseau du site ? */
    public boolean respecte(DelaiMinimal delai, Instant maintenant, ZoneId fuseau) {
        Instant service = jour.atTime(heure).atZone(fuseau).toInstant();
        return !service.isBefore(maintenant.plus(Duration.ofHours(delai.heures())));
    }
}
