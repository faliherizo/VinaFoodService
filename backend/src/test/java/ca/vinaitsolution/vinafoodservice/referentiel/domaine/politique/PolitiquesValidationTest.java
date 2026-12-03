package ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class PolitiquesValidationTest {

    private final PolitiqueLuhn luhn = new PolitiqueLuhn();
    private final PolitiqueMotif motif = new PolitiqueMotif();
    private final PolitiqueSansValidation aucune = new PolitiqueSansValidation();

    @ParameterizedTest
    @CsvSource({"046454286, true", "046454287, false", "130692544, true", "4532015112830366, true", "12A, false",
        "0, false"})
    void doitAppliquerLaCleDeLuhn(String valeur, boolean attendu) {
        // Act
        boolean valide = luhn.estValide(valeur, Optional.empty());

        // Assert
        assertThat(valide).isEqualTo(attendu);
    }

    @Test
    void doitRefuserUnParametrePourLuhnEtAucune() {
        // Act
        boolean[] acceptes = {luhn.accepteParametre(Optional.of("x")), aucune.accepteParametre(Optional.of("x")),
            luhn.accepteParametre(Optional.empty()), aucune.accepteParametre(Optional.empty())};

        // Assert
        assertThat(acceptes).containsExactly(false, false, true, true);
    }

    @Test
    void doitToutAccepterSansValidation() {
        // Act
        boolean valide = aucune.estValide("N'IMPORTE", Optional.empty());

        // Assert
        assertThat(valide).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"TREJ85041201, true", "TREJ8504120, false", "1REJ85041201, false"})
    void doitAppliquerLeMotifALaValeurEntiere(String valeur, boolean attendu) {
        // Act
        boolean valide = motif.estValide(valeur, Optional.of("[A-Z]{4}[0-9]{8}"));

        // Assert
        assertThat(valide).isEqualTo(attendu);
    }

    @ParameterizedTest
    @ValueSource(strings = {"(", "(a)\\1", "(?<n>a)\\k<n>"})
    void doitRefuserUnMotifInvalideOuARetroreference(String parametre) {
        // Act
        boolean accepte = motif.accepteParametre(Optional.of(parametre));

        // Assert
        assertThat(accepte).isFalse();
    }

    @Test
    void doitRefuserUnMotifAbsentOuTropLong() {
        // Act
        boolean[] acceptes = {motif.accepteParametre(Optional.empty()),
            motif.accepteParametre(Optional.of("a".repeat(PolitiqueMotif.LONGUEUR_MAXIMALE + 1)))};

        // Assert
        assertThat(acceptes).containsExactly(false, false);
    }

    @Test
    void doitJugerInvalideToutValeurQuandLeMotifEstRefuse() {
        // Act
        boolean valide = motif.estValide("A", Optional.of("("));

        // Assert
        assertThat(valide).isFalse();
    }

    @Test
    void doitTrouverChaquePolitiqueDisponibleParSonCode() {
        // Arrange
        PolitiquesValidationIdentifiant politiques = PolitiquesValidationIdentifiant.disponibles();

        // Act
        Optional<PolitiqueValidationIdentifiant> trouvee = politiques.parCode(PolitiqueLuhn.CODE);

        // Assert
        assertThat(trouvee).containsInstanceOf(PolitiqueLuhn.class);
        assertThat(politiques.parCode(PolitiqueMotif.CODE)).containsInstanceOf(PolitiqueMotif.class);
        assertThat(politiques.parCode(PolitiqueSansValidation.CODE)).containsInstanceOf(PolitiqueSansValidation.class);
    }

    @Test
    void doitIgnorerUnCodeInconnu() {
        // Act
        Optional<PolitiqueValidationIdentifiant> trouvee = PolitiquesValidationIdentifiant.disponibles()
                .parCode("SCRIPT");

        // Assert
        assertThat(trouvee).isEmpty();
    }
}
