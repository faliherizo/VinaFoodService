package ca.vinaitsolution.vinafoodservice.commun.api.traducteur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.VersionRequise;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Étiquettes d'entité de la version d'un agrégat (RFC 9110 §8.8.3, ADR 0040). */
class VersionTraducteurTest {

    @Test
    void doitEcrireLaVersionEnEtiquetteForte() {
        // Act
        String etiquette = VersionTraducteur.etiquette(new VersionAgregat(42));

        // Assert
        assertThat(etiquette).isEqualTo("\"42\"");
    }

    @Test
    void doitLireLaVersionDUneEtiquetteForteEntoureeDEspaces() {
        // Act
        VersionAgregat lue = VersionTraducteur.versionLue(Optional.of(" \"7\" "));

        // Assert
        assertThat(lue).isEqualTo(new VersionAgregat(7));
    }

    @Test
    void doitExigerLaVersionLue() {
        // Act & Assert
        assertThatExceptionOfType(VersionRequise.class).isThrownBy(() -> VersionTraducteur.versionLue(Optional.empty()))
                .extracting(VersionRequise::code).isEqualTo("commun.conflit.version-requise");
    }

    @Test
    void doitTenirUnEnTeteVidePourAbsent() {
        // Act & Assert
        assertThatExceptionOfType(VersionRequise.class).isThrownBy(() -> VersionTraducteur.versionLue(Optional.of("  ")));
    }

    @Test
    void doitTenirLEtoilePourUneEcritureAveugle() {
        // Act & Assert
        assertThatExceptionOfType(VersionRequise.class).isThrownBy(() -> VersionTraducteur.versionLue(Optional.of("*")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"W/\"3\"", "3", "\"abc\"", "\"-1\"", "\"3\", \"4\"", "\"1234567890123456789\""})
    void doitRefuserUneEtiquetteQuiNeDesignePasUneVersionPrecise(String siCorrespond) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> VersionTraducteur.versionLue(Optional.of(siCorrespond)))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("If-Match", "commun.validation.format-invalide"));
    }
}
