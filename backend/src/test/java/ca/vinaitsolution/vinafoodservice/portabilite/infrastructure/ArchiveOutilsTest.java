package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure;

import ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.archive.Csv;
import ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.archive.EntreeEmpreinte;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** CSV RFC 4180 et entrées d'archive : citation, empreinte calculée sur les octets écrits, échecs d'écriture signalés. */
class ArchiveOutilsTest {

    /** Flux qui accepte les écritures jusqu'à son blocage, puis les refuse (disque plein). */
    private static final class FluxBloquable extends OutputStream {

        private boolean estBloque;

        @Override
        public void write(int octet) throws IOException {
            if (estBloque) {
                throw new IOException("disque plein");
            }
        }

        FluxBloquable bloquer() {
            estBloque = true;
            return this;
        }
    }

    @Test
    void doitCiterLesChampsSensiblesEtLaisserLesAutres() {
        // Act
        String ligne = Csv.ligne(Arrays.asList("simple", "a,b", "dit \"oui\"", "deux\nlignes", "retour\r", null));

        // Assert
        assertThat(ligne).isEqualTo("simple,\"a,b\",\"dit \"\"oui\"\"\",\"deux\nlignes\",\"retour\r\",\r\n");
    }

    @Test
    void doitCompterLesLignesEtCalculerLEmpreinteDuFichier() throws Exception {
        // Arrange
        EntreeEmpreinte entree = new EntreeEmpreinte(new ZipOutputStream(new ByteArrayOutputStream()), "t.csv");
        entree.entete(List.of("a"));
        entree.ligne(List.of("1"));

        // Act
        EntreeEmpreinte.Bilan bilan = entree.fermer("s.t");

        // Assert
        String attendue = HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest("a\r\n1\r\n".getBytes()));
        assertThat(bilan).isEqualTo(new EntreeEmpreinte.Bilan("s.t", 1, attendue));
        assertThat(entree.estEntame()).isTrue();
    }

    @Test
    void doitSignalerUneEntreeImpossible() throws IOException {
        // Arrange
        ZipOutputStream zip = new ZipOutputStream(new ByteArrayOutputStream());
        zip.close();

        // Act & Assert
        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(() -> new EntreeEmpreinte(zip, "t.csv"));
    }

    @Test
    void doitSignalerUneEcritureImpossible() {
        // Arrange
        FluxBloquable flux = new FluxBloquable();
        EntreeEmpreinte entree = new EntreeEmpreinte(new ZipOutputStream(flux), "t.csv");
        flux.bloquer();
        List<String> incompressibles = java.util.stream.Stream.generate(() -> java.util.UUID.randomUUID().toString()).limit(5_000).toList();

        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> entree.entete(incompressibles));
    }

    @Test
    void doitSignalerUneFermetureImpossible() {
        // Arrange
        FluxBloquable flux = new FluxBloquable();
        EntreeEmpreinte entree = new EntreeEmpreinte(new ZipOutputStream(flux), "t.csv");
        flux.bloquer();

        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> entree.fermer("s.t"));
    }

    @Test
    void doitSignalerUnFichierBrutImpossible() {
        // Arrange
        ZipOutputStream zip = new ZipOutputStream(new FluxBloquable().bloquer());

        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> EntreeEmpreinte.brut(zip, "m.json", new byte[70_000]));
    }

    @Test
    void doitSignalerUneFinDArchiveImpossible() {
        // Arrange
        ZipOutputStream zip = new ZipOutputStream(new FluxBloquable().bloquer());

        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> EntreeEmpreinte.terminer(zip));
    }
}
