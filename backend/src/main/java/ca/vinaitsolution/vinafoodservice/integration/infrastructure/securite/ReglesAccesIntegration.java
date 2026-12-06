package ca.vinaitsolution.vinafoodservice.integration.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module integration (ADR 0007) : consulter la reprise des données (types, gabarits, lots,
 * rapports) et reprendre (déposer, appliquer, rejouer un lot). Reprendre est une fonction administrative (ADR 0111) : le tenant peut
 * y exiger le second facteur. Toute autre route du module reste refusée par défaut.
 */
@Component
public class ReglesAccesIntegration implements ReglesAcces {

    public static final String LIRE = PermissionIntegration.LIRE.code();
    public static final String REPRENDRE = PermissionIntegration.REPRENDRE.code();
    static final String REPRISES = "/api/v1/integration/reprises";
    static final String LOTS = REPRISES + "/lots";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, REPRENDRE);
    }

    @Override
    public Set<String> permissionsAdministratives() {
        return Set.of(REPRENDRE);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, REPRISES + "/types", REPRISES + "/types/*/gabarit", LOTS, LOTS + "/*",
                        LOTS + "/*/lignes", LOTS + "/*/rapport.csv").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, LOTS, LOTS + "/*/application").hasAuthority(REPRENDRE);
    }
}
