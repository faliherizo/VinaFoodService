package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ValidateurLocataireTest {

    private final ValidateurLocataire validateur = new ValidateurLocataire();

    @Test
    void doitAccepterUnJetonPortantUnTenantValide() {
        // Arrange
        Jwt jeton = jeton("locataire", "0f3c2b1a-0000-4000-8000-00000000d3a0");

        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton);

        // Assert
        assertThat(resultat.hasErrors()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"pas-un-uuid", "0F3C2B1A-0000-4000-8000-00000000D3A0-0", "1-1-1-1-1"})
    void doitRejeterUnTenantMalForme(String locataire) {
        // Arrange
        Jwt jeton = jeton("locataire", locataire);

        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton);

        // Assert
        assertThat(resultat.getErrors()).extracting(erreur -> erreur.getDescription())
                .containsExactly(ValidateurLocataire.LOCATAIRE_ABSENT);
    }

    @Test
    void doitRejeterUnJetonSansTenant() {
        // Arrange
        Jwt jeton = jeton("autre", "valeur");

        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton);

        // Assert
        assertThat(resultat.hasErrors()).isTrue();
    }

    @Test
    void doitAccepterUnJetonDePlateformeSansTenant() {
        // Arrange
        Jwt jeton = jeton("portee", "plateforme");

        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton);

        // Assert
        assertThat(resultat.hasErrors()).isFalse();
    }

    @Test
    void doitRejeterUnJetonDePlateformeQuiPorteAussiUnTenant() {
        // Arrange
        Jwt jeton = Jwt.withTokenValue("jeton").header("alg", "HS256").subject("sujet").claim("portee", "plateforme")
                .claim("locataire", "0f3c2b1a-0000-4000-8000-00000000d3a0")
                .issuedAt(Instant.EPOCH).expiresAt(Instant.EPOCH.plusSeconds(60)).build();

        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton);

        // Assert
        assertThat(resultat.hasErrors()).isTrue();
    }

    @Test
    void doitRejeterUnePorteeInconnueSansTenant() {
        // Arrange
        Jwt jeton = jeton("portee", "autre");

        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton);

        // Assert
        assertThat(resultat.hasErrors()).isTrue();
    }

    private static Jwt jeton(String revendication, String valeur) {
        return Jwt.withTokenValue("jeton").header("alg", "HS256").subject("sujet").claim(revendication, valeur)
                .issuedAt(Instant.EPOCH).expiresAt(Instant.EPOCH.plusSeconds(60)).build();
    }
}
