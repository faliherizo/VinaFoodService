package ca.vinaitsolution.vinafoodservice.bdd.socle;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Extraction des scénarios Markdown en fonctionnalités (VF-80) : le répertoire cible est recréé, rien de périmé n'y reste. */
class ExtractionScenariosTest {

    private static final String SCENARIO = """
            # 01 — Exemple

            ```gherkin
            # language: fr
            Fonctionnalité: Exemple
              Scénario: Un cas
                Quand rien
            ```
            """;

    @TempDir
    private Path racine;

    @Test
    void doitViderLeRepertoireCibleAvantDEcrire() throws IOException {
        // Arrange
        Path scenarios = Files.createDirectories(racine.resolve("scenarios"));
        Files.writeString(scenarios.resolve("01-exemple.md"), SCENARIO, StandardCharsets.UTF_8);
        Files.writeString(scenarios.resolve("README.md"), "# Sans bloc", StandardCharsets.UTF_8);
        Path cible = Files.createDirectories(racine.resolve("cible"));
        Files.writeString(cible.resolve("99-retire.feature"), "Fonctionnalité: Périmée", StandardCharsets.UTF_8);
        Files.writeString(Files.createDirectories(cible.resolve("ancien")).resolve("02-renomme.feature"), "Fonctionnalité: Ancienne",
                StandardCharsets.UTF_8);

        // Act
        List<Path> produits = ExtractionScenarios.extraire(scenarios, cible);

        // Assert
        assertThat(produits).containsExactly(cible.resolve("01-exemple.feature"));
        assertThat(contenu(cible)).containsExactlyInAnyOrder(cible, cible.resolve("01-exemple.feature"));
        assertThat(Files.readString(cible.resolve("01-exemple.feature"), StandardCharsets.UTF_8))
                .startsWith("# Généré depuis 01-exemple.md").contains("Fonctionnalité: Exemple");
    }

    @Test
    void doitCreerLeRepertoireCibleAbsent() throws IOException {
        // Arrange
        Path scenarios = Files.createDirectories(racine.resolve("scenarios"));
        Files.writeString(scenarios.resolve("01-exemple.md"), SCENARIO, StandardCharsets.UTF_8);
        Path cible = racine.resolve("cible").resolve("fonctionnalites");

        // Act
        List<Path> produits = ExtractionScenarios.extraire(scenarios, cible);

        // Assert
        assertThat(produits).containsExactly(cible.resolve("01-exemple.feature"));
    }

    @Test
    void doitSignalerUnRepertoireDeScenariosIntrouvable() {
        // Arrange
        Path absent = racine.resolve("absent");
        Path cible = racine.resolve("cible");

        // Act & Assert
        assertThatThrownBy(() -> ExtractionScenarios.extraire(absent, cible)).isInstanceOf(UncheckedIOException.class);
    }

    private static List<Path> contenu(Path repertoire) throws IOException {
        try (Stream<Path> chemins = Files.walk(repertoire)) {
            return chemins.toList();
        }
    }
}
