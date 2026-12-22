package ca.vinaitsolution.vinafoodservice.pilotage.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Écriture du flux SSE du compteur (VF-77) : fin du flux, et client parti pendant une écriture. */
class RecepteurSseTest {

    @Test
    void doitTerminerLeFluxALaFin() {
        // Arrange
        EmetteurDEssai emetteur = new EmetteurDEssai(true);

        // Act
        new FluxAvisNonLusController.RecepteurSse(emetteur).terminer();

        // Assert
        assertThat(emetteur.termine).isTrue();
    }

    @Test
    void doitRemonterLEcritureImpossibleQuandLeClientEstParti() {
        // Arrange
        FluxAvisNonLusController.RecepteurSse recepteur = new FluxAvisNonLusController.RecepteurSse(new EmetteurDEssai(true));

        // Act & Assert
        assertThatThrownBy(() -> recepteur.nonLus(1)).isInstanceOf(UncheckedIOException.class)
                .hasCauseInstanceOf(IOException.class);
    }

    @Test
    void doitEcrireLeBattement() {
        // Arrange
        EmetteurDEssai emetteur = new EmetteurDEssai(false);

        // Act
        new FluxAvisNonLusController.RecepteurSse(emetteur).battement();

        // Assert
        assertThat(emetteur.envois).hasValue(1);
    }

    /** Émetteur qui compte ses écritures, peut les faire échouer (connexion rompue), et retient sa fin. */
    private static final class EmetteurDEssai extends SseEmitter {

        private final AtomicBoolean termine = new AtomicBoolean();
        private final AtomicInteger envois = new AtomicInteger();
        private final boolean rompu;

        EmetteurDEssai(boolean rompu) {
            this.rompu = rompu;
        }

        @Override
        public void send(SseEventBuilder evenement) throws IOException {
            envois.incrementAndGet();
            if (rompu) {
                throw new IOException("connexion rompue");
            }
        }

        @Override
        public synchronized void complete() {
            termine.set(true);
        }
    }
}
