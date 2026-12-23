package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.adaptateur.ContexteLocataireJetonAdaptateur;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Tenant de la requête lu dans le jeton validé ; un jeton de la plateforme, sans tenant, est refusé (VF-84). */
class ContexteLocataireJetonAdaptateurTest {

    private final ContexteLocataireJetonAdaptateur contexte = new ContexteLocataireJetonAdaptateur();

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
    void doitLireLeTenantDuJeton() {
        // Arrange
        UUID locataire = UUID.fromString("7b1f6a52-3d4e-4c1a-9f0b-2a6c8d9e0f11");
        ouvrir(jeton().claim(RevendicationsJeton.LOCATAIRE, locataire.toString()));

        // Act
        LocataireId lu = contexte.locataireId();

        // Assert
        assertThat(lu).isEqualTo(new LocataireId(locataire));
    }

    @Test
    void doitRefuserUnJetonDeLaPlateformeQuiNePorteAucunTenant() {
        // Arrange
        ouvrir(jeton().claim(RevendicationsJeton.PORTEE, RevendicationsJeton.PORTEE_PLATEFORME));

        // Act
        ThrowingCallable lecture = contexte::locataireId;

        // Assert
        assertThatThrownBy(lecture).isInstanceOf(AccesInterdit.class).extracting(echec -> ((AccesInterdit) echec).code())
                .isEqualTo("commun.securite.acces-refuse");
    }
}
