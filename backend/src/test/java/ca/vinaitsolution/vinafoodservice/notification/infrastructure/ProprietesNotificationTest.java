package ca.vinaitsolution.vinafoodservice.notification.infrastructure;

import ca.vinaitsolution.vinafoodservice.notification.infrastructure.proprietes.ProprietesNotification;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/** Propriétés des notifications : valeurs absentes neutres, barres obliques finales retirées de l'adresse de l'application. */
class ProprietesNotificationTest {

    @Test
    void doitNormaliserLesValeursAbsentes() {
        // Act
        ProprietesNotification proprietes = new ProprietesNotification(null, null, false, null);

        // Assert
        assertThat(proprietes).isEqualTo(new ProprietesNotification("", "", false, Duration.ofMinutes(1)));
    }

    @Test
    void doitRetirerLesBarresObliquesFinales() {
        // Act
        ProprietesNotification proprietes = new ProprietesNotification(" https://vinafood.exemple.test// ", " vinafood@exemple.ca ", true,
                Duration.ofSeconds(30));

        // Assert
        assertThat(proprietes.adresseApplication()).isEqualTo("https://vinafood.exemple.test");
        assertThat(proprietes.expediteur()).isEqualTo("vinafood@exemple.ca");
    }
}
