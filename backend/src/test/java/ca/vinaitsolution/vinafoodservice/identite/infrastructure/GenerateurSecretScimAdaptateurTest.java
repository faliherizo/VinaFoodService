package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.aleatoire.adaptateur.GenerateurSecretScimAdaptateur;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

/** Secret du jeton SCIM (ADR 0111) : 256 bits imprévisibles en base64url sans remplissage. */
class GenerateurSecretScimAdaptateurTest {

    private final GenerateurSecretScimAdaptateur generateur = new GenerateurSecretScimAdaptateur();

    @Test
    void doitTirerTrenteDeuxOctetsEnQuaranteTroisCaracteresBase64Url() {
        // Act
        SecretScim secret = generateur.nouveau();

        // Assert
        assertThat(secret.valeur()).hasSize(43).matches("[A-Za-z0-9_-]{43}");
        assertThat(Base64.getUrlDecoder().decode(secret.valeur())).hasSize(32);
    }

    @Test
    void doitTirerDeuxSecretsDistincts() {
        // Arrange
        SecretScim premier = generateur.nouveau();

        // Act
        SecretScim second = generateur.nouveau();

        // Assert
        assertThat(second.valeur()).isNotEqualTo(premier.valeur());
    }
}
