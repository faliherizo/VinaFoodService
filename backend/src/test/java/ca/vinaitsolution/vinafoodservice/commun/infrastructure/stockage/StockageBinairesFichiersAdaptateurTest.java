package ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesFichiersAdaptateur;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Stockage de binaires en fichiers : contrat, clé confinée sous la racine, pannes d'écriture et de lecture remontées. */
class StockageBinairesFichiersAdaptateurTest implements StockageBinairesContrat {

    @TempDir
    Path racine;

    private final List<Path> verrouilles = new ArrayList<>();

    @Override
    public StockageBinaires stockage() {
        return new StockageBinairesFichiersAdaptateur(racine);
    }

    /** Rend les dossiers verrouillés supprimables, pour que le répertoire temporaire de l'essai soit nettoyé. */
    @AfterEach
    void deverrouiller() throws IOException {
        for (Path verrouille : verrouilles) {
            Files.setPosixFilePermissions(verrouille, PosixFilePermissions.fromString("rwxr-xr-x"));
        }
    }

    @Test
    void doitRemonterLaPanneDUnRetraitImpossibleSansPerdreLeBinaire() throws IOException {
        // Arrange
        stockage().deposer("tenant/piece", new byte[] {1}, "image/png");
        verrouilles.add(Files.setPosixFilePermissions(racine.resolve("tenant"), PosixFilePermissions.fromString("r-xr-xr-x")));

        // Act
        Throwable panne = catchThrowable(() -> stockage().retirerPrefixe("tenant"));

        // Assert
        assertThat(panne).isInstanceOf(UncheckedIOException.class).hasCauseInstanceOf(AccessDeniedException.class);
        assertThat(stockage().lire("tenant/piece")).isPresent();
    }

    @Test
    void doitRefuserUneCleQuiSortDeLaRacine() {
        // Arrange
        List<ThrowingCallable> acces = List.of(() -> stockage().lire("../ailleurs"), () -> stockage().deposer(".", new byte[] {1}, "image/png"));

        // Act
        List<Throwable> refus = acces.stream().map(Assertions::catchThrowable).toList();

        // Assert
        assertThat(refus).hasSize(2).allMatch(IllegalArgumentException.class::isInstance);
    }

    @Test
    void doitRemonterLesPannesDuSystemeDeFichiers() throws IOException {
        // Arrange
        Files.writeString(racine.resolve("bloque"), "fichier ordinaire");
        Files.createDirectories(racine.resolve("dossier/piece/occupe"));

        List<ThrowingCallable> acces = List.of(() -> stockage().deposer("bloque/piece", new byte[] {1}, "image/png"),
                () -> stockage().lire("dossier/piece"), () -> stockage().deposer("dossier/piece", new byte[] {1}, "image/png"));

        // Act
        List<Throwable> pannes = acces.stream().map(Assertions::catchThrowable).toList();

        // Assert
        assertThat(pannes).hasSize(3).allMatch(UncheckedIOException.class::isInstance);
        assertThat(Files.list(racine.resolve("dossier")).filter(chemin -> chemin.getFileName().toString().endsWith(".tmp"))).isEmpty();
    }
}
