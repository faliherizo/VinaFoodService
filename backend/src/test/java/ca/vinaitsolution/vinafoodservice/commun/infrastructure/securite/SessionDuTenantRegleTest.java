package ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.RevendicationsJeton;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import static org.assertj.core.api.Assertions.assertThat;

/** Règle des routes de session du tenant : un jeton de tenant passe ; celui de la plateforme et l'anonyme sont refusés (VF-84). */
class SessionDuTenantRegleTest {

    private final RequestAuthorizationContext contexte = new RequestAuthorizationContext(new MockHttpServletRequest());

    private static Jwt.Builder jeton() {
        return Jwt.withTokenValue("x").header("alg", "RS256").subject("jtremblay");
    }

    @Test
    void doitAdmettreUnJetonDeTenant() {
        // Arrange
        Authentication tenant = new JwtAuthenticationToken(jeton().claim(RevendicationsJeton.LOCATAIRE,
                "7b1f6a52-3d4e-4c1a-9f0b-2a6c8d9e0f11").build());

        // Act
        AuthorizationDecision decision = SessionDuTenant.verifier(() -> tenant, contexte);

        // Assert
        assertThat(decision.isGranted()).isTrue();
    }

    @Test
    void doitRefuserUnJetonDeLaPlateforme() {
        // Arrange
        Authentication plateforme = new JwtAuthenticationToken(jeton().claim(RevendicationsJeton.PORTEE,
                RevendicationsJeton.PORTEE_PLATEFORME).build());

        // Act
        AuthorizationDecision decision = SessionDuTenant.verifier(() -> plateforme, contexte);

        // Assert
        assertThat(decision.isGranted()).isFalse();
    }

    @Test
    void doitRefuserUneRequeteAnonyme() {
        // Arrange
        Authentication anonyme = new AnonymousAuthenticationToken("cle", "anonyme", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));

        // Act
        AuthorizationDecision decision = SessionDuTenant.verifier(() -> anonyme, contexte);

        // Assert
        assertThat(decision.isGranted()).isFalse();
    }
}
