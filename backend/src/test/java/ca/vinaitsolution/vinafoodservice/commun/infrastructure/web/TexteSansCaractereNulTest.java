package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TexteSansCaractereNulTest {

    private final JsonMapper lecteur = JsonMapper.builder().addModule(TexteSansCaractereNul.module()).build();

    @Test
    void doitLireUnTexteOrdinaireEtUnNul() {
        // Act
        Map<String, String> valeurs = lecteur.readValue("{\"nom\": \"Tremblay\", \"note\": null}", new TypeReference<>() { });

        // Assert
        assertThat(valeurs).containsEntry("nom", "Tremblay").containsEntry("note", null);
    }

    @Test
    void doitLaisserAbsentUnTexteQueLeLecteurRameneANul() {
        // Arrange
        JsonMapper tolerant = JsonMapper.builder().addModule(TexteSansCaractereNul.module())
                .enable(DeserializationFeature.ACCEPT_EMPTY_ARRAY_AS_NULL_OBJECT).build();

        // Act
        String texte = tolerant.readValue("[]", String.class);

        // Assert
        assertThat(texte).isNull();
    }

    @Test
    void doitRefuserUnCaractereNulDansUnTexte() {
        // Act & Assert
        assertThatThrownBy(() -> lecteur.readValue("{\"nom\": \"Trem\\u0000blay\"}", new TypeReference<Map<String, String>>() { }))
                .isInstanceOf(MismatchedInputException.class).hasMessageContaining("Caractère nul refusé");
    }
}
