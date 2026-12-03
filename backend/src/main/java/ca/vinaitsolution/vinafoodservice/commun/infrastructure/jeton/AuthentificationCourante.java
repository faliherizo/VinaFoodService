package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Jeton validé de la requête en cours, tel que l'a placé le filtre de Spring Security. */
public final class AuthentificationCourante {

    private AuthentificationCourante() {
    }

    public static Jwt jeton() {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentification instanceof JwtAuthenticationToken jeton)) {
            throw new IllegalStateException("Aucun jeton pour la requête en cours");
        }
        return jeton.getToken();
    }
}
