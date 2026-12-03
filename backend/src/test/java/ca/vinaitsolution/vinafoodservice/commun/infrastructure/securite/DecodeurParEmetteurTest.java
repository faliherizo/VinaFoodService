package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import java.util.stream.Stream;
import org.junit.jupiter.params.provider.MethodSource;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Aiguillage d'un jeton vers le décodeur de son émetteur (ST-14). */
class DecodeurParEmetteurTest {

    private static final String ROYAUME = "http://localhost:5196/oidc/realms/vinafood-demo";

    private static JwtDecoder marque(String origine) {
        return jeton -> Jwt.withTokenValue(jeton).header("alg", "none").claim("decode-par", origine).build();
    }

    private static String jeton(String emetteur) {
        JWTClaimsSet.Builder revendications = new JWTClaimsSet.Builder().subject("jdoe");
        return new PlainJWT(emetteur.isEmpty() ? revendications.build() : revendications.issuer(emetteur).build()).serialize();
    }

    @ParameterizedTest
    @CsvSource(value = {"http://localhost:5196/oidc/realms/vinafood-demo, fournisseur", "https://autre.invalid/, defaut", "'', defaut"})
    void doitChoisirLeDecodeurDApresLEmetteur(String emetteur, String attendu) {
        // Arrange
        DecodeurParEmetteur decodeur = new DecodeurParEmetteur(Set.of(ROYAUME), marque("fournisseur"), marque("defaut"));

        // Act
        Jwt decode = decodeur.decode(jeton(emetteur));

        // Assert
        assertThat(decode.getClaimAsString("decode-par")).isEqualTo(attendu);
    }

    @Test
    void doitRefuserUnJetonIllisible() {
        // Arrange
        DecodeurParEmetteur decodeur = new DecodeurParEmetteur(Set.of(ROYAUME), marque("fournisseur"), marque("defaut"));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode("pas-un-jeton"));
    }

    static Stream<ThrowingCallable> decodeursAbsents() {
        return Stream.of(() -> new DecodeurParEmetteur(Set.of(), null, marque("defaut")),
                () -> new DecodeurParEmetteur(Set.of(), marque("fournisseur"), null));
    }

    @ParameterizedTest
    @MethodSource("decodeursAbsents")
    void doitExigerSesDecodeurs(ThrowingCallable creation) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(creation);
    }
}
