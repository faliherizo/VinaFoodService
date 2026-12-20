package ca.vinaitsolution.vinafoodservice.documentation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * VF-54 : le socle vient d'un produit de santé (ADR 0100) ; ses messages ne doivent pas réapparaître dans VinaFoodService. Les termes
 * refusés et les exceptions motivées sont des données (documentation/termes-hors-domaine.properties), pas du code.
 */
class MessagesSansVestigeSanteTest {

    private static final String PREFIXE_TERME = "terme.";
    private static final String PREFIXE_EXCEPTION = "exception.";

    @ParameterizedTest
    @ValueSource(strings = {"/messages.properties", "/messages_en.properties"})
    void doitRefuserToutTermeDuDomaineDeLaSante(String ressource) throws IOException {
        // Arrange
        Properties garde = charger("/documentation/termes-hors-domaine.properties");

        // Act
        List<String> trouves = vestiges(charger(ressource), garde);

        // Assert
        assertThat(trouves).isEmpty();
    }

    @Test
    void doitSignalerUnTermeDansLaCleCommeDansLeTexte() throws IOException {
        // Arrange
        Properties garde = charger("/documentation/termes-hors-domaine.properties");
        Properties messages = new Properties();
        messages.setProperty("patient.introuvable", "Introuvable");
        messages.setProperty("menu.cycle.introuvable", "Message HL7 illisible");
        messages.setProperty("recette.introuvable", "Recette introuvable");

        // Act
        List<String> trouves = vestiges(messages, garde);

        // Assert
        assertThat(trouves).containsExactly("menu.cycle.introuvable — hl7", "patient.introuvable — patient");
    }

    @Test
    void doitMotiverChaqueExceptionEtViserUneCleExistante() throws IOException {
        // Arrange
        Properties garde = charger("/documentation/termes-hors-domaine.properties");
        Set<String> cles = charger("/messages.properties").stringPropertyNames();

        // Act
        List<String> orphelines = exceptions(garde).entrySet().stream()
                .filter(exception -> !cles.contains(exception.getKey()) || exception.getValue().isBlank())
                .map(Map.Entry::getKey).toList();

        // Assert
        assertThat(orphelines).isEmpty();
    }

    private static List<String> vestiges(Properties messages, Properties garde) {
        List<Pattern> termes = garde.stringPropertyNames().stream().filter(nom -> nom.startsWith(PREFIXE_TERME)).sorted()
                .map(nom -> Pattern.compile(garde.getProperty(nom), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)).toList();
        Set<String> admises = exceptions(garde).keySet();
        return messages.stringPropertyNames().stream().filter(cle -> !admises.contains(cle)).sorted()
                .flatMap(cle -> termes.stream().filter(terme -> terme.matcher(cle).find()
                        || terme.matcher(messages.getProperty(cle)).find()).map(terme -> cle + " — " + terme.pattern()))
                .toList();
    }

    private static Map<String, String> exceptions(Properties garde) {
        return garde.stringPropertyNames().stream().filter(nom -> nom.startsWith(PREFIXE_EXCEPTION))
                .collect(Collectors.toMap(nom -> nom.substring(PREFIXE_EXCEPTION.length()), garde::getProperty));
    }

    private static Properties charger(String ressource) throws IOException {
        Properties proprietes = new Properties();
        try (InputStream flux = MessagesSansVestigeSanteTest.class.getResourceAsStream(ressource)) {
            proprietes.load(new InputStreamReader(flux, StandardCharsets.UTF_8));
        }
        return proprietes;
    }
}
