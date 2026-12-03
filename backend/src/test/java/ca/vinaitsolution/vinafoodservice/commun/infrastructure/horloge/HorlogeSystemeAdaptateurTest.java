package ca.vinaitsolution.vinafoodservice.commun.infrastructure.horloge;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.horloge.adaptateur.HorlogeSystemeAdaptateur;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class HorlogeSystemeAdaptateurTest {

    private static final Instant MINUIT_TRENTE_UTC = Instant.parse("2026-11-10T00:30:00Z");
    private final HorlogeSystemeAdaptateur horloge = new HorlogeSystemeAdaptateur(
            Clock.fixed(MINUIT_TRENTE_UTC, ZoneId.of("America/Toronto")));

    @Test
    void doitDonnerLaDateDansLeFuseauDeLaPlateforme() {
        // Act
        LocalDate aujourdhui = horloge.aujourdhui();

        // Assert
        assertThat(aujourdhui).isEqualTo(LocalDate.parse("2026-11-09"));
    }

    @Test
    void doitDonnerLInstantDeLHorloge() {
        // Act
        Instant maintenant = horloge.maintenant();

        // Assert
        assertThat(maintenant).isEqualTo(MINUIT_TRENTE_UTC);
    }
}
