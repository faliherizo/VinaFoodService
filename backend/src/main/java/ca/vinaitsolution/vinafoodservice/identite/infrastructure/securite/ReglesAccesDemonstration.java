package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

/**
 * Connexion de démonstration ouverte sans jeton (on s'y connecte), en profils local et test seulement (ADR 0018) : ailleurs, ces
 * routes ne sont pas déclarées et tombent sous le refus par défaut.
 */
@Component
@Profile({"local", "test"})
public class ReglesAccesDemonstration implements ReglesAcces {

    public static final String RACINE = "/api/v1/developpement";

    @Override
    public void appliquer(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RACINE + "/profils").permitAll()
                .requestMatchers(HttpMethod.POST, RACINE + "/sessions").permitAll();
    }
}
