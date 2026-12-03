package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.CleSessionLocale;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes.ProprietesSessionLocale;
import ca.vinaitsolution.vinafoodservice.support.ChaineDecodageEssai;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** ADR 0039 : hors développement et essais, la clé des sessions locales vient du coffre ; aucune paire propre à une instance. */
class ConfigurationSessionLocaleTest {

    private static final ProprietesSessionLocale SANS_CLE = new ProprietesSessionLocale(null, null, null, null);

    @Test
    void doitRefuserDeDemarrerSansCleHorsDuDeveloppement() {
        // Arrange
        MockEnvironment production = new MockEnvironment();

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ConfigurationSessionLocale().cleSessionLocale(SANS_CLE, production));
    }

    @Test
    void doitAdmettreUnePaireEphemereEnDeveloppementLocal() {
        // Arrange
        MockEnvironment local = new MockEnvironment();
        local.setActiveProfiles("local");

        // Act
        CleSessionLocale cle = new ConfigurationSessionLocale().cleSessionLocale(SANS_CLE, local);

        // Assert
        assertThat(cle.clePublique().getModulus().bitLength()).isEqualTo(2048);
    }

    @Test
    void doitLireLaCleDuCoffreEnProduction() {
        // Arrange
        String pem = "-----BEGIN PRIVATE KEY-----\n" + Base64.getMimeEncoder()
                .encodeToString(ChaineDecodageEssai.CLE.paire().getPrivate().getEncoded()) + "\n-----END PRIVATE KEY-----\n";

        // Act
        CleSessionLocale cle = new ConfigurationSessionLocale().cleSessionLocale(new ProprietesSessionLocale(null, null, null, pem),
                new MockEnvironment());

        // Assert
        assertThat(cle.clePublique()).isEqualTo(ChaineDecodageEssai.CLE.clePublique());
    }
}
