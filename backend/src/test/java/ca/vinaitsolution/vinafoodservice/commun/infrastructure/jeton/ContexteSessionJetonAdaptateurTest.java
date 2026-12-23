package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.adaptateur.ContexteSessionJetonAdaptateur;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Instant d'authentification de la session en cours, base de la durée absolue reconduite au renouvellement (VM-02b, A3) ; expiration
 * du jeton, qui borne les flux de la session (VF-77).
 */
class ContexteSessionJetonAdaptateurTest {

    private static final Instant AUTHENTIFIE_LE = Instant.parse("2026-11-27T07:00:00Z");

    private final ContexteSessionJetonAdaptateur contexte = new ContexteSessionJetonAdaptateur();

    @AfterEach
    void oublier() {
        SecurityContextHolder.clearContext();
    }

    private static void ouvrir(Jwt.Builder jeton) {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jeton.build()));
    }

    private static Jwt.Builder jeton() {
        return Jwt.withTokenValue("x").header("alg", "RS256").subject("jtremblay");
    }

    @Test
    void doitLireLExpirationDuJeton() {
        // Arrange
        Instant expiration = AUTHENTIFIE_LE.plusSeconds(300);
        ouvrir(jeton().expiresAt(expiration));

        // Act
        Optional<Instant> expireLe = contexte.expireLe();

        // Assert
        assertThat(expireLe).contains(expiration);
    }

    @Test
    void doitNeRienRendreSansExpiration() {
        // Arrange
        ouvrir(jeton());

        // Act
        Optional<Instant> expireLe = contexte.expireLe();

        // Assert
        assertThat(expireLe).isEmpty();
    }

    @Test
    void doitLireLInstantDejaConvertiParLeDecodeur() {
        // Arrange
        ouvrir(jeton().claim(RevendicationsJeton.AUTHENTIFIE_LE, AUTHENTIFIE_LE));

        // Act
        Optional<Instant> authentifieLe = contexte.authentifieLe();

        // Assert
        assertThat(authentifieLe).contains(AUTHENTIFIE_LE);
    }

    @Test
    void doitConvertirDesSecondesDepuisLEpoque() {
        // Arrange
        ouvrir(jeton().claim(RevendicationsJeton.AUTHENTIFIE_LE, AUTHENTIFIE_LE.getEpochSecond()));

        // Act
        Optional<Instant> authentifieLe = contexte.authentifieLe();

        // Assert
        assertThat(authentifieLe).contains(AUTHENTIFIE_LE);
    }

    @Test
    void doitIgnorerUneRevendicationAbsenteOuMalFormee() {
        // Arrange
        ouvrir(jeton().claim(RevendicationsJeton.AUTHENTIFIE_LE, "hier"));

        // Act
        Optional<Instant> authentifieLe = contexte.authentifieLe();

        // Assert
        assertThat(authentifieLe).isEmpty();
    }

    @Test
    void doitReunirLesMethodesEtLesContextesVerifies() {
        // Arrange
        ouvrir(jeton().claim(RevendicationsJeton.METHODES_VERIFIEES, List.of("pwd", "otp"))
                .claim(RevendicationsJeton.CONTEXTES_AUTHENTIFICATION, List.of("c1")));

        // Act
        Set<String> preuves = contexte.preuves();

        // Assert
        assertThat(preuves).containsExactlyInAnyOrder("pwd", "otp", "c1");
    }

    @Test
    void doitReconnaitreLeSecondFacteurParmiLesMethodesVerifiees() {
        // Arrange
        ouvrir(jeton().claim(RevendicationsJeton.METHODES_VERIFIEES, List.of("pwd", RevendicationsJeton.AMR_SECOND_FACTEUR)));

        // Act
        boolean avecSecondFacteur = contexte.avecSecondFacteur();

        // Assert
        assertThat(avecSecondFacteur).isTrue();
    }

    @Test
    void doitRefuserLeSecondFacteurQuandSeulLeMotDePasseEstVerifie() {
        // Arrange
        ouvrir(jeton().claim(RevendicationsJeton.METHODES_VERIFIEES, List.of("pwd")));

        // Act
        boolean avecSecondFacteur = contexte.avecSecondFacteur();

        // Assert
        assertThat(avecSecondFacteur).isFalse();
    }

    @Test
    void doitRefuserLeSecondFacteurSansMethodeVerifiee() {
        // Arrange
        ouvrir(jeton());

        // Act
        boolean avecSecondFacteur = contexte.avecSecondFacteur();

        // Assert
        assertThat(avecSecondFacteur).isFalse();
    }

    @Test
    void doitNeRienProuverSansRevendication() {
        // Arrange
        ouvrir(jeton());

        // Act
        Set<String> preuves = contexte.preuves();

        // Assert
        assertThat(preuves).isEmpty();
    }
}
