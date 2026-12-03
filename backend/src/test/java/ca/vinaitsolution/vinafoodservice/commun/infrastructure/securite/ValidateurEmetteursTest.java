package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Émetteur du jeton parmi ceux configurés (ST-14). */
class ValidateurEmetteursTest {

    @ParameterizedTest
    @CsvSource(value = {"http://web:8080/oidc/realms/vinafood-demo, false", "https://autre.invalid/, true", "'', true"})
    void doitAccepterSeulementUnEmetteurListe(String emetteur, boolean estRefuse) {
        // Arrange
        ValidateurEmetteurs validateur = new ValidateurEmetteurs(Set.of("http://web:8080/oidc/realms/vinafood-demo"));
        Jwt.Builder jeton = Jwt.withTokenValue("j").header("alg", "RS256").subject("jdoe");
        Jwt decode = emetteur.isEmpty() ? jeton.build() : jeton.claim("iss", emetteur).build();

        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(decode);

        // Assert
        assertThat(resultat.hasErrors()).isEqualTo(estRefuse);
    }
}
