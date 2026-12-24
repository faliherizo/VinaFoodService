package ca.vinaitsolution.vinafoodservice.cout.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.PermissionCout;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module coût (ADR 0007). */
@Component
public class ReglesAccesCout implements ReglesAcces {

    public static final String LIRE = PermissionCout.LIRE.code();
    public static final String ECRIRE = PermissionCout.ECRIRE.code();
    static final String COUTS = "/api/v1/couts";
    static final String INTERVALLES = COUTS + "/intervalles";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ECRIRE);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, COUTS + "/recettes", COUTS + "/recettes/selection",
                        COUTS + "/recettes/*/versions/*", COUTS + "/sites/*/fournisseurs", INTERVALLES)
                .hasAuthority(LIRE)
                .requestMatchers(HttpMethod.PUT, INTERVALLES + "/*").hasAuthority(ECRIRE);
    }
}
