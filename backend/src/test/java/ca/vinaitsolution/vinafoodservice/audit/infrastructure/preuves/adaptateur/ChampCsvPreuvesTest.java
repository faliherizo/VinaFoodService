package ca.vinaitsolution.vinafoodservice.audit.infrastructure.preuves.adaptateur;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Champ du CSV des consultations (RFC 4180) : cité dès qu'il contient un séparateur, un guillemet ou une fin de ligne. */
class ChampCsvPreuvesTest {

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"un,deux", "dit \"oui\"", "ligne\nsuivante", "ligne\rsuivante"})
    void doitCiterUnChampQuiCasseraitLaLigne(String valeur) {
        // Act
        String champ = ArchivePreuvesZipAdaptateur.champ(valeur);

        // Assert
        assertThat(champ).startsWith("\"").endsWith("\"").contains(valeur.replace("\"", "\"\""));
    }

    @Test
    void doitLaisserTelQuelUnChampSansCaractereSpecial() {
        // Act
        String champ = ArchivePreuvesZipAdaptateur.champ("admin-1");

        // Assert
        assertThat(champ).isEqualTo("admin-1");
    }
}
