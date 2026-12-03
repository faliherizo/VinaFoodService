package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.IdentiteExterneVue;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.adaptateur.ContexteIdentiteExterneJetonAdaptateur;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Identité externe de la requête en cours (MT-12 a). */
class ContexteIdentiteExterneJetonAdaptateurTest {

    private final ContexteIdentiteExterneJetonAdaptateur contexte = new ContexteIdentiteExterneJetonAdaptateur();

    @AfterEach
    void oublier() {
        SecurityContextHolder.clearContext();
    }

    private static void ouvrir(Jwt.Builder jeton) {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jeton.build()));
    }

    private static Jwt.Builder jeton(String sujet) {
        return Jwt.withTokenValue("x").header("alg", "RS256").subject(sujet);
    }

    @Test
    void doitRendreLIdentiteDUnePersonneSansCompte() {
        // Arrange
        ouvrir(jeton("non rattache abc").claim("iss", "https://f/").claim(RevendicationsJeton.SUJET_EXTERNE, "abc"));

        // Act
        Optional<IdentiteExterneVue> identite = contexte.identite();

        // Assert
        assertThat(identite).contains(new IdentiteExterneVue("https://f/", "abc"));
        assertThat(contexte.estRattachee()).isFalse();
    }

    @Test
    void doitIgnorerUnJetonDUneAutreOrigine() {
        // Arrange
        ouvrir(jeton("jtremblay"));

        // Act
        Optional<IdentiteExterneVue> identite = contexte.identite();

        // Assert
        assertThat(identite).isEmpty();
        assertThat(contexte.estRattachee()).isTrue();
    }

    @Test
    void doitTaireLIdentifiantExterne() {
        // Act
        String texte = new IdentiteExterneVue("https://f/", "abc").toString();

        // Assert
        assertThat(texte).isEqualTo("IdentiteExterneVue[***]");
    }
}
