package ca.vinaitsolution.vinafoodservice.audit.infrastructure.preuves.adaptateur;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Champ du CSV des consultations (RFC 4180) : cité dès qu'il contient un séparateur, un guillemet ou une fin de ligne. */
class ChampCsvPreuvesTest {

    static Stream<Arguments> champsACiter() {
        return Stream.of(
                Arguments.of("un,deux", "\"un,deux\""),
                Arguments.of("dit \"oui\"", "\"dit \"\"oui\"\"\""),
                Arguments.of("ligne\nsuivante", "\"ligne\nsuivante\""),
                Arguments.of("ligne\rsuivante", "\"ligne\rsuivante\""));
    }

    @ParameterizedTest
    @MethodSource("champsACiter")
    void doitCiterUnChampQuiCasseraitLaLigne(String valeur, String attendu) {
        // Act
        String champ = ArchivePreuvesZipAdaptateur.champ(valeur);

        // Assert
        assertThat(champ).isEqualTo(attendu);
    }

    @Test
    void doitLaisserTelQuelUnChampSansCaractereSpecial() {
        // Act
        String champ = ArchivePreuvesZipAdaptateur.champ("admin-1");

        // Assert
        assertThat(champ).isEqualTo("admin-1");
    }
}
