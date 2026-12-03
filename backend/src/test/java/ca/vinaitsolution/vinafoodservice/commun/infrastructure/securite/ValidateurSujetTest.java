package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ValidateurSujetTest {

    @Test
    void doitAccepterUnJetonPortantSonSujet() {
        // Arrange
        Jwt jeton = jeton("sub", "developpeur-local");

        // Act
        OAuth2TokenValidatorResult resultat = new ValidateurSujet("sub").validate(jeton);

        // Assert
        assertThat(resultat.hasErrors()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void doitRejeterUnSujetVide(String sujet) {
        // Arrange
        Jwt jeton = jeton("sub", sujet);

        // Act
        OAuth2TokenValidatorResult resultat = new ValidateurSujet("sub").validate(jeton);

        // Assert
        assertThat(resultat.getErrors()).extracting(erreur -> erreur.getDescription()).containsExactly(ValidateurSujet.SUJET_ABSENT);
    }

    @Test
    void doitLireLeSujetDansLaRevendicationDuFournisseur() {
        // Arrange
        Jwt jeton = jeton("preferred_username", "conseillere");

        // Act
        OAuth2TokenValidatorResult resultat = new ValidateurSujet("sub").validate(jeton);

        // Assert
        assertThat(resultat.getErrors()).extracting(erreur -> erreur.getDescription()).containsExactly(ValidateurSujet.SUJET_ABSENT);
    }

    @Test
    void doitAccepterLeSujetDUneRevendicationConfiguree() {
        // Arrange
        Jwt jeton = jeton("preferred_username", "conseillere");

        // Act
        OAuth2TokenValidatorResult resultat = new ValidateurSujet("preferred_username").validate(jeton);

        // Assert
        assertThat(resultat.hasErrors()).isFalse();
    }

    private static Jwt jeton(String revendication, String valeur) {
        return Jwt.withTokenValue("jeton").header("alg", "HS256").claim("locataire", "0f3c2b1a-0000-4000-8000-00000000d3a0")
                .claim(revendication, valeur).issuedAt(Instant.parse("2026-11-22T00:00:00Z")).expiresAt(Instant.parse("2026-11-22T01:00:00Z")).build();
    }
}
