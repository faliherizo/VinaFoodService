package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.RegistreLocatairesFixe;
import com.nimbusds.jose.EncryptionMethod;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWEAlgorithm;
import com.nimbusds.jose.JWEHeader;
import com.nimbusds.jose.crypto.DirectEncrypter;
import com.nimbusds.jwt.EncryptedJWT;
import com.nimbusds.jwt.JWTClaimsSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Audience, expiration et portée du jeton (écarts E-05 et E-06, ADR 0036). */
class ValidateursJetonTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-25T12:00:00Z");

    private static Jwt.Builder jeton() {
        return Jwt.withTokenValue("x").header("alg", "RS256").subject("jtremblay");
    }

    @Test
    void doitExigerUneExpiration() {
        // Act
        OAuth2TokenValidatorResult resultat = new ValidateurExpiration().validate(jeton().build());

        // Assert
        assertThat(resultat.getErrors()).extracting(OAuth2Error::getDescription)
                .containsExactly("commun.securite.expiration-absente");
    }

    @Test
    void doitAdmettreUneExpirationPresente() {
        // Act
        OAuth2TokenValidatorResult resultat = new ValidateurExpiration().validate(jeton().expiresAt(MAINTENANT).build());

        // Assert
        assertThat(resultat.hasErrors()).isFalse();
    }

    static Stream<Object[]> audiences() {
        return Stream.of(new Object[]{true, List.of("vinafood-api", "autre"), false}, new Object[]{true, List.of("autre"), true},
                new Object[]{true, List.of(), true}, new Object[]{false, List.of("autre"), true},
                new Object[]{false, List.of(), false}, new Object[]{false, List.of("vinafood-api"), false});
    }

    @ParameterizedTest
    @MethodSource("audiences")
    void doitControlerLAudience(boolean estObligatoire, List<String> audience, boolean estRefuse) {
        // Arrange
        Map<Boolean, ValidateurAudience> validateurs = Map.of(true, ValidateurAudience.obligatoire("vinafood-api"),
                false, ValidateurAudience.siPresente("vinafood-api"));

        // Act
        OAuth2TokenValidatorResult resultat = validateurs.get(estObligatoire).validate(jeton().audience(audience).build());

        // Assert
        assertThat(resultat.hasErrors()).isEqualTo(estRefuse);
    }

    @Test
    void doitTraiterUneRevendicationAudienceAbsente() {
        // Act
        OAuth2TokenValidatorResult resultat = ValidateurAudience.obligatoire("vinafood-api").validate(jeton().build());

        // Assert
        assertThat(resultat.hasErrors()).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void doitRefuserDeDemarrerSansAudienceAttendue(String attendue) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> ValidateurAudience.obligatoire(attendue));
    }

    @ParameterizedTest
    @CsvSource({"plateforme,false", "tenant,true"})
    void doitReserverLEmetteurDeLEditeurALaPlateforme(String portee, boolean estRefuse) {
        // Act
        OAuth2TokenValidatorResult resultat = new ValidateurPorteePlateforme().validate(jeton().claim("portee", portee).build());

        // Assert
        assertThat(resultat.hasErrors()).isEqualTo(estRefuse);
    }

    @Test
    void doitTraduireUnePanneDesClesEnRefus() {
        // Arrange
        DecodeurControle decodeur = new DecodeurControle(jeton -> {
            throw new JwtException("clés injoignables");
        });

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode("x")).withCauseInstanceOf(JwtException.class);
    }

    @Test
    void doitLaisserPasserUnRefus() {
        // Arrange
        BadJwtException refus = new BadJwtException("signature");
        DecodeurControle decodeur = new DecodeurControle(jeton -> {
            throw refus;
        });

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode("x")).isSameAs(refus);
    }

    @Test
    void doitRendreLeJetonVerifie() {
        // Arrange
        Jwt attendu = jeton().build();

        // Act
        Jwt rendu = new DecodeurControle(valeur -> attendu).decode("x");

        // Assert
        assertThat(rendu).isSameAs(attendu);
    }

    @Test
    void doitRefuserUnTenantSuspendu() {
        // Arrange
        Jwt jeton = jeton().claim("locataire", UUID.randomUUID().toString()).build();
        DecodeurLocataireActif decodeur = new DecodeurLocataireActif(valeur -> jeton, new RegistreLocatairesFixe(Set.of()));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode("x"))
                .withMessage("commun.locataire.inactif");
    }

    @Test
    void doitServirUnTenantActif() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        Jwt jeton = jeton().claim("locataire", locataire.toString()).build();

        // Act
        Jwt rendu = new DecodeurLocataireActif(valeur -> jeton, new RegistreLocatairesFixe(Set.of(new LocataireId(locataire)))).decode("x");

        // Assert
        assertThat(rendu).isSameAs(jeton);
    }

    static Stream<String> jetonsIllisibles() throws JOSEException {
        EncryptedJWT chiffre = new EncryptedJWT(new JWEHeader(JWEAlgorithm.DIR, EncryptionMethod.A256GCM),
                new JWTClaimsSet.Builder().subject("x").build());
        chiffre.encrypt(new DirectEncrypter(new byte[32]));
        return Stream.of(chiffre.serialize());
    }

    @ParameterizedTest
    @MethodSource("jetonsIllisibles")
    void doitTraiterUnJetonChiffreCommeSansEmetteur(String jeton) {
        // Act
        String emetteur = LectureEmetteur.lire(jeton);

        // Assert
        assertThat(emetteur).isEmpty();
    }
}
