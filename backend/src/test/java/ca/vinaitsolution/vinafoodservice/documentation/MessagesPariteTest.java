package ca.vinaitsolution.vinafoodservice.documentation;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/** Normes §4 : chaque code d'erreur a son titre dans toutes les langues du produit (parité bloquante). */
class MessagesPariteTest {

    @Test
    void doitTraduireChaqueCodeDansLesDeuxLangues() throws IOException {
        // Arrange
        Properties francais = charger("/messages.properties");

        // Act
        Properties anglais = charger("/messages_en.properties");

        // Assert
        assertThat(anglais.stringPropertyNames()).isNotEmpty()
                .containsExactlyInAnyOrderElementsOf(francais.stringPropertyNames());
    }

    private static Properties charger(String ressource) throws IOException {
        Properties messages = new Properties();
        try (InputStream flux = MessagesPariteTest.class.getResourceAsStream(ressource)) {
            messages.load(flux);
        }
        return messages;
    }
}
