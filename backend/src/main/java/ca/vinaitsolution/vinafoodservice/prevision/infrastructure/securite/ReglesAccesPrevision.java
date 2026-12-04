package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.securite;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PermissionPrevision;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module prevision (ADR 0007). */
@Component
public class ReglesAccesPrevision implements ReglesAcces {

    public static final String LIRE = PermissionPrevision.LIRE.code();
    public static final String ECRIRE = PermissionPrevision.ECRIRE.code();
    static final String CONTINGENTS = "/api/v1/prevision/contingents";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ECRIRE);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, CONTINGENTS).hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, CONTINGENTS, CONTINGENTS + "/*/cedules").hasAuthority(ECRIRE);
    }
}
