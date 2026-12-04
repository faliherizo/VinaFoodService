package ca.vinaitsolution.vinafoodservice.identite.infrastructure.securite;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

/**
 * Matrice du point SCIM (ADR 0111), appliquée à sa propre chaîne de sécurité : tout {@code /scim/v2/**} exige le client SCIM du
 * tenant, le reste est refusé. L'autorité n'est pas une permission : elle ne figure pas au catalogue et aucun rôle ne la reçoit.
 */
public final class ReglesAccesScim {

    public static final String CHEMIN = "/scim/v2";
    public static final String AUTORITE = "SCIM_CLIENT_DU_TENANT";

    private ReglesAccesScim() {
    }

    public static void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(CHEMIN + "/**").hasAuthority(AUTORITE).anyRequest().denyAll();
    }
}
