package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Durée absolue d'une session (ASVS V3.3.2) : l'instant d'authentification se lit en secondes depuis l'époque comme en instant déjà
 * converti par un décodeur ; une valeur d'un autre type équivaut à une absence.
 */
class ValidateurDureeAbsolueTest {

    private static final Instant AUTHENTIFIE_LE = Instant.parse("2026-11-27T07:00:00Z");
    private static final Duration DUREE = Duration.ofHours(8);

    private final ValidateurDureeAbsolue validateur = new ValidateurDureeAbsolue(DUREE, horloge(AUTHENTIFIE_LE.plus(Duration.ofHours(1))));

    private static Horloge horloge(Instant instant) {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return instant;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.ofInstant(instant, ZoneOffset.UTC);
            }
        };
    }

    private static Jwt jeton(Object authentifieLe) {
        return Jwt.withTokenValue("x").header("alg", "RS256").subject("jtremblay").claim(RevendicationsJeton.AUTHENTIFIE_LE, authentifieLe)
                .build();
    }

    @Test
    void doitAccepterUnInstantDAuthentificationDejaConvertiDansLaDuree() {
        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton(AUTHENTIFIE_LE));

        // Assert
        assertThat(resultat.hasErrors()).isFalse();
    }

    @Test
    void doitRefuserUnInstantDAuthentificationIllisible() {
        // Act
        OAuth2TokenValidatorResult resultat = validateur.validate(jeton("hier"));

        // Assert
        assertThat(resultat.getErrors()).singleElement()
                .satisfies(erreur -> assertThat(erreur.getDescription()).isEqualTo(ValidateurDureeAbsolue.SESSION_ECHUE));
    }
}
