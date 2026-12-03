package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;

/**
 * VM-02b, ADR 0044 : hors des profils local et perf, liste blanche de contextes Liquibase (production, test) ; ni démonstration (mot
 * de passe public), ni contexte vide (= tous), ni expression qui sélectionnerait la démonstration sans la nommer. VM-06b, ADR 0058 :
 * hors des profils local et test, mandataires de confiance déclarés.
 */
class ConfigurationGardeDemarrageTest {

    private static MockEnvironment environnement(String profils, String contextes) {
        MockEnvironment environnement = new MockEnvironment();
        environnement.setActiveProfiles(profils.isBlank() ? new String[0] : profils.split(" "));
        return contextes == null ? environnement : environnement.withProperty(ConfigurationGardeDemarrage.CONTEXTES, contextes);
    }

    /** Mandataires déclarés ({@code null} : variable absente). */
    private static MockEnvironment avecMandataires(MockEnvironment environnement, String mandataires) {
        return mandataires == null ? environnement : environnement.withProperty(ConfigurationGardeDemarrage.MANDATAIRES, mandataires);
    }

    @ParameterizedTest(name = "profils « {0} », contextes « {1} »")
    @CsvSource(value = {"'', demo", "'', 'production,Demo'", "test, ''", "'', NUL", "'', volume", "'', '!production'",
        "'', 'production or demo'", "'', 'production and !test'", "'', '(production)'", "'', 'production,'", "prod, Production"},
            nullValues = "NUL")
    void doitRefuserToutContexteHorsDeLaListeBlanche(String profils, String contextes) {
        // Arrange
        MockEnvironment production = environnement(profils, contextes);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> ConfigurationGardeDemarrage.verifier(production))
                .withMessageContaining("production, test");
    }

    @ParameterizedTest(name = "profils « {0} », contextes « {1} »")
    @CsvSource({"'', production", "test, test", "'', ' production , test '", "local, demo", "local perf, 'demo,volume'"})
    void doitAdmettreLaListeBlancheOuLaDemonstrationEnDeveloppement(String profils, String contextes) {
        // Arrange
        MockEnvironment admis = environnement(profils, contextes);

        // Act & Assert
        assertThatNoException().isThrownBy(() -> ConfigurationGardeDemarrage.verifier(admis));
    }

    @ParameterizedTest(name = "profils « {0} », mandataires « {1} »")
    @CsvSource(value = {"'', NUL", "'', ''", "'', '   '", "perf, NUL", "prod, NUL"}, nullValues = "NUL")
    void doitRefuserDeDemarrerSansMandatairesDeclaresHorsDuDeveloppement(String profils, String mandataires) {
        // Arrange
        MockEnvironment production = avecMandataires(environnement(profils, "production"), mandataires);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> ConfigurationGardeDemarrage.verifierMandataires(production))
                .withMessageContaining(ConfigurationGardeDemarrage.MANDATAIRES);
    }

    @ParameterizedTest(name = "profils « {0} »")
    @CsvSource({"local", "test", "local perf"})
    void doitAdmettreLesMandatairesParDefautEnDeveloppementEtEnEssai(String profils) {
        // Arrange
        MockEnvironment developpement = environnement(profils, null);

        // Act & Assert
        assertThatNoException().isThrownBy(() -> ConfigurationGardeDemarrage.verifierMandataires(developpement));
    }

    @Test
    void doitAdmettreDesMandatairesDeclaresEnProduction() {
        // Arrange
        MockEnvironment production = environnement("", "production").withProperty(ConfigurationGardeDemarrage.MANDATAIRES,
                "10[.]20[.]0[.][0-9]+");

        // Act & Assert
        assertThatNoException().isThrownBy(() -> ConfigurationGardeDemarrage.verifierMandataires(production));
    }
}
