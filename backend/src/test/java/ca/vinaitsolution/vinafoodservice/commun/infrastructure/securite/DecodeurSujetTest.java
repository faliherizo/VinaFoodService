package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import java.util.stream.Stream;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.ParameterizedTest;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Sujet lu dans une revendication configurable (ST-14, ADR 0026). */
class DecodeurSujetTest {

    private static JwtDecoder delegue(Map<String, Object> revendications) {
        return jeton -> Jwt.withTokenValue(jeton).header("alg", "RS256").issuedAt(Instant.parse("2026-11-19T12:00:00Z"))
                .expiresAt(Instant.parse("2026-11-19T12:05:00Z")).claims(valeurs -> valeurs.putAll(revendications)).build();
    }

    @Test
    void doitLaisserLeSujetDOrigineParDefaut() {
        // Arrange
        DecodeurSujet decodeur = new DecodeurSujet(delegue(Map.of("sub", "f3a1-uuid", "preferred_username", "jdoe")), "sub");

        // Act
        Jwt jeton = decodeur.decode("jeton");

        // Assert
        assertThat(jeton.getSubject()).isEqualTo("f3a1-uuid");
    }

    @Test
    void doitPrendreLeSujetDansLaRevendicationConfiguree() {
        // Arrange
        DecodeurSujet decodeur = new DecodeurSujet(delegue(Map.of("sub", "f3a1-uuid", "preferred_username", "jdoe", "locataire", "t")),
                "preferred_username");

        // Act
        Jwt jeton = decodeur.decode("jeton");

        // Assert
        assertThat(jeton.getSubject()).isEqualTo("jdoe");
        assertThat(jeton.getClaimAsString("locataire")).isEqualTo("t");
        assertThat(jeton.getExpiresAt()).isEqualTo(Instant.parse("2026-11-19T12:05:00Z"));
        assertThat(jeton.getTokenValue()).isEqualTo("jeton");
    }

    @Test
    void doitRefuserUnJetonSansLaRevendicationConfiguree() {
        // Arrange
        DecodeurSujet decodeur = new DecodeurSujet(delegue(Map.of("sub", "f3a1-uuid")), "preferred_username");

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode("jeton"));
    }

    @Test
    void doitRefuserUneRevendicationVide() {
        // Arrange
        DecodeurSujet decodeur = new DecodeurSujet(delegue(Map.of("sub", "f3a1-uuid", "preferred_username", " ")), "preferred_username");

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode("jeton"));
    }

    static Stream<ThrowingCallable> dependancesAbsentes() {
        return Stream.of(() -> new DecodeurSujet(null, "sub"), () -> new DecodeurSujet(jeton -> null, null));
    }

    @ParameterizedTest
    @MethodSource("dependancesAbsentes")
    void doitExigerSesDependances(ThrowingCallable creation) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(creation);
    }
}
