package ca.vinaitsolution.vinafoodservice.support;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Horloge des essais : instant fixé, déplaçable. */
public final class HorlogeReglable implements Horloge {

    private Instant instant;

    public HorlogeReglable(Instant instant) {
        this.instant = instant;
    }

    @Override
    public Instant maintenant() {
        return instant;
    }

    @Override
    public LocalDate aujourdhui() {
        return LocalDate.ofInstant(instant, ZoneOffset.UTC);
    }

    public void avancer(Duration duree) {
        instant = instant.plus(duree);
    }
}
