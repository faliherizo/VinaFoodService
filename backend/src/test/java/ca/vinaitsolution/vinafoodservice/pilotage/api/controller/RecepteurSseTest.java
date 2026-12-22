package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Écriture du flux SSE du compteur (VF-77) : fin du flux, et client parti pendant une écriture. */
class RecepteurSseTest {

    @Test
    void doitTerminerLeFluxALaFin() {
        // Arrange
        EmetteurDEssai emetteur = new EmetteurDEssai();

        // Act
        new FluxAvisNonLusController.RecepteurSse(emetteur).terminer();

        // Assert
        assertThat(emetteur.termine).isTrue();
    }

    @Test
    void doitRemonterLEcritureImpossibleQuandLeClientEstParti() {
        // Arrange
        FluxAvisNonLusController.RecepteurSse recepteur = new FluxAvisNonLusController.RecepteurSse(new EmetteurDEssai());

        // Act & Assert
        assertThatThrownBy(() -> recepteur.nonLus(1)).isInstanceOf(UncheckedIOException.class)
                .hasCauseInstanceOf(IOException.class);
    }

    /** Émetteur dont chaque écriture échoue (connexion rompue) et qui retient sa fin. */
    private static final class EmetteurDEssai extends SseEmitter {

        private final AtomicBoolean termine = new AtomicBoolean();

        @Override
        public void send(SseEventBuilder evenement) throws IOException {
            throw new IOException("connexion rompue");
        }

        @Override
        public synchronized void complete() {
            termine.set(true);
        }
    }
}
