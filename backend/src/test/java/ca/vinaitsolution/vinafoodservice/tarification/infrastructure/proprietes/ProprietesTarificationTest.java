package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.proprietes;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Attente du verrou des chargements (VF-03c) : 15 s par défaut, au moins 1 ms. */
class ProprietesTarificationTest {

    @Test
    void doitAttendreQuinzeSecondesParDefaut() {
        // Act
        ProprietesTarification proprietes = new ProprietesTarification(null);

        // Assert
        assertThat(proprietes.attenteMaximaleChargement()).isEqualTo(Duration.ofSeconds(15));
    }

    @Test
    void doitAdmettreUneMilliseconde() {
        // Act
        ProprietesTarification proprietes = new ProprietesTarification(Duration.ofMillis(1));

        // Assert
        assertThat(proprietes.attenteMaximaleChargement()).isEqualTo(Duration.ofMillis(1));
    }

    @Test
    void doitRefuserUneAttenteNulleQuePostgresqlLiraitIllimitee() {
        // Act & Assert
        assertThatThrownBy(() -> new ProprietesTarification(Duration.ZERO)).isInstanceOf(IllegalArgumentException.class);
    }
}
