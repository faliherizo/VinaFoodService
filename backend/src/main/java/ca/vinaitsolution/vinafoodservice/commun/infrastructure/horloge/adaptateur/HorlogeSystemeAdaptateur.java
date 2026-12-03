package ca.vinaitsolution.vinafoodservice.commun.infrastructure.horloge.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

/** Horloge système ; la {@link Clock} est un bean, remplacé par une horloge fixe dans les tests. */
@Component
public class HorlogeSystemeAdaptateur implements Horloge {

    private final Clock horloge;

    public HorlogeSystemeAdaptateur(Clock horloge) {
        this.horloge = horloge;
    }

    @Override
    public Instant maintenant() {
        return horloge.instant();
    }

    @Override
    public LocalDate aujourdhui() {
        return LocalDate.now(horloge);
    }
}
