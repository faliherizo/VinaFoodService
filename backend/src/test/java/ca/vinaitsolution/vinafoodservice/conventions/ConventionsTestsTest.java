package ca.vinaitsolution.vinafoodservice.conventions;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Porte bloquante des normes §6.2 : toute méthode {@code @Test}/{@code @ParameterizedTest} de {@code src/test/java}
 * suit Arrange / Act / Assert. Les méthodes utilitaires (fabriques, aides des suites de contrat) ne sont pas des tests
 * et ne sont pas contrôlées ; les tests déclarés dans une suite de contrat, eux, le sont.
 */
@Tag("architecture")
class ConventionsTestsTest {

    private static final Path SOURCES_DE_TEST = Path.of("src", "test", "java");

    @Test
    void toutTestSuitArrangeActAssert() {
        // Arrange
        List<MethodeDeTest> methodes = methodesDeTest(SOURCES_DE_TEST);

        // Act
        List<String> ecarts = methodes.stream().flatMap(methode -> ControleAaa.ecarts(methode).stream()).toList();

        // Assert
        assertThat(methodes).isNotEmpty();
        assertThat(ecarts).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("exemples")
    void leControleReconnaitChaqueStructure(String cas, String corps, int ecartsAttendus) {
        // Arrange
        String source = "class Exemple {\n    @Test\n    void exemple() {\n" + corps + "\n    }\n}\n";
        MethodeDeTest methode = ExtracteurMethodesDeTest.extraire("Exemple.java", source).getFirst();

        // Act
        List<String> ecarts = ControleAaa.ecarts(methode);

        // Assert
        assertThat(ecarts).hasSize(ecartsAttendus);
    }

    static Stream<Arguments> exemples() {
        return Stream.of(
                Arguments.of("conforme", "// Arrange\nint a = 1;\n// Act\nint b = a + 1;\n// Assert\nassertThat(b);", 0),
                Arguments.of("sans Arrange", "// Act\nint b = 1;\n// Assert\nassertThat(b);", 0),
                Arguments.of("exception attendue", "// Act & Assert\nassertThatThrownBy(() -> f());", 0),
                Arguments.of("lambda en bloc", "// Act\nRunnable r = () -> { a(); b(); };\n// Assert\nr.run();", 0),
                Arguments.of("chaîne contenant if", "// Act\nString s = \"if (x) { ; }\";\n// Assert\nf(s);", 0),
                Arguments.of("sans marqueur", "int a = 1;\nassertThat(a);", 1),
                Arguments.of("désordre", "// Act\nf();\n// Arrange\nint a = 1;\n// Assert\ng();", 1),
                Arguments.of("deux Act", "// Act\nf();\n// Act\ng();\n// Assert\nh();", 1),
                Arguments.of("deux actions", "// Act\nf();\ng();\n// Assert\nh();", 1),
                Arguments.of("code avant marqueur", "int a = 1;\n// Act\nf();\n// Assert\ng();", 1),
                Arguments.of("Act & Assert sans exception", "// Act & Assert\nassertThat(f()).isTrue();", 1),
                Arguments.of("logique", "// Act\nint a = f();\n// Assert\nif (a > 0) { g(); }", 1),
                Arguments.of("section vide", "// Arrange\n// Act\nf();\n// Assert\ng();", 1));
    }

    private static List<MethodeDeTest> methodesDeTest(Path racine) {
        try (Stream<Path> fichiers = Files.walk(racine)) {
            return fichiers.filter(fichier -> fichier.toString().endsWith(".java"))
                    .flatMap(fichier -> ExtracteurMethodesDeTest.extraire(racine.relativize(fichier).toString(),
                            lire(fichier)).stream())
                    .toList();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static String lire(Path fichier) {
        try {
            return Files.readString(fichier, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
