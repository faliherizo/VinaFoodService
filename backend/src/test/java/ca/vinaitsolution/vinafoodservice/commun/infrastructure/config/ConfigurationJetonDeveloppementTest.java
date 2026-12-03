package ca.vinaitsolution.vinafoodservice.commun.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes.ProprietesFournisseurOidc;
import ca.vinaitsolution.vinafoodservice.support.ChaineDecodageEssai;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Décodeur local : jetons de démonstration, ceux des fournisseurs de tenants, et ceux du royaume configuré (ST-14). */
class ConfigurationJetonDeveloppementTest {

    private static final String SECRET = "secret-de-test-vinafood-non-confidentiel-de-32-octets";
    private static final ConfigurationJetonDeveloppement.Tenants TENANTS = new ConfigurationJetonDeveloppement().tenants(
            new ConfigurationJetonOidcTest.DecodeurFournisseursDoublure(), (tenant, identite) -> Optional.empty(),
            ChaineDecodageEssai.avecActifs(Set.of()));

    private static JwtDecoder decodeur(List<String> emetteurs) {
        return new ConfigurationJetonDeveloppement().decodeurJeton(SECRET, true,
                new ProprietesFournisseurOidc(emetteurs, "http://127.0.0.1:1/certs", "preferred_username"), TENANTS);
    }

    private static JWTClaimsSet.Builder plateforme() {
        return new JWTClaimsSet.Builder().subject("operateur").claim("portee", "plateforme")
                .expirationTime(Date.from(Instant.now().plus(Duration.ofMinutes(5))));
    }

    private static String signer(JWTClaimsSet.Builder revendications) throws JOSEException {
        SignedJWT jeton = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), revendications.build());
        jeton.sign(new MACSigner(SECRET));
        return jeton.serialize();
    }

    @Test
    void doitAccepterUnJetonDeDemonstration() throws JOSEException {
        // Arrange
        String jeton = signer(plateforme().audience("vinafood-api"));

        // Act
        Jwt decode = decodeur(List.of()).decode(jeton);

        // Assert
        assertThat(decode.getSubject()).isEqualTo("operateur");
    }

    static Stream<JWTClaimsSet.Builder> refuses() {
        return Stream.of(plateforme().expirationTime(null), plateforme().audience("autre-application"),
                plateforme().subject("a\u0000b"), plateforme().claim(RevendicationsJeton.SUJET_EXTERNE, "usurpee"));
    }

    @ParameterizedTest
    @MethodSource("refuses")
    void doitRefuserUnJetonDeDemonstrationImparfait(JWTClaimsSet.Builder revendications) throws JOSEException {
        // Arrange
        String jeton = signer(revendications);
        JwtDecoder decodeur = decodeur(List.of());

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode(jeton));
    }

    @Test
    void doitAiguillerVersLeRoyaumeEtRefuserSansErreurQuandIlEstInjoignable() throws JOSEException {
        // Arrange
        String royaume = "http://localhost:5196/oidc/realms/vinafood-demo";
        String jeton = signer(plateforme().issuer(royaume));
        JwtDecoder decodeur = decodeur(List.of(royaume));

        // Act & Assert
        assertThatExceptionOfType(BadJwtException.class).isThrownBy(() -> decodeur.decode(jeton));
    }
}
