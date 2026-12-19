package ca.vinaitsolution.vinafoodservice.conventions;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.support.AnnotationSupport;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.annotation.Annotation;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Répartition des tests en suites lancées séparément (ADR 0166) : {@code -Punitaires}, {@code -Parchitecture},
 * {@code -Pintegration}, {@code -Pbdd}. La suite unitaire prend tout ce qui n'est pas étiqueté : une classe qui démarre Spring,
 * un conteneur ou la base sans l'étiquette {@code integration} ralentirait la suite unitaire et y échouerait sans Docker.
 */
@Tag("architecture")
class SuitesDeTestsTest {

    private static final Path SOURCES_DE_TEST = Path.of("src", "test", "java");
    /** Signes d'un test qui démarre Spring, un conteneur ou la base. */
    private static final Pattern EXIGE_LA_PILE = Pattern.compile(
            "@SpringBootTest|@WebMvcTest|@DataJpaTest|IntegrationPostgres|org\\.testcontainers");
    private static final Pattern CLASSE = Pattern.compile("^(?:public\\s+|abstract\\s+|final\\s+)*class\\s+(\\w+)", Pattern.MULTILINE);

    @Test
    void chaqueTestQuiDemarreLaPileEstDeLaSuiteDIntegration() {
        // Arrange
        List<Path> sources = sourcesDeTest().filter(source -> EXIGE_LA_PILE.matcher(lire(source)).find()).toList();

        // Act
        List<String> sansEtiquette = sources.stream().filter(source -> !etiquettes(source).contains("integration"))
                .map(Path::toString).toList();

        // Assert
        assertThat(sources).hasSizeGreaterThan(100);
        assertThat(sansEtiquette).isEmpty();
    }

    @Test
    void chaqueTestArchUnitEstDeLaSuiteDArchitecture() {
        // Arrange
        List<Path> sources = sourcesDeTest().filter(source -> lire(source).contains("@AnalyzeClasses")).toList();

        // Act
        List<String> sansEtiquette = sources.stream()
                .filter(source -> !etiquettesArchUnit(classe(source)).contains("architecture")).map(Path::toString).toList();

        // Assert
        assertThat(sources).isNotEmpty();
        assertThat(sansEtiquette).isEmpty();
    }

    /** Classes de test (suffixe Test, contrats hérités compris), hors celle-ci qui cite les signes sans en démarrer aucun. */
    private static Stream<Path> sourcesDeTest() {
        try (Stream<Path> fichiers = Files.walk(SOURCES_DE_TEST)) {
            return fichiers.filter(fichier -> fichier.toString().endsWith("Test.java"))
                    .filter(fichier -> !fichier.endsWith(Path.of("conventions", "SuitesDeTestsTest.java"))).toList().stream();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Étiquettes JUnit effectives, héritées comprises, comme les résout la plateforme au filtrage des suites. */
    private static Set<String> etiquettes(Path source) {
        return noms(classe(source), Tag.class, Tag::value);
    }

    private static Set<String> etiquettesArchUnit(Class<?> classe) {
        assertThat(AnnotationSupport.isAnnotated(classe, AnalyzeClasses.class)).isTrue();
        return noms(classe, ArchTag.class, ArchTag::value);
    }

    private static <A extends Annotation> Set<String> noms(Class<?> classe, Class<A> type, Function<A, String> valeur) {
        return AnnotationSupport.findRepeatableAnnotations(classe, type).stream().map(valeur)
                .collect(Collectors.toSet());
    }

    private static Class<?> classe(Path source) {
        String relatif = SOURCES_DE_TEST.relativize(source).toString();
        String paquet = relatif.substring(0, relatif.lastIndexOf('/')).replace('/', '.');
        Matcher correspondance = CLASSE.matcher(lire(source));
        assertThat(correspondance.find()).as("classe de premier niveau de %s", source).isTrue();
        try {
            return Class.forName(paquet + "." + correspondance.group(1));
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException(exception);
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
